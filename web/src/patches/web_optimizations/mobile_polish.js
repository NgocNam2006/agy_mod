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
