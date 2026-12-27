(function(){
/**
 * patches/web_optimizations/taps.js - kill the 300ms double-tap delay.
 */
'use strict';

function installTaps(doc) {
  try {
    var style = doc.createElement('style');
    style.setAttribute('data-agy', 'web-optimizations');
    style.textContent =
      'button,a,[role="button"],input,select,textarea{touch-action:manipulation;}';
    (doc.head || doc.documentElement).appendChild(style);
  } catch (e) {}
}

/**
 * patches/web_optimizations/viewport.js - keep --agy-vvh honest while the
 * soft keyboard opens.
 */
function installViewport(global, doc) {
  try {
    if (global.visualViewport) {
      global.visualViewport.addEventListener('resize', function () {
        var vv = global.visualViewport;
        if (vv && vv.height && doc.documentElement) {
          doc.documentElement.style.setProperty(
            '--agy-vvh', Math.round(vv.height) + 'px');
        }
      }, { passive: true });
    }
  } catch (e) {}
}

/**
 * patches/web_optimizations/gpu.js - GPU-accelerate scroll/animation surfaces
 * and isolate layout for lists.
 */
function installGpu(doc) {
  try {
    if (!doc.querySelector('style[data-agy="gpu-acceleration"]')) {
      var gpu = doc.createElement('style');
      gpu.setAttribute('data-agy', 'gpu-acceleration');
      // Promote ONLY the real scroll containers. Never inline <code>/<pre>:
      // per-element layers explode on Mali and saturate RenderThread.
      gpu.textContent =
        'main, [data-testid="chat-container"], .scrollable {' +
        ' transform: translateZ(0);' +
        ' -webkit-overflow-scrolling: touch; }' +
        '[role="listitem"], .message-row, .artifact-viewer {' +
        ' contain: layout style; }' +
        '*{ -webkit-tap-highlight-color: transparent; }';
      (doc.head || doc.documentElement).appendChild(gpu);
    }
  } catch (e) {}
}

/**
 * patches/web_optimizations/mobile_polish.js - Mobile portrait UI polish,
 * switchable Desktop Mode layout (Optimized Modded vs Original Classic),
 * and live UI Studio customization engine (Presets, Viewport Width, Sidebar,
 * Density, Font Scale, Glassmorphism Blur, Corner Radius, Accent Tint,
 * Wallpaper Dim, and Mobile Home Default).
 */
function installMobilePolish(doc) {
  try {
    var isDesktop = false;
    var isDesktopModded = true;
    var initialCfg = {};
    try {
      if (window.Android && typeof window.Android.isDesktopMode === 'function') {
        isDesktop = !!window.Android.isDesktopMode();
      } else {
        isDesktop = localStorage.getItem('ag_desktop_mode') === 'true';
      }
      if (window.Android && typeof window.Android.isDesktopLayoutModded === 'function') {
        isDesktopModded = !!window.Android.isDesktopLayoutModded();
      } else {
        var ml = localStorage.getItem('ag_desktop_layout_modded');
        isDesktopModded = (ml === null) ? true : (ml === 'true');
      }
      if (window.Android && typeof window.Android.getUiCustomJson === 'function') {
        initialCfg = JSON.parse(window.Android.getUiCustomJson() || '{}') || {};
      }
    } catch (_) {}

    var applyViewport = function (targetWidth) {
      if (!isDesktop || !isDesktopModded) return;
      var w = Number(targetWidth) || 860;
      if (w < 700) w = 760;
      if (w > 1440) w = 1280;
      var sw = (window.screen && window.screen.width) ? window.screen.width : 390;
      if (sw > 0 && sw < w) {
        var scale = Math.max(0.32, Math.min(1.0, sw / w)).toFixed(3);
        var vp = doc.querySelector('meta[name="viewport"]');
        if (!vp && doc.head) {
          vp = doc.createElement('meta');
          vp.setAttribute('name', 'viewport');
          doc.head.appendChild(vp);
        }
        if (vp) {
          vp.setAttribute(
            'content',
            'width=' + w + ', initial-scale=' + scale +
            ', minimum-scale=0.30, maximum-scale=3.0, user-scalable=yes'
          );
        }
      }
    };

    if (isDesktop && doc.documentElement) {
      doc.documentElement.classList.add('agy-desktop-mode');
      if (isDesktopModded) {
        doc.documentElement.classList.add('agy-desktop-modded');
        applyViewport(initialCfg.desktopWidth || 860);
      } else {
        doc.documentElement.classList.add('agy-desktop-classic');
      }
    }

    if (!doc.querySelector('style[data-agy="mobile-polish"]')) {
      var baseStyle = doc.createElement('style');
      baseStyle.setAttribute('data-agy', 'mobile-polish');
      baseStyle.textContent =
        'html.agy-desktop-modded body { -webkit-font-smoothing: antialiased; }' +
        'html.agy-desktop-modded [role="tablist"] { overflow-x: auto; scrollbar-width: none; gap: 6px; }' +
        'html.agy-desktop-modded [role="tablist"]::-webkit-scrollbar { display: none; }' +
        '@media (max-width: 768px) {' +
        '  html:not(.agy-desktop-mode), html:not(.agy-desktop-mode) body { overscroll-behavior-y: contain; overflow-x: hidden; }' +
        '  html:not(.agy-desktop-mode) [role="menu"],' +
        '  html:not(.agy-desktop-mode) [role="listbox"],' +
        '  html:not(.agy-desktop-mode) [data-radix-popper-content-wrapper],' +
        '  html:not(.agy-desktop-mode) [role="dialog"] { max-width: calc(100vw - 16px) !important; }' +
        '  pre, code { max-width: 100%; overflow-x: auto; -webkit-overflow-scrolling: touch; }' +
        '  table { display: block; max-width: 100%; overflow-x: auto; -webkit-overflow-scrolling: touch; }' +
        '  button, [role="button"], [role="menuitem"], [role="switch"] { touch-action: manipulation; }' +
        '}';
      (doc.head || doc.documentElement).appendChild(baseStyle);
    }

    var applyUiCustom = function (cfg) {
      try {
        cfg = cfg || {};
        var root = doc.documentElement;
        if (!root) return;

        var deskW = Number(cfg.desktopWidth) || 860;
        var sbW = Number(cfg.sidebarWidth) || 210;
        var density = cfg.density || 'normal';
        var fontScale = Number(cfg.fontScale) || 100;
        var glass = cfg.glassBlur || 'medium';
        var radius = Number(cfg.radius);
        if (!radius || isNaN(radius)) radius = 12;
        var accent = (typeof cfg.accent === 'string') ? cfg.accent.trim() : '';
        var dim = Number(cfg.wallpaperDim) || 0;
        var mobHome = cfg.mobileHomeDefault || 'list';

        applyViewport(deskW);

        // Apply Mobile Home Default preference live
        if (!isDesktop) {
          var wantFull = (mobHome === 'full');
          if (wantFull && !window.__AG_MOBILE_FULL_HOME__) {
            window.__AG_MOBILE_FULL_HOME__ = true;
            window.dispatchEvent(new Event('agy:mobile-home-mode'));
          } else if (!wantFull && window.__AG_MOBILE_FULL_HOME__ && cfg.__fromUser) {
            window.__AG_MOBILE_FULL_HOME__ = false;
            window.dispatchEvent(new Event('agy:mobile-home-mode'));
          }
        }

        var blurPx = glass === 'off' ? '0px' : glass === 'subtle' ? '6px' : glass === 'strong' ? '20px' : '12px';
        var css = [];

        if (isDesktop && isDesktopModded) {
          css.push('html.agy-desktop-modded body { min-width: ' + Math.max(720, deskW - 40) + 'px; }');
          css.push('html.agy-desktop-modded aside, html.agy-desktop-modded nav { min-width: ' + sbW + 'px; }');
        }

        if (density === 'compact') {
          css.push('[data-sidebar-scroll-container] a, [data-sidebar-scroll-container] button { padding-top: 4px !important; padding-bottom: 4px !important; }');
          css.push('main .space-y-6 > * + * { margin-top: 0.75rem !important; }');
        } else if (density === 'cozy') {
          css.push('[data-sidebar-scroll-container] a, [data-sidebar-scroll-container] button { padding-top: 9px !important; padding-bottom: 9px !important; }');
          css.push('main .space-y-6 > * + * { margin-top: 1.75rem !important; }');
        }

        if (fontScale !== 100) {
          css.push('main p, main li, .prose, [data-testid="chat-container"] { font-size: ' + fontScale + '% !important; }');
          css.push('pre, code { font-size: ' + Math.max(85, fontScale - 4) + '% !important; }');
        }

        if (glass === 'off') {
          css.push('* { backdrop-filter: none !important; -webkit-backdrop-filter: none !important; }');
        } else if (glass !== 'medium') {
          css.push('[role="dialog"], form, textarea, .backdrop-blur, .backdrop-blur-md, .backdrop-blur-lg { backdrop-filter: blur(' + blurPx + ') !important; -webkit-backdrop-filter: blur(' + blurPx + ') !important; }');
        }

        if (radius !== 12) {
          css.push('[role="dialog"], form, [data-testid="chat-input-container"], .rounded-xl, .rounded-2xl { border-radius: ' + radius + 'px !important; }');
        }

        if (accent) {
          css.push(':root { --agy-custom-accent: ' + accent + '; }');
          css.push('button[type="submit"], [data-testid="new-conversation-button"] { border-color: ' + accent + ' !important; }');
          css.push('a:hover, [role="switch"][aria-checked="true"] { accent-color: ' + accent + '; }');
        }

        if (dim > 0) {
          var alpha = Math.min(0.75, Math.max(0, dim / 100)).toFixed(2);
          css.push('[data-testid="plugin-theme-home-wallpaper"] { filter: brightness(' + (1 - dim / 120).toFixed(2) + ') !important; }');
          css.push('.agy-home::before { content: ""; position: fixed; inset: 0; pointer-events: none; background: rgba(7, 10, 18, ' + alpha + '); z-index: 0; }');
        }

        // Eco / Low-Power Mode: disable heavy blur & animated SVG/CSS motion
        if (cfg.ecoMode) {
          css.push('*, *::before, *::after { animation-duration: 0.001ms !important; animation-iteration-count: 1 !important; transition-duration: 0.001ms !important; backdrop-filter: none !important; -webkit-backdrop-filter: none !important; }');
        }

        // Custom Gallery Wallpaper override (data URL from AndroidBridge)
        try {
          var wpData = (window.Android && typeof window.Android.getCustomWallpaperDataUrl === 'function')
            ? window.Android.getCustomWallpaperDataUrl() : '';
          if (wpData && wpData.indexOf('data:image/') === 0) {
            css.push('body, .agy-home { background-image: url("' + wpData + '") !important; background-size: cover !important; background-position: center !important; background-attachment: fixed !important; }');
            css.push('[data-testid="plugin-theme-home-wallpaper"] { opacity: 0 !important; }');
          }
        } catch (_) {}

        var dyn = doc.querySelector('style[data-agy="ui-studio"]');
        if (!dyn) {
          dyn = doc.createElement('style');
          dyn.setAttribute('data-agy', 'ui-studio');
          (doc.head || doc.documentElement).appendChild(dyn);
        }
        dyn.textContent = css.join('\n');
      } catch (_) {}
    };

    window.__agApplyUiCustom = function (cfg) {
      if (cfg && typeof cfg === 'object') cfg.__fromUser = true;
      applyUiCustom(cfg);
    };

    // Optional Quick Assistive Dot (OFF by default, toggleable in System -> Mod app)
    var syncQuickDot = function (enabled) {
      try {
        var existing = doc.getElementById('agy-quick-dot');
        if (!enabled) {
          if (existing && existing.parentNode) existing.parentNode.removeChild(existing);
          return;
        }
        if (existing || !doc.body) return;
        if (!doc.querySelector('style[data-agy="quick-dot-css"]')) {
          var qcss = doc.createElement('style');
          qcss.setAttribute('data-agy', 'quick-dot-css');
          qcss.textContent =
            '#agy-quick-dot {' +
            '  position: fixed; right: 10px; bottom: 130px; z-index: 9997;' +
            '  width: 38px; height: 38px; border-radius: 50%;' +
            '  border: 1px solid rgba(56, 189, 248, 0.55);' +
            '  background: rgba(15, 23, 42, 0.72); color: #7dd3fc;' +
            '  font-size: 16px; font-weight: 700; display: flex;' +
            '  align-items: center; justify-content: center;' +
            '  backdrop-filter: blur(8px); -webkit-backdrop-filter: blur(8px);' +
            '  box-shadow: 0 4px 14px rgba(0,0,0,0.35); cursor: pointer;' +
            '  touch-action: manipulation; opacity: 0.85;' +
            '}' +
            '#agy-quick-dot:active { transform: scale(0.92); opacity: 1; }' +
            'body:has([role="dialog"]) #agy-quick-dot { display: none !important; }';
          (doc.head || doc.documentElement).appendChild(qcss);
        }
        var dot = doc.createElement('button');
        dot.id = 'agy-quick-dot';
        dot.type = 'button';
        dot.setAttribute('aria-label', 'Quick Assistive Menu');
        dot.textContent = '⚡';
        dot.addEventListener('click', function (ev) {
          ev.preventDefault();
          ev.stopPropagation();
          try {
            if (window.Android && typeof window.Android.openQuickDotMenu === 'function') {
              window.Android.openQuickDotMenu(window.__AG_NATIVE_BRIDGE_TOKEN__ || '');
            }
          } catch (_) {}
        });
        doc.body.appendChild(dot);
      } catch (_) {}
    };

    window.__agSetQuickDot = syncQuickDot;
    try {
      if (window.Android && typeof window.Android.isQuickDotEnabled === 'function' && window.Android.isQuickDotEnabled()) {
        if (doc.readyState === 'loading') {
          doc.addEventListener('DOMContentLoaded', function () { syncQuickDot(true); }, { once: true });
        } else {
          syncQuickDot(true);
        }
        setTimeout(function () { syncQuickDot(true); }, 1500);
      }
    } catch (_) {}

    applyUiCustom(initialCfg);
  } catch (e) {}
}

/**
 * patches/web_optimizations/public-api.js - install and expose.
 */
var global = window;

if (global.__AG_WEB_OPTIMIZATIONS__) return;
global.__AG_WEB_OPTIMIZATIONS__ = true;

var doc = global.document;
if (!doc) return;

installTaps(doc);
installViewport(global, doc);
installGpu(doc);
installMobilePolish(doc);

global.__agWebOptimizations = { installed: true };


})();
