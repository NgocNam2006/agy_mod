#!/usr/bin/env python3
"""
web/patch_main.py - Dynamic, resilient patcher for web/main.js.

Applies modular, idempotent patches to the upstream Antigravity Web UI bundle:
  1. Restore Customizations (Trình bổ trợ) screen in Settings on 2.43.1+.
  2. Inject Shizuku Connect, Quick Skills (+ Clean Junk), Device Info, and
     GitHub Update (OTA) cards under General settings on 2.43.1+.
  3. Inject Desktop Mode toggle, Desktop Layout switch (Optimized Modded vs
     Original Classic), and Mod Tools card into Appearance settings.

Prints a structured per-patch summary so upstream bundle changes are easy to diagnose.
"""

import os
import re
import sys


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


def build_mod_tools_callback(react_id):
    return (
        f"var [isDesktopModded,setIsDesktopModded]=(0,{react_id}.useState)(()=>{{"
        "try{if(window.Android&&typeof window.Android.isDesktopLayoutModded==='function')return window.Android.isDesktopLayoutModded();"
        "var s=localStorage.getItem('ag_desktop_layout_modded');return s===null?!0:s==='true'}catch(_){return !0}});"
        f"var onDesktopLayoutToggle=(0,{react_id}.useCallback)(v=>{{"
        "setIsDesktopModded(v);try{localStorage.setItem('ag_desktop_layout_modded',String(v));"
        "if(window.Android&&typeof window.Android.setDesktopLayoutModded==='function')window.Android.setDesktopLayoutModded(v)}catch(_){}},[]);"
        f"var onOpenModTools=(0,{react_id}.useCallback)(()=>{{"
        "try{if(window.Android&&typeof window.Android.openModTools==='function')"
        "window.Android.openModTools(window.__AG_NATIVE_BRIDGE_TOKEN__||'')}catch(_){}},[]);"
    )


def build_mod_tools_card_v243(react_id, card_outer, card_inner, toggle_row):
    return (
        f",{react_id}.createElement({card_outer},null,"
        f"{react_id}.createElement({card_inner},null,"
        f'{react_id}.createElement({toggle_row},{{label:"Desktop Layout (Modded)",'
        'description:"ON = Optimized spacious 860px layout; OFF = Original classic layout",'
        'checked:isDesktopModded,onCheckedChange:onDesktopLayoutToggle}})))'
        f",{react_id}.createElement({card_outer},null,"
        f"{react_id}.createElement({card_inner},null,"
        f'{react_id}.createElement("div",{{role:"button",tabIndex:0,onClick:onOpenModTools,'
        'style:{display:"flex",alignItems:"center",justifyContent:"space-between",gap:"12px",'
        'width:"100%",padding:"12px 16px",cursor:"pointer",textAlign:"left"}},'
        f'{react_id}.createElement("div",{{style:{{minWidth:0,flex:"1 1 auto"}}}},'
        f'{react_id}.createElement("div",{{style:{{fontSize:"14px",fontWeight:500}}}},"Mod Tools"),'
        f'{react_id}.createElement("div",{{style:{{fontSize:"12px",opacity:0.72,marginTop:"2px"}}}},'
        '"Backup, restore, UI scale, proxy, system health, logs, and OTA")),'
        f'{react_id}.createElement("span",{{style:{{fontSize:"13px",fontWeight:600,opacity:0.85,flexShrink:0}}}},"Open \u203a"))))'
    )


