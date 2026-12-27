/**
 * patches/web_optimizations/mobile_polish.js - Mobile portrait UI polish AND
 * spacious Desktop Mode viewport/layout optimization for Android phones.
 */
function installMobilePolish(doc) {
  try {
    var isDesktop = false;
    try {
      if (window.Android && typeof window.Android.isDesktopMode === 'function') {
        isDesktop = !!window.Android.isDesktopMode();
      } else {
        isDesktop = localStorage.getItem('ag_desktop_mode') === 'true';
      }
    } catch (_) {}

    if (isDesktop && doc.documentElement) {
      doc.documentElement.classList.add('agy-desktop-mode');
      // Give Desktop Mode a real desktop canvas (860px) scaled smoothly to fit
      // the phone screen so sidebars, tabs, and chat panes are never cramped.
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
    }

    if (doc.querySelector('style[data-agy="mobile-polish"]')) return;
    var style = doc.createElement('style');
    style.setAttribute('data-agy', 'mobile-polish');
    style.textContent =
      'html.agy-desktop-mode body {' +
      '  min-width: 820px;' +
      '  -webkit-font-smoothing: antialiased;' +
      '}' +
      'html.agy-desktop-mode [role="tablist"] {' +
      '  overflow-x: auto;' +
      '  scrollbar-width: none;' +
      '  gap: 6px;' +
      '}' +
      'html.agy-desktop-mode [role="tablist"]::-webkit-scrollbar { display: none; }' +
      'html.agy-desktop-mode aside, html.agy-desktop-mode nav {' +
      '  min-width: 200px;' +
      '}' +
      '@media (max-width: 768px) {' +
      '  html:not(.agy-desktop-mode), html:not(.agy-desktop-mode) body { overscroll-behavior-y: contain; }' +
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
  } catch (e) {}
}
