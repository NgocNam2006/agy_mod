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
 * and Mobile "New Conversation" quick button matching Desktop UX.
 */
function installMobilePolish(doc) {
  try {
    var isDesktop = false;
    var isDesktopModded = true;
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
    } catch (_) {}

    if (isDesktop && doc.documentElement) {
      doc.documentElement.classList.add('agy-desktop-mode');
      if (isDesktopModded) {
        doc.documentElement.classList.add('agy-desktop-modded');
        var targetWidth = 860;
        var sw = (window.screen && window.screen.width) ? window.screen.width : 390;
        if (sw > 0 && sw < targetWidth) {
          var scale = Math.max(0.40, Math.min(1.0, sw / targetWidth)).toFixed(3);
          var vp = doc.querySelector('meta[name="viewport"]');
          if (!vp && doc.head) {
            vp = doc.createElement('meta');
            vp.setAttribute('name', 'viewport');
            doc.head.appendChild(vp);
          }
          if (vp) {
            vp.setAttribute(
              'content',
              'width=' + targetWidth + ', initial-scale=' + scale +
              ', minimum-scale=0.35, maximum-scale=3.0, user-scalable=yes'
            );
          }
        }
      } else {
        doc.documentElement.classList.add('agy-desktop-classic');
      }
    }

    if (!doc.querySelector('style[data-agy="mobile-polish"]')) {
      var style = doc.createElement('style');
      style.setAttribute('data-agy', 'mobile-polish');
      style.textContent =
        'html.agy-desktop-modded body {' +
        '  min-width: 820px;' +
        '  -webkit-font-smoothing: antialiased;' +
        '}' +
        'html.agy-desktop-modded [role="tablist"] {' +
        '  overflow-x: auto;' +
        '  scrollbar-width: none;' +
        '  gap: 6px;' +
        '}' +
        'html.agy-desktop-modded [role="tablist"]::-webkit-scrollbar { display: none; }' +
        'html.agy-desktop-modded aside, html.agy-desktop-modded nav {' +
        '  min-width: 210px;' +
        '}' +
        '@media (max-width: 768px) {' +
        '  html:not(.agy-desktop-mode), html:not(.agy-desktop-mode) body {' +
        '    overscroll-behavior-y: contain;' +
        '    overflow-x: hidden;' +
        '  }' +
        '  html:not(.agy-desktop-mode) [role="menu"],' +
        '  html:not(.agy-desktop-mode) [role="listbox"],' +
        '  html:not(.agy-desktop-mode) [data-radix-popper-content-wrapper],' +
        '  html:not(.agy-desktop-mode) [role="dialog"] {' +
        '    max-width: calc(100vw - 16px) !important;' +
        '  }' +
        '  pre, code {' +
        '    max-width: 100%;' +
        '    overflow-x: auto;' +
        '    -webkit-overflow-scrolling: touch;' +
        '  }' +
        '  table {' +
        '    display: block;' +
        '    max-width: 100%;' +
        '    overflow-x: auto;' +
        '    -webkit-overflow-scrolling: touch;' +
        '  }' +
        '  button, [role="button"], [role="menuitem"], [role="switch"] {' +
        '    touch-action: manipulation;' +
        '  }' +
        '}' +
        '#agy-mobile-new-chat-btn {' +
        '  position: fixed;' +
        '  top: 10px;' +
        '  right: 92px;' +
        '  z-index: 9998;' +
        '  display: inline-flex;' +
        '  align-items: center;' +
        '  gap: 4px;' +
        '  padding: 5px 10px;' +
        '  border-radius: 999px;' +
        '  border: 1px solid rgba(148, 163, 184, 0.35);' +
        '  background: rgba(15, 23, 42, 0.78);' +
        '  color: #f8fafc;' +
        '  font-size: 12px;' +
        '  font-weight: 600;' +
        '  line-height: 1.2;' +
        '  backdrop-filter: blur(8px);' +
        '  -webkit-backdrop-filter: blur(8px);' +
        '  box-shadow: 0 2px 8px rgba(0,0,0,0.28);' +
        '  cursor: pointer;' +
        '}' +
        '#agy-mobile-new-chat-btn:active { transform: scale(0.95); }' +
        'body:has([role="dialog"]) #agy-mobile-new-chat-btn { display: none !important; }';
      (doc.head || doc.documentElement).appendChild(style);
    }

    // Mobile-only quick "New Conversation" button (matching Desktop UX)
    if (!isDesktop) {
      var mountNewChatBtn = function () {
        if (!doc.body || doc.getElementById('agy-mobile-new-chat-btn')) return;
        var btn = doc.createElement('button');
        btn.id = 'agy-mobile-new-chat-btn';
        btn.type = 'button';
        btn.setAttribute('aria-label', 'New Conversation');
        btn.textContent = '+ New';
        btn.addEventListener('click', function (ev) {
          ev.preventDefault();
          ev.stopPropagation();
          try {
            var candidates = doc.querySelectorAll('button, [role="button"], a');
            for (var i = 0; i < candidates.length; i++) {
              var el = candidates[i];
              if (el === btn) continue;
              var label = ((el.getAttribute('aria-label') || '') + ' ' +
                           (el.getAttribute('title') || '') + ' ' +
                           (el.getAttribute('data-testid') || '') + ' ' +
                           (el.textContent || '')).toLowerCase();
              if (label.indexOf('new conversation') !== -1 ||
                  label.indexOf('new chat') !== -1 ||
                  label.indexOf('cuộc trò chuyện mới') !== -1 ||
                  label.indexOf('new-conversation') !== -1 ||
                  label.indexOf('new_conversation') !== -1) {
                el.click();
                return;
              }
            }
            // Fallback: dispatch keyboard shortcut or reset to root conversation view
            doc.dispatchEvent(new KeyboardEvent('keydown', {
              key: 'n', code: 'KeyN', ctrlKey: true, shiftKey: true, bubbles: true
            }));
            if (window.location && window.location.pathname && window.location.pathname !== '/') {
              window.location.hash = '';
              window.history.pushState({}, '', '/');
              window.dispatchEvent(new PopStateEvent('popstate'));
            }
          } catch (_) {}
        });
        doc.body.appendChild(btn);
      };
      if (doc.readyState === 'loading') {
        doc.addEventListener('DOMContentLoaded', mountNewChatBtn, { once: true });
      } else {
        mountNewChatBtn();
      }
      setTimeout(mountNewChatBtn, 1500);
    }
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