def patch_general_v243(content):
    """Inject Shizuku, Quick Skills (+ Clean Junk), Device Info, and GitHub OTA under General."""
    if "Quick Skills" in content and "Device Info" in content and "Shizuku" in content:
        return content, False, "already_present"

    pat = re.compile(
        r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{title:[^,}]+,id:"general-interface-layout"\},[^)]+\)\),[^,]+,(\1\.createElement\([A-Za-z0-9_$]+,\{screen:"General"\}\))'
    )
    m = pat.search(content)
    if not m:
        return content, False, "general_anchor_not_found"

    r = m.group(1)
    card_outer = m.group(2)

    shizuku_card = (
        f',{r}.createElement({card_outer},{{id:"agy-mod-shizuku"}},'
        f'{r}.createElement("div",{{role:"button",tabIndex:0,'
        'onClick:()=>{try{window.Android&&window.Android.connectShizuku(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},'
        'style:{display:"flex",alignItems:"center",justifyContent:"space-between",gap:"12px",'
        'padding:"14px 16px",cursor:"pointer"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 auto"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"Shizuku (ADB Shell)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.75,marginTop:"2px"}}}},'
        '"Check rish uid=2000 authorization or launch Shizuku service")),'
        f'{r}.createElement("span",{{style:{{fontSize:"12px",fontWeight:600,opacity:0.9,flexShrink:0}}}},"Connect \u203a")))'
    )

    quick_skills_card = (
        f',{r}.createElement({card_outer},{{id:"agy-mod-quick-skills"}},'
        f'{r}.createElement("div",{{style:{{display:"flex",flexWrap:"wrap",alignItems:"center",'
        'justifyContent:"space-between",gap:"12px",padding:"14px 16px"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 200px"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"Quick Skills (C\u00e0i Skill nhanh)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.75,marginTop:"2px"}}}},'
        '"Install individual/category skills (Node, Python, PHP, SQL, Firebase, Rust, Java, GitHub, Gemini) or from URL")),'
        f'{r}.createElement("div",{{style:{{display:"flex",alignItems:"center",gap:"8px",flexShrink:0}}}},'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openQuickSkills(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 12px",borderRadius:"8px",fontSize:"12px",fontWeight:600,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"Install"),'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openJunkCleaner(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 10px",borderRadius:"8px",fontSize:"12px",opacity:0.85,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"D\u1ecdn skill r\u00e1c"))))'
    )

    device_info_card = (
        f',{r}.createElement({card_outer},{{id:"agy-mod-device-info"}},'
        f'{r}.createElement("div",{{role:"button",tabIndex:0,'
        'onClick:()=>{try{window.Android&&window.Android.openDeviceInfo(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},'
        'style:{display:"flex",alignItems:"center",justifyContent:"space-between",gap:"12px",'
        'padding:"14px 16px",cursor:"pointer"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 auto"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"Device Info (Th\u00f4ng tin thi\u1ebft b\u1ecb)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.75,marginTop:"2px"}}}},'
        '"CPU, RAM, Storage, Android API, Core version, Port & Shizuku status")),'
        f'{r}.createElement("span",{{style:{{fontSize:"12px",fontWeight:600,opacity:0.9,flexShrink:0}}}},"View \u203a")))'
    )

    ota_card = (
        f',{r}.createElement({card_outer},{{id:"agy-mod-github-ota"}},'
        f'{r}.createElement("div",{{role:"button",tabIndex:0,'
        'onClick:()=>{try{window.Android&&window.Android.checkUpdates(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},'
        'style:{display:"flex",alignItems:"center",justifyContent:"space-between",gap:"12px",'
        'padding:"14px 16px",cursor:"pointer"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 auto"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"GitHub Update (OTA)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.75,marginTop:"2px"}}}},'
        '"Read Markdown changelog & download/install APK directly in-app")),'
        f'{r}.createElement("span",{{style:{{fontSize:"12px",fontWeight:600,opacity:0.9,flexShrink:0}}}},"Check OTA \u203a")))'
    )

    insert_pos = m.end()
    content = (
        content[:insert_pos]
        + shizuku_card
        + quick_skills_card
        + device_info_card
        + ota_card
        + content[insert_pos:]
    )
    return content, True, "patched_v243"


