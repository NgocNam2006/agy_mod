/**
 * patches/web_optimizations/mobile_polish.js - Mobile portrait UI polish and
 * switchable Desktop Mode layout (Optimized 860px Modded vs Original Classic).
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
        '}';
      (doc.head || doc.documentElement).appendChild(style);
    }
  } catch (e) {}
}
