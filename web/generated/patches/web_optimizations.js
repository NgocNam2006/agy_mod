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
 * patches/web_optimizations/mobile_polish.js - Mobile portrait UI polish
 * (narrow-screen wrapping for Token Usage / Quota, popover clamping, and
 * touch-friendly targets) scoped to <=768px so Desktop Mode is unaffected.
 */
function installMobilePolish(doc) {
  try {
    if (doc.querySelector('style[data-agy="mobile-polish"]')) return;
    var style = doc.createElement('style');
    style.setAttribute('data-agy', 'mobile-polish');
    style.textContent =
      '@media (max-width: 768px) {' +
      '  html, body { overscroll-behavior-y: contain; }' +
      '  [role="menu"], [role="listbox"], [data-radix-popper-content-wrapper] {' +
      '    max-width: calc(100vw - 16px) !important;' +
      '  }' +
      '  [role="dialog"] {' +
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
      '}';
    (doc.head || doc.documentElement).appendChild(style);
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