def patch_appearance_v243(content):
    """Patch 2.43.1+ Appearance screen with Desktop Mode, Desktop Layout switch & Mod Tools."""
    app_pat = re.compile(
        r'(\(\)=>\{)(var\s+[A-Za-z0-9_$]+=[^;]+?get\("getThemeCustomizer"\).*?return\s+([A-Za-z0-9_$]+)\.createElement\([A-Za-z0-9_$]+,\{title:[^}]+?\},)([A-Za-z0-9_$]+\.createElement\([A-Za-z0-9_$]+,\{screen:"Appearance"\}\))',
        re.S,
    )
    m = app_pat.search(content)
    if not m:
        return content, False, "v243_appearance_not_found"

    react_id = m.group(3)
    pre_window = content[max(0, m.start() - 1200):m.start()]
    wrap_m = re.search(
        r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\([A-Za-z0-9_$]+,null\)\)\)',
        pre_window,
    )
    row_m = re.search(
        r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:[A-Za-z0-9_$]+,description:[A-Za-z0-9_$]+,checked:[A-Za-z0-9_$]+,onCheckedChange:[A-Za-z0-9_$]+\}\)',
        pre_window,
    )
    if not wrap_m or not row_m:
        return content, False, f"v243_components_missing(wrap={bool(wrap_m)},row={bool(row_m)})"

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
        + build_mod_tools_callback(react_id)
    )
    injected_elem = (
        f',{react_id}.createElement({card_outer},null,'
        f'{react_id}.createElement({card_inner},null,'
        f'{react_id}.createElement({toggle_row},{{label:"Desktop Mode",'
        'description:"Use desktop viewport and user agent for the workspace",'
        'checked:isDesktop,onCheckedChange:onDesktopToggle})))'
        + build_mod_tools_card_v243(react_id, card_outer, card_inner, toggle_row)
    )

    replacement = m.group(1) + injected_hook + m.group(2) + m.group(4) + injected_elem
    content = content[:m.start()] + replacement + content[m.end():]
    return content, True, "patched_v243"


def patch_appearance_legacy(content):
    """Patch legacy (<2.43.1) Appearance screen with Desktop Mode toggle."""
    hook_pattern = re.compile(
        r'(var\s+[A-Za-z0-9_$]+=[A-Za-z0-9_$]+!==3,\s*[A-Za-z0-9_$]+=[A-Za-z0-9_$]+!==2,\s*[A-Za-z0-9_$]+=[A-Za-z0-9_$]+=>\s*[A-Za-z0-9_$]+=>\{.*?\};)'
    )
    hook_match = hook_pattern.search(content)

    theme_idx = content.find('{label:"Theme"')
    theme_match = None
    react_id = "A"
    if theme_idx != -1:
        window_text = content[max(0, theme_idx - 100):min(len(content), theme_idx + 500)]
        theme_pattern = re.compile(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:"Theme",.*?onSelect:[A-Za-z0-9_$]+\}\)'
        )
        theme_match = theme_pattern.search(window_text)
        if theme_match:
            react_id = theme_match.group(1)

    if not hook_match or not theme_match:
        return content, False, f"legacy_not_matched(hook={bool(hook_match)},theme={bool(theme_match)})"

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

    item_comp = "v3"
    switch_comp = "dX"
    re_idx = content.find('rightElement:')
    if re_idx != -1:
        re_window = content[max(0, re_idx - 150):min(len(content), re_idx + 150)]
        item_m = re.search(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:[^,]+,description:[^,]+,rightElement:',
            re_window,
        )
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
    return content, True, "patched_legacy"


def patch_main(file_path):
    if not os.path.isfile(file_path):
        print(f"[web-patch] file not found: {file_path}", file=sys.stderr)
        return False

    with open(file_path, "r", encoding="utf-8") as f:
        content = f.read()

    results = {}
    changed = False

    # Patch 1: Restore Customizations (Trình bổ trợ) in Settings
    content, removed_count = restore_customizations(content)
    if removed_count > 0:
        results["customizations"] = f"restored({removed_count})"
        changed = True
    else:
        results["customizations"] = "already_ok"

    # Patch 2: Shizuku, Quick Skills (+ Clean Junk), Device Info, GitHub OTA under General
    content, gen_ok, gen_status = patch_general_v243(content)
    results["general_mod"] = gen_status
    if gen_ok:
        changed = True

    # Patch 3: Desktop Mode + Desktop Layout switch + Mod Tools in Appearance Settings
    if "Desktop Mode" in content or "ag_desktop_mode" in content:
        results["appearance"] = "already_present"
    else:
        content, ok, status = patch_appearance_v243(content)
        if not ok:
            content, ok, legacy_status = patch_appearance_legacy(content)
            status = legacy_status if ok else f"{status};{legacy_status}"
        results["appearance"] = status
        if ok:
            changed = True
        else:
            print(f"[web-patch] ERROR: appearance patch failed ({status})", file=sys.stderr)
            return False

    if changed:
        with open(file_path, "w", encoding="utf-8") as f:
            f.write(content)

    summary = ", ".join(f"{k}={v}" for k, v in results.items())
    print(f"[web-patch] summary: {summary}")
    return True


if __name__ == "__main__":
    path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(__file__), "main.js")
    if not patch_main(path):
        sys.exit(1)
