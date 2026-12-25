#!/usr/bin/env python3
"""
web/patch_main.py - Dynamic patcher for web/main.js.

Locates the Appearance settings block and injects the Desktop Mode toggle
if not already present, and restores the Customizations (Trình bổ trợ)
screen inside Settings on 2.43.1+ when plugins are enabled.
Safe, idempotent, and resilient to upstream changes.
"""

import sys
import os
import re


def restore_customizations(content):
    """Remove 2.43.1+ filters that hide Customizations when plugins are enabled."""
    patterns = [
        re.compile(r'[A-Za-z0-9_$]+\.delete\("Customizations"\);?'),
        re.compile(
            r'[A-Za-z0-9_$]+\.get\("plugins"\)&&\([A-Za-z0-9_$]+=[A-Za-z0-9_$]+\.filter\([A-Za-z0-9_$]+=>[A-Za-z0-9_$]+!=="Customizations"\)\);?'
        ),
    ]
    total_removed = 0
    for pat in patterns:
        content, count = pat.subn("", content)
        total_removed += count
    return content, total_removed


def patch_main(file_path):
    if not os.path.isfile(file_path):
        print(f"[web-patch] file not found: {file_path}", file=sys.stderr)
        return False

    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    changed = False

    content, removed_count = restore_customizations(content)
    if removed_count > 0:
        print(f"[web-patch] Restored Customizations screen in Settings (removed {removed_count} filter(s))")
        changed = True
    else:
        print("[web-patch] Customizations visibility already restored in main.js")

    if "Desktop Mode" in content or "ag_desktop_mode" in content:
        print("[web-patch] Desktop Mode toggle already present in main.js")
        if changed:
            with open(file_path, "w", encoding="utf-8") as f:
                f.write(content)
        return True

    # 1. State hook injection pattern in Appearance component:
    # Matches: var C=g!==3,D=g!==2,E=F=>G=>{F===t&&v(G)}; or legacy var B=f!==3,C=f!==2,D=E=>G=>{E===r&&u(G)};
    hook_pattern = re.compile(r'(var\s+[A-Za-z0-9_$]+=[A-Za-z0-9_$]+!==3,\s*[A-Za-z0-9_$]+=[A-Za-z0-9_$]+!==2,\s*[A-Za-z0-9_$]+=[A-Za-z0-9_$]+=>\s*[A-Za-z0-9_$]+=>\{.*?\};)')
    hook_match = hook_pattern.search(content)

    # 2. JSX Theme element injection: find Theme element in Appearance
    theme_idx = content.find('{label:"Theme"')
    theme_match = None
    react_id = "A"
    if theme_idx != -1:
        # Search backwards within a reasonable window (e.g. 100 chars) for createElement
        window_start = max(0, theme_idx - 100)
        window_end = min(len(content), theme_idx + 500)
        window_text = content[window_start:window_end]
        theme_pattern = re.compile(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:"Theme",.*?onSelect:[A-Za-z0-9_$]+\}\)'
        )
        theme_match = theme_pattern.search(window_text)
        if theme_match:
            react_id = theme_match.group(1)

    if not hook_match or not theme_match:
        # 2.43.1+ Appearance screen pattern:
        # var JKc=()=>{var a=wk().get("getThemeCustomizer"),...;return I.createElement(NW,{title:g,description:h},I.createElement(bX,{screen:"Appearance"}),...)}
        app_pat = re.compile(
            r'([A-Za-z0-9_$]+)=>\s*\{\s*var\s+[A-Za-z0-9_$]+=[^;]+get\("getThemeCustomizer"\).*?return\s+([A-Za-z0-9_$]+)\.createElement\([A-Za-z0-9_$]+,\{title:[^}]+?\},([A-Za-z0-9_$]+\.createElement\([A-Za-z0-9_$]+,\{screen:"Appearance"\}\))',
            re.S,
        )
        # Match `()=>{var a=...get("getThemeCustomizer")...return R.createElement(...,{title:...},R.createElement(bX,{screen:"Appearance"})`
        app_pat2 = re.compile(
            r'(\(\)=>\{)(var\s+[A-Za-z0-9_$]+=[^;]+?get\("getThemeCustomizer"\).*?return\s+([A-Za-z0-9_$]+)\.createElement\([A-Za-z0-9_$]+,\{title:[^}]+?\},)([A-Za-z0-9_$]+\.createElement\([A-Za-z0-9_$]+,\{screen:"Appearance"\}\))',
            re.S,
        )
        m2 = app_pat2.search(content)
        if not m2:
            print(f"[web-patch] patterns not matched: hook={bool(hook_match)}, theme={bool(theme_match)}, v243=False", file=sys.stderr)
            return False

        react_id = m2.group(3)
        # Detect card wrapper (xW, vW) and toggle row (yKc) from nearby IKc / GKc definitions
        pre_window = content[max(0, m2.start() - 1200):m2.start()]
        wrap_m = re.search(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\([A-Za-z0-9_$]+,null\)\)\)',
            pre_window,
        )
        row_m = re.search(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:[A-Za-z0-9_$]+,description:[A-Za-z0-9_$]+,checked:[A-Za-z0-9_$]+,onCheckedChange:[A-Za-z0-9_$]+\}\)',
            pre_window,
        )
        if not wrap_m or not row_m:
            print(f"[web-patch] 2.43.1 card/row components not found: wrap={bool(wrap_m)}, row={bool(row_m)}", file=sys.stderr)
            return False

        card_outer = wrap_m.group(2)
        card_inner = wrap_m.group(3)
        toggle_row = row_m.group(2)

        injected_hook = (
            f"var [isDesktop,setIsDesktop]=(0,{react_id}.useState)(()=>{{"
            "try{if(window.Android&&typeof window.Android.isDesktopMode==='function')return window.Android.isDesktopMode();"
            "var s=localStorage.getItem('ag_desktop_mode');return s===null?!1:s==='true'}catch(_){return !1}});"
            f"var onDesktopToggle=(0,{react_id}.useCallback)(v=>{{"
            "setIsDesktop(v);try{localStorage.setItem('ag_desktop_mode',String(v));"
            "if(window.Android&&typeof window.Android.setDesktopMode==='function')window.Android.setDesktopMode(v)}catch(_){}},[]);"
        )
        injected_elem = (
            f',{react_id}.createElement({card_outer},null,'
            f'{react_id}.createElement({card_inner},null,'
            f'{react_id}.createElement({toggle_row},{{label:"Desktop Mode",'
            'description:"Use desktop viewport and user agent for the workspace",'
            'checked:isDesktop,onCheckedChange:onDesktopToggle})))'
        )
        replacement = m2.group(1) + injected_hook + m2.group(2) + m2.group(4) + injected_elem
        content = content[:m2.start()] + replacement + content[m2.end():]

        with open(file_path, "w", encoding="utf-8") as f:
            f.write(content)

        print("[web-patch] Successfully patched Desktop Mode toggle into main.js (2.43.1+ Appearance screen)")
        return True

    orig_hook = hook_match.group(1)
    injected_hook = (
        f"var [isDesktop,setIsDesktop]=(0,{react_id}.useState)(()=>{{"
        "try{if(window.Android&&typeof window.Android.isDesktopMode==='function')return window.Android.isDesktopMode();"
        "var s=localStorage.getItem('ag_desktop_mode');return s===null?!1:s==='true'}catch(_){return !1}});"
        f"var onDesktopToggle=(0,{react_id}.useCallback)(v=>{{"
        "setIsDesktop(v);try{localStorage.setItem('ag_desktop_mode',String(v));"
        "if(window.Android&&typeof window.Android.setDesktopMode==='function')window.Android.setDesktopMode(v)}catch(_){}},[]);"
        + orig_hook
    )

    # Detect switch and setting item components
    # Look for setting item component used with rightElement or contrast setting
    item_comp = "v3"
    switch_comp = "dX"
    re_idx = content.find('rightElement:')
    if re_idx != -1:
        re_window = content[max(0, re_idx - 150):min(len(content), re_idx + 150)]
        item_m = re.search(r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:[^,]+,description:[^,]+,rightElement:', re_window)
        if item_m:
            item_comp = item_m.group(2)
        sw_m = re.search(r'rightElement:[A-Za-z0-9_$]+\.createElement\(([A-Za-z0-9_$]+),\{checked:', re_window)
        if sw_m:
            switch_comp = sw_m.group(1)

    orig_theme = theme_match.group(0)
    injected_theme = (
        orig_theme
        + f',{react_id}.createElement({item_comp},{{label:"Desktop Mode",description:"Use desktop viewport and user agent for the workspace",'
        + f'rightElement:{react_id}.createElement({switch_comp},{{checked:isDesktop,onCheckedChange:onDesktopToggle}})}})'
    )

    content = content.replace(orig_hook, injected_hook, 1)
    content = content.replace(orig_theme, injected_theme, 1)

    with open(file_path, "w", encoding="utf-8") as f:
        f.write(content)

    print("[web-patch] Successfully patched Desktop Mode toggle into main.js (mobile by default, English)")
    return True

if __name__ == "__main__":
    path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "main.js")
    if not patch_main(path):
        sys.exit(1)
