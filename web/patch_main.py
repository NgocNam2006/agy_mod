#!/usr/bin/env python3
"""
web/patch_main.py - Dynamic, resilient patcher for web/main.js.

Applies modular, idempotent patches to the upstream Antigravity Web UI bundle:
  1. Restore Customizations (Trình bổ trợ) screen in Settings on 2.43.1+.
  2. Add a dedicated "Mod app" tab under Settings -> System (Hệ thống -> Mod app)
     hosting ALL modded sections cleanly in one place:
       - Desktop Mode toggle + Desktop Layout (Modded vs Classic) toggle
       - Mod Tools (HyperOS Bottom Sheet dashboard)
       - Quick Skills (Cài Skill nhanh) + Clean Junk Skills (Dọn skill rác)
       - GitHub Access Token (shown ONLY when GitHub skill/plugin is installed)
       - Shizuku (ADB Shell) connector
       - Device Info (Thông tin thiết bị)
       - GitHub Update (OTA)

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


def patch_mod_app_tab_v243(content):
    """Add Settings -> System -> 'Mod app' tab hosting all modded controls."""
    if 'screen:"Mod app"' in content and "AgyModAppScreen" in content:
        return content, False, "already_present"

    # Detect React identifier + screen wrapper (NW) + card wrappers (xW, vW) + toggle row (yKc)
    app_pat = re.compile(
        r'var\s+([A-Za-z0-9_$]+)=\(\)=>\{var\s+[A-Za-z0-9_$]+=[^;]+?get\("getThemeCustomizer"\).*?return\s+([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{title:[^}]+?\},\2\.createElement\([A-Za-z0-9_$]+,\{screen:"Appearance"\}\)',
        re.S,
    )
    app_m = app_pat.search(content)
    if not app_m:
        return content, False, "v243_appearance_symbols_not_found"

    app_comp = app_m.group(1)
    r = app_m.group(2)
    screen_wrap = app_m.group(3)

    pre_window = content[max(0, app_m.start() - 1200):app_m.start()]
    wrap_m = re.search(
        r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\(([A-Za-z0-9_$]+),null,\1\.createElement\([A-Za-z0-9_$]+,null\)\)\)',
        pre_window,
    )
    row_m = re.search(
        r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{label:[A-Za-z0-9_$]+,description:[A-Za-z0-9_$]+,checked:[A-Za-z0-9_$]+,onCheckedChange:[A-Za-z0-9_$]+\}\)',
        pre_window,
    )
    if not wrap_m or not row_m:
        return content, False, f"v243_card_components_missing(wrap={bool(wrap_m)},row={bool(row_m)})"

    card_outer = wrap_m.group(2)
    card_inner = wrap_m.group(3)
    toggle_row = row_m.group(2)

    # 1. Register {screen:"Mod app",section:"system"} right after Environments in cHc
    env_entry = '{screen:"Environments",section:"system"}'
    if env_entry not in content:
        return content, False, "env_section_entry_not_found"
    content = content.replace(
        env_entry,
        env_entry + ',{screen:"Mod app",section:"system"}',
        1,
    )

    # 2. Ensure Mod app always passes visibility filter in gHc
    ghc_pat = re.compile(
        r'(function\s+[A-Za-z0-9_$]+\(([A-Za-z0-9_$]+),([A-Za-z0-9_$]+)\)\{return\s+[A-Za-z0-9_$]+\.map\(([A-Za-z0-9_$]+)=>\4\.screen\)\.filter\(\4=>\([^\n;]+?\)&&)(\2\(\4\))(\)\})'
    )
    content, ghc_n = ghc_pat.subn(r'\1(\4==="Mod app"||\5)\6', content, count=1)
    if ghc_n == 0:
        return content, False, "ghc_filter_not_found"

    # 3. Label in OW() switch
    ow_pat = re.compile(r'(case\s*"Environments":return\s+chrome\.i18n\.getMessage\("[^"]+"\);)')
    content, ow_n = ow_pat.subn(r'\1case "Mod app":return"Mod app";', content, count=1)
    if ow_n == 0:
        return content, False, "ow_label_not_found"

    # 4. Icon in sidebar icon switch
    icon_pat = re.compile(r'(case\s*"Environments":case\s*"Credentials":return"terminal";)')
    content, icon_n = icon_pat.subn(r'\1case "Mod app":return"tune";', content, count=1)
    if icon_n == 0:
        return content, False, "icon_switch_not_found"

    # 5. Define AgyModAppScreen right before Appearance component and wire case "Mod app" in screen switch
    def action_card(card_id, title, desc, cta, method):
        return (
            f'{r}.createElement({card_outer},{{id:"{card_id}"}},'
            f'{r}.createElement({card_inner},null,'
            f'{r}.createElement("div",{{role:"button",tabIndex:0,'
            f'onClick:()=>{{try{{window.Android&&window.Android.{method}(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
            'style:{display:"flex",alignItems:"center",justifyContent:"space-between",gap:"12px",'
            'width:"100%",padding:"12px 16px",cursor:"pointer",textAlign:"left"}},'
            f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 auto"}}}},'
            f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"{title}"),'
            f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.74,marginTop:"2px"}}}},"{desc}")),'
            f'{r}.createElement("span",{{style:{{fontSize:"12px",fontWeight:600,opacity:0.9,flexShrink:0}}}},"{cta}"))))'
        )

    def sec_hdr(text):
        return (
            f'{r}.createElement("div",{{style:{{fontSize:"11px",fontWeight:700,letterSpacing:"0.06em",'
            'textTransform:"uppercase",opacity:0.62,padding:"8px 4px 0px"}},"' + text + '")'
        )

    def filt_card(card_id, title, desc, cta, method, kw, is_pro=False):
        cond = f'match("{kw}",{"!0" if is_pro else "!1"})'
        return f'{cond}&&' + action_card(card_id, title, desc, cta, method)

    quick_skills_card = (
        'match("skill quick skills cai ky nang don rac junk",!1)&&'
        + f'{r}.createElement({card_outer},{{id:"agy-mod-quick-skills"}},'
        f'{r}.createElement({card_inner},null,'
        f'{r}.createElement("div",{{style:{{display:"flex",flexWrap:"wrap",alignItems:"center",'
        'justifyContent:"space-between",gap:"12px",width:"100%",padding:"12px 16px"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 200px"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"C\\u00e0i k\\u1ef9 n\\u0103ng AI (Quick Skills)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.74,marginTop:"2px"}}}},'
        '"C\\u00e0i th\\u00eam k\\u1ef9 n\\u0103ng Web, Python, PHP, SQL, Firebase, GitHub gi\\u00fap AI code chu\\u1ea9n h\\u01a1n")),'
        f'{r}.createElement("div",{{style:{{display:"flex",alignItems:"center",gap:"8px",flexShrink:0}}}},'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openQuickSkills(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 12px",borderRadius:"8px",fontSize:"12px",fontWeight:600,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"C\\u00e0i Skill"),'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openJunkCleaner(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 10px",borderRadius:"8px",fontSize:"12px",opacity:0.85,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"D\\u1ecdn r\\u00e1c")))))'
    )

    gh_token_card = (
        'hasGhSkill&&match("github token pat",!1)&&'
        + action_card(
            "agy-mod-gh-token",
            "GitHub Access Token",
            "L\\u01b0u $GITHUB_TOKEN cho d\\u1ef1 \\u00e1n & skill GitHub (t\\u1ef1 hi\\u1ec7n khi \\u0111\\u00e3 c\\u00e0i skill GitHub)",
            "Token \\u203a",
            "openGitHubToken",
        )
    )

    beginner_banner = (
        f'{r}.createElement({card_outer},{{id:"agy-mod-beginner-banner"}},'
        f'{r}.createElement({card_inner},null,'
        f'{r}.createElement("div",{{style:{{padding:"14px 16px",display:"flex",flexDirection:"column",gap:"10px"}}}},'
        f'{r}.createElement("div",null,'
        f'{r}.createElement("div",{{style:{{fontSize:"15px",fontWeight:700}}}},"B\\u1eaft \\u0111\\u1ea7u nhanh cho Ng\\u01b0\\u1eddi m\\u1edbi"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.78,marginTop:"3px"}}}},'
        '"Ch\\u1ebf \\u0111\\u1ed9 C\\u01a1 b\\u1ea3n ch\\u1ec9 hi\\u1ec7n c\\u00e1c c\\u00f4ng c\\u1ee5 thi\\u1ebft y\\u1ebfu nh\\u1ea5t \\u0111\\u1ec3 d\\u1ec5 d\\u00f9ng. B\\u1ea1n c\\u00f3 th\\u1ec3 b\\u1eadt Ch\\u1ebf \\u0111\\u1ed9 \\u0110\\u1ea7y \\u0111\\u1ee7 (Pro) b\\u1ea5t c\\u1ee9 l\\u00fac n\\u00e0o.")),'
        f'{r}.createElement("div",{{style:{{display:"flex",flexWrap:"wrap",gap:"8px"}}}},'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openBeginnerGuide(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"7px 14px",borderRadius:"9px",fontSize:"12.5px",fontWeight:600,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"H\\u01b0\\u1edbng d\\u1eabn 4 b\\u01b0\\u1edbc \\u203a"),'
        f'{r}.createElement("button",{{type:"button",onClick:()=>onBeginnerToggle(!isBeginner),'
        'style:{padding:"7px 12px",borderRadius:"9px",fontSize:"12.5px",fontWeight:600,cursor:"pointer",'
        'border:"1px solid currentColor",opacity:0.88,background:"transparent"}},'
        'isBeginner?"Ch\\u1ebf \\u0111\\u1ed9: C\\u01a1 b\\u1ea3n (B\\u1ea5m m\\u1edf Pro)":"Ch\\u1ebf \\u0111\\u1ed9: \\u0110\\u1ea7y \\u0111\\u1ee7 (V\\u1ec1 C\\u01a1 b\\u1ea3n)")),'
        f'{r}.createElement("input",{{type:"text",value:q,onChange:e=>setQ(e.target.value),'
        'placeholder:"T\\u00ecm nhanh: web, git, sao l\\u01b0u, giao di\\u1ec7n, skill, api...",'
        'style:{width:"100%",padding:"8px 12px",borderRadius:"9px",fontSize:"12.5px",'
        'border:"1px solid rgba(148,163,184,0.35)",background:"transparent",color:"inherit",outline:"none"}}))))'
    )

    mod_screen_def = (
        f"var AgyModAppScreen=()=>{{var [isDesktop,setIsDesktop]=(0,{r}.useState)(()=>{{"
        "try{if(window.Android&&typeof window.Android.isDesktopMode==='function')return window.Android.isDesktopMode();"
        "var s=localStorage.getItem('ag_desktop_mode');return s===null?!1:s==='true'}catch(_){return !1}});"
        f"var onDesktopToggle=(0,{r}.useCallback)(v=>{{"
        "setIsDesktop(v);try{localStorage.setItem('ag_desktop_mode',String(v));"
        "if(window.Android&&typeof window.Android.setDesktopMode==='function')window.Android.setDesktopMode(v)}catch(_){}},[]);"
        f"var [isDesktopModded,setIsDesktopModded]=(0,{r}.useState)(()=>{{"
        "try{if(window.Android&&typeof window.Android.isDesktopLayoutModded==='function')return window.Android.isDesktopLayoutModded();"
        "var s=localStorage.getItem('ag_desktop_layout_modded');return s===null?!0:s==='true'}catch(_){return !0}});"
        f"var onDesktopLayoutToggle=(0,{r}.useCallback)(v=>{{"
        "setIsDesktopModded(v);try{localStorage.setItem('ag_desktop_layout_modded',String(v));"
        "if(window.Android&&typeof window.Android.setDesktopLayoutModded==='function')window.Android.setDesktopLayoutModded(v)}catch(_){}},[]);"
        f"var [isAppLock,setIsAppLock]=(0,{r}.useState)(()=>{{try{{return!!(window.Android&&typeof window.Android.isAppLockEnabled==='function'&&window.Android.isAppLockEnabled())}}catch(_){{return !1}}}});"
        f"var onAppLockToggle=(0,{r}.useCallback)(v=>{{setIsAppLock(v);try{{window.Android&&window.Android.setAppLockEnabled(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [isAutoBkp,setIsAutoBkp]=(0,{r}.useState)(()=>{{try{{return!(window.Android&&typeof window.Android.isAutoBackupBeforeOta==='function')||!!window.Android.isAutoBackupBeforeOta()}}catch(_){{return !0}}}});"
        f"var onAutoBkpToggle=(0,{r}.useCallback)(v=>{{setIsAutoBkp(v);try{{window.Android&&window.Android.setAutoBackupBeforeOta(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [isQuickDot,setIsQuickDot]=(0,{r}.useState)(()=>{{try{{return!!(window.Android&&typeof window.Android.isQuickDotEnabled==='function'&&window.Android.isQuickDotEnabled())}}catch(_){{return !1}}}});"
        f"var onQuickDotToggle=(0,{r}.useCallback)(v=>{{setIsQuickDot(v);try{{window.Android&&window.Android.setQuickDotEnabled(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [isDiffCnt,setIsDiffCnt]=(0,{r}.useState)(()=>{{try{{return!(window.Android&&typeof window.Android.isDiffCounterEnabled==='function')||!!window.Android.isDiffCounterEnabled()}}catch(_){{return !0}}}});"
        f"var onDiffCntToggle=(0,{r}.useCallback)(v=>{{setIsDiffCnt(v);try{{window.Android&&window.Android.setDiffCounterEnabled(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [isNightSh,setIsNightSh]=(0,{r}.useState)(()=>{{try{{return!!(window.Android&&typeof window.Android.isNightShieldEnabled==='function'&&window.Android.isNightShieldEnabled())}}catch(_){{return !1}}}});"
        f"var onNightShToggle=(0,{r}.useCallback)(v=>{{setIsNightSh(v);try{{window.Android&&window.Android.setNightShieldEnabled(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [isBeginner,setIsBeginner]=(0,{r}.useState)(()=>{{try{{return!(window.Android&&typeof window.Android.isModBeginnerMode==='function')||!!window.Android.isModBeginnerMode()}}catch(_){{return !0}}}});"
        f"var onBeginnerToggle=(0,{r}.useCallback)(v=>{{setIsBeginner(v);try{{window.Android&&window.Android.setModBeginnerMode(window.__AG_NATIVE_BRIDGE_TOKEN__||'',v)}}catch(_){{}}}},[]);"
        f"var [q,setQ]=(0,{r}.useState)('');"
        "var qNorm=q.trim().toLowerCase();"
        "var match=(kw,pro)=>qNorm?kw.indexOf(qNorm)!==-1:(!pro||!isBeginner);"
        "var [hasGhSkill,setHasGhSkill]=(0," + r + ".useState)(()=>{try{return!!(window.Android&&typeof window.Android.isGitHubSkillInstalled==='function'&&window.Android.isGitHubSkillInstalled())}catch(_){return !1}});"
        f"(0,{r}.useEffect)(()=>{{var rf=()=>{{try{{if(window.Android&&typeof window.Android.isGitHubSkillInstalled==='function')setHasGhSkill(!!window.Android.isGitHubSkillInstalled())}}catch(_){{}}}};window.addEventListener('focus',rf);var t=setInterval(rf,3000);return()=>{{window.removeEventListener('focus',rf);clearInterval(t)}}}},[]);"
        f"return {r}.createElement({screen_wrap},{{title:\"Mod app\",description:\"Antigravity Mod (com.agy.mod) — Giao di\\u1ec7n th\\u00e2n thi\\u1ec7n cho ng\\u01b0\\u1eddi m\\u1edbi & b\\u1ed9 c\\u00f4ng c\\u1ee5 Vibe Code\"}},"
        f"{r}.createElement(\"div\",{{className:\"space-y-4\"}},"
        + beginner_banner + ","
        + '!qNorm&&' + sec_hdr("1. B\\u1eaft \\u0111\\u1ea7u & Vibe Code") + ","
        + filt_card("agy-mod-git-diff", "Git Diff & AI Code Review", "Xem tr\\u1ef1c quan d\\u00f2ng code th\\u00eam/x\\u00f3a (+ / -), g\\u1eedi AI Review ho\\u1eb7c t\\u1ea1o Commit Message", "Diff \\u203a", "openGitDiffInspector", "git diff review commit code", False) + ","
        + filt_card("agy-mod-starter", "Kh\\u1edfi t\\u1ea1o D\\u1ef1 \\u00e1n Nhanh (1 ch\\u1ea1m)", "T\\u1ea1o khung m\\u1eabu HTML, React+Vite, Express, FastAPI, Telegram Bot trong Documents/", "T\\u1ea1o \\u203a", "openProjectStarter", "project starter template tao du an", False) + ","
        + filt_card("agy-mod-prompt-lib", "Th\\u01b0 vi\\u1ec7n M\\u1eabu L\\u1ec7nh Chuy\\u00ean S\\u00e2u", "8 m\\u1eabu l\\u1ec7nh Debug, Refactor, Unit Test, B\\u1ea3o m\\u1eadt, T\\u1ed1i \\u01b0u UI ch\\u00e8n th\\u1eb3ng v\\u00e0o chat", "M\\u1eabu \\u203a", "openPromptLibrary", "prompt library mau lenh debug refactor", False) + ","
        + filt_card("agy-mod-cloner", "Clone Repo t\\u1eeb GitHub (1 ch\\u1ea1m)", "Clone repo c\\u00f4ng khai ho\\u1eb7c Private c\\u1ee7a b\\u1ea1n th\\u1eb3ng v\\u00e0o Documents/", "Clone \\u203a", "openRepoCloner", "clone repo github git tai ve private", False) + ","
        + filt_card("agy-mod-files", "Qu\\u1ea3n l\\u00fd File & S\\u1eeda Code nhanh", "Duy\\u1ec7t th\\u01b0 m\\u1ee5c d\\u1ef1 \\u00e1n, s\\u1eeda nhanh file & b\\u1ea5m 1 ch\\u1ea1m h\\u1ecfi AI", "Files \\u203a", "openFileExplorer", "file explorer editor code sua file thu muc", False) + ","
        + filt_card("agy-mod-server-hub", "Ch\\u1ea1y Web Server 1 ch\\u1ea1m (Dev Hub)", "T\\u1ef1 nh\\u1eadn di\\u1ec7n HTML/Node/Vite/FastAPI, b\\u1eadt n\\u1ec1n & m\\u1edf xem tr\\u01b0\\u1edbc ngay", "Run \\u203a", "openDevServerHub", "dev server hub start stop run web preview", False) + ","
        + filt_card("agy-mod-scaffolder", "T\\u1ea1o d\\u1ef1 \\u00e1n m\\u1edbi 1 ch\\u1ea1m (Scaffolder)", "T\\u1ea1o s\\u1eb5n khung Web HTML, React, Express, FastAPI — kh\\u00f4ng c\\u1ea7n g\\u00f5 l\\u1ec7nh", "T\\u1ea1o ngay \\u203a", "openProjectScaffolder", "new project tao du an scaffolder html react express fastapi", False) + ","
        + filt_card("agy-mod-web-preview", "Xem th\\u1eed Web & B\\u1eaft l\\u1ed7i Console", "M\\u1edf xem web localhost ngay trong app — c\\u00f3 l\\u1ed7i JS b\\u1ea5m 1 ch\\u1ea1m g\\u1eedi AI s\\u1eeda", "Xem th\\u1eed \\u203a", "openWebPreview", "web preview localhost xem thu console error js", False) + ","
        + filt_card("agy-mod-git-checkpoint", "L\\u01b0u m\\u1ed1c & Quay l\\u1ea1i (Git Checkpoint)", "L\\u01b0u b\\u1ea3n code \\u0111ang ch\\u1ea1y t\\u1ed1t; AI l\\u1ee1 s\\u1eeda h\\u1ecfng b\\u1ea5m Rollback 1 ch\\u1ea1m", "Git \\u203a", "openGitCheckpoint", "git checkpoint rollback undo push commit", False) + ","
        + quick_skills_card + ","
        + filt_card("agy-mod-pkg", "Kho c\\u00f4ng c\\u1ee5 l\\u1eadp tr\\u00ecnh (pkg Store)", "C\\u00e0i 1 ch\\u1ea1m Node.js, Python, Git, Go, Rust, PHP kh\\u00f4ng c\\u1ea7n g\\u00f5 l\\u1ec7nh", "C\\u00e0i pkg \\u203a", "openPkgStore", "pkg store install node python git go rust php", False) + ","
        + filt_card("agy-mod-ctx", "Qu\\u00e9t ng\\u1eef c\\u1ea3nh d\\u1ef1 \\u00e1n (Ti\\u1ebft ki\\u1ec7m Quota)", "Gom c\\u00e2y th\\u01b0 m\\u1ee5c & c\\u1ea5u h\\u00ecnh v\\u00e0o 1 prompt g\\u1ecdn gi\\u00fap AI hi\\u1ec3u ngay", "Quota \\u203a", "openProjectContext", "context quota tiet kiem tom tat du an tree", False) + ","
        + filt_card("agy-mod-scratchpad", "S\\u1ed5 nh\\u00e1p nhanh (Scratchpad)", "Ghi nhanh \\u00fd t\\u01b0\\u1edfng, l\\u1ed7i c\\u1ea7n s\\u1eeda & \\u0111\\u1ea9y th\\u1eb3ng v\\u00e0o \\u00f4 chat", "Note \\u203a", "openScratchpad", "scratchpad note so nhap ghi chu", False) + ","
        + filt_card("agy-mod-zip-share", "N\\u00e9n & Chia s\\u1ebb D\\u1ef1 \\u00e1n (.zip s\\u1ea1ch)", "N\\u00e9n d\\u1ef1 \\u00e1n (t\\u1ef1 b\\u1ecf .git, node_modules, .env) & chia s\\u1ebb qua Telegram/Drive", "Share \\u203a", "openProjectZipShare", "zip share chia se nen du an export", False) + ","
        + filt_card("agy-mod-snippets", "M\\u1eabu l\\u1ec7nh nhanh (Prompt Snippets)", "L\\u01b0u c\\u00e1c c\\u00e2u l\\u1ec7nh hay h\\u1ecfi AI \\u0111\\u1ec3 ch\\u00e8n v\\u00e0o \\u00f4 chat trong 1 ch\\u1ea1m", "M\\u1eabu \\u203a", "openPromptSnippets", "prompt snippets mau lenh nhanh chat", False) + ","
        + filt_card("agy-mod-clipboard", "L\\u1ecbch s\\u1eed Clipboard (12 m\\u1ee5c)", "Ch\\u1ea1m \\u0111\\u1ec3 d\\u00e1n nhanh \\u0111o\\u1ea1n code ho\\u1eb7c l\\u1ed7i v\\u1eeba copy th\\u1eb3ng v\\u00e0o \\u00f4 chat", "D\\u00e1n \\u203a", "openClipboardHistory", "clipboard copy paste dan nhanh lich su", False) + ","
        + gh_token_card + ","
        + '!qNorm&&' + sec_hdr("2. Giao di\\u1ec7n & Ti\\u1ec7n \\u00edch") + ","
        + filt_card("agy-mod-ui-studio", "T\\u00f9y bi\\u1ebfn Giao di\\u1ec7n (UI Studio)", "Ch\\u1ecdn g\\u00f3i giao di\\u1ec7n s\\u1eb5n, \\u0111\\u1ed5i h\\u00ecnh n\\u1ec1n, c\\u1ee1 ch\\u1eef, k\\u00ednh m\\u1edd & nh\\u1eadp theme .zip", "Studio \\u203a", "openUiStudio", "ui studio giao dien theme wallpaper hinh nen font", False) + ","
        + f'match("desktop mode giao dien may tinh",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"Ch\\u1ebf \\u0111\\u1ed9 M\\u00e1y t\\u00ednh (Desktop Mode)",'
        + 'description:"Hi\\u1ec3n th\\u1ecb b\\u1ed1 c\\u1ee5c gi\\u1ed1ng b\\u1ea3n PC (khuy\\u00ean d\\u00f9ng k\\u00e8m Desktop Layout Modded)",'
        + 'checked:isDesktop,onCheckedChange:onDesktopToggle}))),'
        + f'match("desktop layout modded classic",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"B\\u1ed1 c\\u1ee5c Desktop T\\u1ed1i \\u01b0u (Modded)",'
        + 'description:"B\\u1eacT = G\\u1ecdn d\\u1ec5 nh\\u00ecn (860px); T\\u1eaeT = B\\u1ed1 c\\u1ee5c g\\u1ed1c tr\\u01b0\\u1edbc khi mod",'
        + 'checked:isDesktopModded,onCheckedChange:onDesktopLayoutToggle}))),'
        + f'match("quick dot nut bong noi",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"N\\u00fat b\\u00f3ng n\\u1ed5i m\\u1edf nhanh (Quick Dot)",'
        + 'description:"Hi\\u1ec7n n\\u00fat tr\\u00f2n nh\\u1ecf m\\u00e9p ph\\u1ea3i m\\u1edf nhanh Web Preview, Clipboard, Git & Snippets",'
        + 'checked:isQuickDot,onCheckedChange:onQuickDotToggle}))),'
        + f'match("diff counter code cong tru bong noi",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"Hi\\u1ec7n B\\u1ed9 \\u0111\\u1ebfm d\\u00f2ng code (+ / -) n\\u1ed5i",'
        + 'description:"T\\u1ef1 \\u0111\\u1ed9ng hi\\u1ec3n th\\u1ecb tr\\u1ef1c ti\\u1ebfp t\\u1ed5ng s\\u1ed1 d\\u00f2ng code th\\u00eam/x\\u00f3a (+ / -) tr\\u00ean m\\u00e0n h\\u00ecnh (ch\\u1ea1m \\u0111\\u1ec3 xem Git Diff)",'
        + 'checked:isDiffCnt,onCheckedChange:onDiffCntToggle}))),'
        + f'match("night shield loc anh sang xanh bao ve mat",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"B\\u1ea3o v\\u1ec7 M\\u1eaft (L\\u1ecdc \\u00e1nh s\\u00e1ng xanh)",'
        + 'description:"Ph\\u1ee7 l\\u1edbp \\u00e1nh s\\u00e1ng \\u1ea5m d\\u1ecbu m\\u1eaft khi code ban \\u0111\\u00eam (ch\\u1ec9nh m\\u1ee9c \\u0111\\u1ed9 & kh\\u00f3a xoay trong T\\u00f9y ch\\u1ec9nh M\\u00e0n h\\u00ecnh)",'
        + 'checked:isNightSh,onCheckedChange:onNightShToggle}))),'
        + filt_card("agy-mod-screen-tweaks", "\\u0110i\\u1ec1u khi\\u1ec3n M\\u00e0n h\\u00ecnh & Kh\\u00f3a Xoay", "Ch\\u1ec9nh \\u0111\\u1ed9 \\u1ea5m Night Shield, kh\\u00f3a xoay D\\u1ecdc/Ngang & gi\\u1eef s\\u00e1ng m\\u00e0n h\\u00ecnh", "M\\u00e0n h\\u00ecnh \\u203a", "openScreenTweaks", "screen rotation khoa xoay night shield", False) + ","
        + filt_card("agy-mod-cfg-bkp", "Sao l\\u01b0u & Kh\\u00f4i ph\\u1ee5c C\\u1ea5u h\\u00ecnh Mod", "Xu\\u1ea5t/nh\\u1eadp to\\u00e0n b\\u1ed9 c\\u00e0i \\u0111\\u1eb7t Mod sang 1 file .json trong Download/", "JSON \\u203a", "openConfigBackupRestore", "backup restore config json cai dat", False) + ","
        + filt_card("agy-mod-lang", "Ng\\u00f4n ng\\u1eef b\\u1ea3ng Mod (VI / EN)", "Chuy\\u1ec3n \\u0111\\u1ed5i T\\u1ef1 \\u0111\\u1ed9ng / Ti\\u1ebfng Vi\\u1ec7t / English cho c\\u00e1c b\\u1ea3ng c\\u00f4ng c\\u1ee5", "Ng\\u00f4n ng\\u1eef \\u203a", "openModLang", "language ngon ngu vietnamese english", False) + ","
        + '!qNorm&&' + sec_hdr("3. Sao l\\u01b0u, B\\u1ea3o m\\u1eadt & C\\u1eadp nh\\u1eadt") + ","
        + filt_card("agy-mod-tools", "M\\u1edf B\\u1ea3ng C\\u00f4ng c\\u1ee5 Mod (T\\u00ecm ki\\u1ebfm & L\\u1ecdc)", "Sao l\\u01b0u/Kh\\u00f4i ph\\u1ee5c .tar.gz, kh\\u1edfi \\u0111\\u1ed9ng l\\u1ea1i Core & t\\u1ea5t c\\u1ea3 t\\u00ednh n\\u0103ng trong 1 b\\u1ea3ng", "M\\u1edf b\\u1ea3ng \\u203a", "openModTools", "mod tools backup restore sao luu khoi phuc core", False) + ","
        + f'match("app lock khoa van tay pin",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"Kh\\u00f3a \\u1ee9ng d\\u1ee5ng (V\\u00e2n tay / PIN)",'
        + 'description:"Y\\u00eau c\\u1ea7u v\\u00e2n tay ho\\u1eb7c m\\u00e3 PIN m\\u1ed7i khi m\\u1edf app",'
        + 'checked:isAppLock,onCheckedChange:onAppLockToggle}))),'
        + f'match("auto backup ota sao luu",!1)&&{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,'
        + f'{r}.createElement({toggle_row},{{label:"T\\u1ef1 sao l\\u01b0u tr\\u01b0\\u1edbc khi c\\u1eadp nh\\u1eadt OTA",'
        + 'description:"T\\u1ea1o b\\u1ea3n sao l\\u01b0u .tar.gz an to\\u00e0n tr\\u01b0\\u1edbc khi t\\u1ea3i b\\u1ea3n m\\u1edbi",'
        + 'checked:isAutoBkp,onCheckedChange:onAutoBkpToggle}))),'
        + filt_card("agy-mod-shizuku", "K\\u1ebft n\\u1ed1i Shizuku (Quy\\u1ec1n ADB)", "T\\u00f9y ch\\u1ecdn: ch\\u1ec9 c\\u1ea7n n\\u1ebfu b\\u1ea1n mu\\u1ed1n c\\u00e0i APK ho\\u1eb7c b\\u1eaft l\\u1ed7i Android Logcat", "K\\u1ebft n\\u1ed1i \\u203a", "connectShizuku", "shizuku adb rish quyen", False) + ","
        + filt_card("agy-mod-optimizer", "Qu\\u00e9t & T\\u1ed1i \\u01b0u h\\u00f3a Thi\\u1ebft b\\u1ecb (3 c\\u1ea5p \\u0111\\u1ed9)", "Qu\\u00e9t RAM/r\\u00e1c & t\\u1ed1i \\u01b0u to\\u00e0n thi\\u1ebft b\\u1ecb (B\\u1eaft bu\\u1ed9c Shizuku cho Trung b\\u00ecnh & Chuy\\u00ean s\\u00e2u)", "Boost \\u203a", "openDeviceOptimizer", "optimize boost toi uu quet rac ram cache shizuku", False) + ","
        + filt_card("agy-mod-app-mgr", "Qu\\u1ea3n l\\u00fd \\u1ee8ng d\\u1ee5ng & Tr\\u00edch xu\\u1ea5t APK", "T\\u00ecm app, tr\\u00edch .apk ra Download/ & Force Stop/\\u0110\\u00f3ng b\\u0103ng qua Shizuku", "Apps \\u203a", "openAppManager", "app manager apk extractor dong bang freeze", False) + ","
        + filt_card("agy-mod-wifi-share", "Chia s\\u1ebb File qua Wi-Fi (+ M\\u00e3 QR)", "B\\u1eadt server chia s\\u1ebb th\\u01b0 m\\u1ee5c c\\u1ee5c b\\u1ed9 k\\u00e8m m\\u00e3 QR cho PC/\\u0111i\\u1ec7n tho\\u1ea1i c\\u00f9ng Wi-Fi", "Wi-Fi \\u203a", "openWifiFileShare", "wifi file share qr truyen file lan", False) + ","
        + filt_card("agy-mod-storage-ana", "Ph\\u00e2n t\\u00edch B\\u1ed9 nh\\u1edb Chi ti\\u1ebft", "X\\u1ebfp h\\u1ea1ng Top th\\u01b0 m\\u1ee5c chi\\u1ebfm dung l\\u01b0\\u1ee3ng cao nh\\u1ea5t trong app & Documents/", "Disk \\u203a", "openStorageAnalyzer", "storage analyzer phan tich bo nho dung luong", False) + ","
        + filt_card("agy-mod-toolchain", "Qu\\u1ea3n l\\u00fd Toolchain & G\\u00f3i (pkg)", "Ki\\u1ec3m tra python/node/git/ffmpeg, ch\\u1ea1y pkg update & agy-fix-paths 1 ch\\u1ea1m", "pkg \\u203a", "openToolchainManager", "toolchain pkg python node npm git ffmpeg", True) + ","
        + filt_card("agy-mod-daemon-pre", "T\\u1ef1 \\u0111\\u1ed9ng h\\u00f3a n\\u1ec1n (agy-daemon)", "T\\u1ea1o nhanh l\\u1ecbch d\\u1ecdn r\\u00e1c 6h, c\\u1ea3nh b\\u00e1o pin y\\u1ebfu & qu\\u1ea3n l\\u00fd t\\u00e1c v\\u1ee5 n\\u1ec1n", "Auto \\u203a", "openDaemonPresets", "daemon background automation tac vu nen", True) + ","
        + filt_card("agy-mod-net-diag", "Ch\\u1ea9n \\u0111o\\u00e1n M\\u1ea1ng & LAN", "Xem IP Wi-Fi, \\u0111o ping GitHub/Gemini/Cloudflare & l\\u1ec7nh k\\u1ebft n\\u1ed1i PC", "Net \\u203a", "openNetworkDiagnostics", "network lan ping latency dns ip", True) + ","
        + filt_card("agy-mod-logcat-v2", "Live Logcat & Ph\\u00e2n t\\u00edch Crash", "L\\u1ecdc log Error/Warn (Shizuku/App) & g\\u1eedi 1 ch\\u1ea1m cho AI ph\\u00e2n t\\u00edch l\\u1ed7i", "Logcat \\u203a", "openLogcatViewer", "logcat crash analyzer bug log shizuku", True) + ","
        + filt_card("agy-mod-monitor", "Gi\\u00e1m s\\u00e1t T\\u00e0i nguy\\u00ean (Live Monitor)", "Theo d\\u00f5i RAM, b\\u1ed9 nh\\u1edb, Core RSS th\\u1eddi gian th\\u1ef1c & d\\u1ecdn cache 1 ch\\u1ea1m", "Live \\u203a", "openLiveMonitor", "monitor ram cpu storage live don rac cache", False) + ","
        + filt_card("agy-mod-device-info", "Th\\u00f4ng tin thi\\u1ebft b\\u1ecb & S\\u1ee9c kh\\u1ecfe m\\u00e1y", "Xem CPU, RAM, b\\u1ed9 nh\\u1edb tr\\u1ed1ng, c\\u1ed5ng Core & d\\u1ecdn file t\\u1ea1m", "Xem \\u203a", "openDeviceInfo", "device info thong tin may ram cpu storage", False) + ","
        + filt_card("agy-mod-safe-mode", "Ch\\u1ebf \\u0111\\u1ed9 An to\\u00e0n (Safe Mode / Auto-Heal)", "Ph\\u1ee5c h\\u1ed3i khi l\\u1ed7i giao di\\u1ec7n ho\\u1eb7c Core b\\u1ecb treo (kh\\u00f4ng m\\u1ea5t d\\u1eef li\\u1ec7u)", "Heal \\u203a", "openSafeMode", "safe mode auto heal phuc hoi sua loi treo", False) + ","
        + '(!isBeginner&&!qNorm)&&' + sec_hdr("4. C\\u00f4ng c\\u1ee5 N\\u00e2ng cao (Ch\\u1ebf \\u0111\\u1ed9 Pro)") + ","
        + filt_card("agy-mod-sqlite", "Tr\\u00ecnh xem SQLite (.db / .sqlite)", "Xem b\\u1ea3ng d\\u1eef li\\u1ec7u, ch\\u1ea1y SELECT & g\\u1eedi Schema cho AI 1 ch\\u1ea1m", "SQL \\u203a", "openSqliteViewer", "sqlite db database sql schema table", True) + ","
        + filt_card("agy-mod-env-vault", "Kho kh\\u00f3a API (.env Vault)", "C\\u1ea5t gi\\u1eef c\\u00e1c m\\u00e3 API (chmod 600) & b\\u01a1m 1 ch\\u1ea1m v\\u00e0o .env d\\u1ef1 \\u00e1n", ".env \\u203a", "openEnvVault", "env vault api key secret gemini openai", True) + ","
        + filt_card("agy-mod-api-tester", "Mini API Tester (Postman thu g\\u1ecdn)", "G\\u1eedi GET/POST/PUT/DELETE, xem JSON & g\\u1eedi cho AI debug", "API \\u203a", "openApiTester", "api tester postman get post json http", True) + ","
        + filt_card("agy-mod-shell", "Quick Shell (Mini Terminal)", "Ch\\u1ea1y nhanh l\\u1ec7nh bash / git / pkg / rish ngay trong app", "Shell \\u203a", "openQuickShell", "shell terminal bash lenh cmd", True) + ","
        + filt_card("agy-mod-ports", "Port Radar & Xem tr\\u01b0\\u1edbc LAN", "Qu\\u00e9t c\\u1ed5ng localhost, copy link LAN m\\u1edf tr\\u00ean PC ho\\u1eb7c t\\u1eaft c\\u1ed5ng k\\u1eb9t", "Ports \\u203a", "openPortRadar", "port radar lan localhost kill server", True) + ","
        + filt_card("agy-mod-logcat", "B\\u1eaft l\\u1ed7i Android Crash / Logcat", "L\\u1ecdc FATAL EXCEPTION qua Shizuku (rish) & g\\u1eedi Crash cho AI", "Logcat \\u203a", "openLogcatCatcher", "logcat crash android bug shizuku", True) + ","
        + filt_card("agy-mod-rules", "Lu\\u1eadt AI (AGENTS.md) & Xu\\u1ea5t chat .md", "S\\u1eeda lu\\u1eadt to\\u00e0n c\\u1ee5c cho AI ho\\u1eb7c xu\\u1ea5t h\\u1ed9i tho\\u1ea1i ra Markdown", "Rules \\u203a", "openGlobalRules", "rules agents markdown export luat ai", True) + ","
        + filt_card("agy-mod-ssh", "SSH Key Manager (ed25519)", "T\\u1ea1o & Copy kh\\u00f3a SSH d\\u00e1n th\\u1eb3ng l\\u00ean GitHub / GitLab", "SSH \\u203a", "openSshKeys", "ssh key ed25519 github gitlab", True) + ","
        + filt_card("agy-mod-mcp", "MCP Server Quick Manager", "B\\u1eadt/t\\u1eaft nhanh Filesystem, GitHub, Context7, Memory, Fetch, SQLite MCP", "MCP \\u203a", "openMcpManager", "mcp server plugin github sqlite", True) + ","
        + filt_card("agy-mod-daemon", "T\\u00e1c v\\u1ee5 n\\u1ec1n (agy-daemon)", "Qu\\u1ea3n l\\u00fd l\\u1ecbch ch\\u1ea1y t\\u1ef1 \\u0111\\u1ed9ng, ch\\u1ea1y ngay, t\\u1ea1m d\\u1eebng & xem log", "Tasks \\u203a", "openDaemonManager", "daemon background task tac vu nen", True) + ","
        + filt_card("agy-mod-apk-install", "C\\u00e0i nhanh APK (Shizuku pm install)", "Qu\\u00e9t file .apk trong Download/Documents & c\\u00e0i 1 ch\\u1ea1m qua Shizuku", "APK \\u203a", "openApkInstaller", "apk install cai dat shizuku pm", True) + ","
        + filt_card("agy-mod-diag", "Xu\\u1ea5t g\\u00f3i ch\\u1ea9n \\u0111o\\u00e1n (.zip)", "G\\u1ed9p core.log (\\u0111\\u00e3 \\u1ea9n m\\u00e3 b\\u00ed m\\u1eadt) & th\\u00f4ng s\\u1ed1 m\\u00e1y ra file .zip", ".zip \\u203a", "exportDiagnostics", "diagnostics chan doan zip bug report", True)
        + "))};"
    )

    # Re-locate Appearance component after earlier replacements
    app_m2 = app_pat.search(content)
    if not app_m2:
        return content, False, "v243_appearance_relocate_failed"
    content = content[:app_m2.start()] + mod_screen_def + content[app_m2.start():]

    # Wire case "Mod app" into the standalone Settings screen switch
    switch_needle = f'case "Appearance":return {r}.createElement({app_comp},null);'
    if switch_needle not in content:
        return content, False, "screen_switch_not_found"
    content = content.replace(
        switch_needle,
        switch_needle + f'case "Mod app":return {r}.createElement(AgyModAppScreen,null);',
        1,
    )

    # Wire Mod app into the Settings Modal screen renderer (display: d==="Appearance"?"block":"none")
    modal_pat = re.compile(
        r'(' + re.escape(r) + r'\.createElement\("div",\{style:\{display:([A-Za-z0-9_$]+)==="Appearance"\?"block":"none"\}\},'
        + re.escape(r) + r'\.createElement\(' + re.escape(app_comp) + r',null\)\))'
    )
    content, modal_n = modal_pat.subn(
        r'\1,' + r + r'.createElement("div",{style:{display:\2==="Mod app"?"block":"none"}},'
        + r + r'.createElement(AgyModAppScreen,null))',
        content,
        count=1,
    )
    if modal_n == 0:
        return content, False, "settings_modal_renderer_not_found"

    return content, True, "patched_mod_app_tab_v243"


def enable_mobile_new_conversation(content):
    """Enable native '+ New Conversation' button at top of Mobile sidebar AND
    open the full Desktop-style Home screen (wallpaper + greeting + composer)
    when tapped on Mobile, with a clean '←' back button to return to the list."""
    changed = 0

    # 1. Enable showNewConversation:!0 on mobile-home-concierge
    pat1 = re.compile(
        r'(showNewConversation:)!1(,compact:!0,className:"px-2",conciergeTestId:"mobile-home-concierge")'
    )
    content, n1 = pat1.subn(r'\1!0\2', content, count=1)
    changed += n1

    # 2. Set window.__AG_MOBILE_FULL_HOME__ = true when new-conversation-button is activated
    pat2 = re.compile(
        r'("data-testid":"new-conversation-button",onActivate:\(\)=>\{)([^\}]+)(\})'
    )
    if "__AG_MOBILE_FULL_HOME__" not in content:
        content, n2 = pat2.subn(
            r'\1try{window.__AG_MOBILE_FULL_HOME__=!0;window.dispatchEvent(new Event("agy:mobile-home-mode"))}catch(_){}\2\3',
            content,
            count=1,
        )
        changed += n2

        # 3. Patch qBe (Mobile vs Desktop Home switcher) so Mobile renders Xwe (full Home) when triggered
        pat3 = re.compile(
            r'var\s+([A-Za-z0-9_$]+)=\(\)=>\{var\s+([A-Za-z0-9_$]+)=([A-Za-z0-9_$]+\(\)),([A-Za-z0-9_$]+)=([A-Za-z0-9_$]+\(\));return\s+\2\?\4\?([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),null\):\6\.createElement\(([A-Za-z0-9_$]+),null\):null\};'
        )
        m3 = pat3.search(content)
        if m3:
            fn_name, v_home, call_home, v_mob, call_mob, react_id, mob_comp, desk_comp = m3.groups()
            repl = (
                f'var {fn_name}=()=>{{var {v_home}={call_home},{v_mob}={call_mob},'
                f'[_fh,_setFh]=(0,{react_id}.useState)(()=>!!window.__AG_MOBILE_FULL_HOME__);'
                f'(0,{react_id}.useEffect)(()=>{{var h=()=>_setFh(!!window.__AG_MOBILE_FULL_HOME__);'
                'window.addEventListener("agy:mobile-home-mode",h);'
                'return()=>window.removeEventListener("agy:mobile-home-mode",h)},[]);'
                f'(0,{react_id}.useEffect)(()=>{{if(!{v_home}&&_fh){{window.__AG_MOBILE_FULL_HOME__=!1;_setFh(!1)}}}},[{v_home},_fh]);'
                f'return {v_home}?{v_mob}?_fh?'
                f'{react_id}.createElement("div",{{className:"relative w-full h-full"}},'
                f'{react_id}.createElement({desk_comp},null),'
                f'{react_id}.createElement("button",{{type:"button","aria-label":"Back to conversations",'
                'onClick:()=>{window.__AG_MOBILE_FULL_HOME__=!1;window.dispatchEvent(new Event("agy:mobile-home-mode"))},'
                'style:{position:"fixed",top:"12px",left:"12px",zIndex:50,padding:"6px 12px",borderRadius:"999px",'
                'background:"rgba(15,23,42,0.72)",color:"#f8fafc",border:"1px solid rgba(148,163,184,0.35)",'
                'fontSize:"13px",fontWeight:600,backdropFilter:"blur(8px)",cursor:"pointer"}},"\\u2190"))'
                f':{react_id}.createElement({mob_comp},null)'
                f':{react_id}.createElement({desk_comp},null):null}};'
            )
            content = content[:m3.start()] + repl + content[m3.end():]
            changed += 1

    return content, changed


def patch_copyright_tab(content):
    """Add Mod Author Feedback, GitHub Update (OTA), and Copyright directly under
    Provide Feedback in both Mobile and Desktop Settings sidebars."""
    if 'openModFeedback(' in content and 'openCopyright(' in content:
        return content, 0
    changed = 0

    fb_label = "G\\u1eedi \\u00dd Ki\\u1ebfn Ph\\u1ea3n H\\u1ed3i Cho Mod Author"
    ota_label = "GitHub Update (OTA)"

    # 1. Mobile Settings sidebar (kYc) - anchor on literal key:"Provide Feedback"
    mob_anchor = '{key:"Provide Feedback",text:"Provide Feedback"'
    idx = content.find(mob_anchor)
    if idx != -1:
        win = content[max(0, idx - 60):idx + 220]
        m = re.search(
            r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{key:"Provide Feedback",text:"Provide Feedback",label:[A-Za-z0-9_$]+\("Provide Feedback"\),onClick:\(\)=>\{[^\}]+\}\}\)',
            win,
        )
        if m:
            r_id, item_comp = m.group(1), m.group(2)
            ins_pos = max(0, idx - 60) + m.end()
            inject = (
                f',{r_id}.createElement({item_comp},{{key:"ModFeedback",text:"ModFeedback",label:"{fb_label}",'
                'onClick:()=>{try{window.Android&&window.Android.openModFeedback(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}}})'
                f',{r_id}.createElement({item_comp},{{key:"GitHubOTA",text:"GitHubOTA",label:"{ota_label}",'
                'onClick:()=>{try{window.Android&&window.Android.checkUpdates(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}}})'
                f',{r_id}.createElement({item_comp},{{key:"Copyright",text:"Copyright",label:"Copyright",'
                'onClick:()=>{try{window.Android&&window.Android.openCopyright(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}}})'
            )
            content = content[:ins_pos] + inject + content[ins_pos:]
            changed += 1

    # 2. Desktop Settings modal sidebar (a1c) - anchor on literal {text:"Provide Feedback",label:
    desk_anchor = '{text:"Provide Feedback",label:'
    idx2 = content.find(desk_anchor)
    if idx2 != -1:
        win2 = content[max(0, idx2 - 60):idx2 + 900]
        m_head = re.search(r'([A-Za-z0-9_$]+)\.createElement\(([A-Za-z0-9_$]+),\{text:"Provide Feedback",label:', win2)
        m_tail = re.search(r'void 0\}\)(?=,[A-Za-z0-9_$]+&&[A-Za-z0-9_$]+\.createElement\([A-Za-z0-9_$]+,\{versionInfo:)', win2)
        if m_head and m_tail:
            r_id, item_comp = m_head.group(1), m_head.group(2)
            ins_pos = max(0, idx2 - 60) + m_tail.end()
            inject = (
                f',{r_id}.createElement({item_comp},{{text:"ModFeedback",label:"{fb_label}",icon:"feedback",'
                'onClick:()=>{try{window.Android&&window.Android.openModFeedback(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},isActive:!1})'
                f',{r_id}.createElement({item_comp},{{text:"GitHubOTA",label:"{ota_label}",icon:"download",'
                'onClick:()=>{try{window.Android&&window.Android.checkUpdates(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},isActive:!1})'
                f',{r_id}.createElement({item_comp},{{text:"Copyright",label:"Copyright",icon:"info",'
                'onClick:()=>{try{window.Android&&window.Android.openCopyright(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}catch(_){}},isActive:!1})'
            )
            content = content[:ins_pos] + inject + content[ins_pos:]
            changed += 1

    return content, changed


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

    # Patch 1b: Enable native '+ New Conversation' button in Mobile sidebar
    content, mobile_nc = enable_mobile_new_conversation(content)
    if mobile_nc > 0:
        results["mobile_new_chat"] = "enabled"
        changed = True
    else:
        results["mobile_new_chat"] = "already_ok"

    # Patch 2: Dedicated Settings -> System -> Mod app tab (all modded controls)
    content, mod_ok, mod_status = patch_mod_app_tab_v243(content)
    results["mod_app_tab"] = mod_status
    if mod_ok:
        changed = True
    elif mod_status != "already_present":
        print(f"[web-patch] ERROR: mod_app_tab patch failed ({mod_status})", file=sys.stderr)
        return False

    # Patch 3: Copyright item below Provide Feedback in Settings sidebars
    content, cp_n = patch_copyright_tab(content)
    if cp_n > 0:
        results["copyright_tab"] = f"added({cp_n})"
        changed = True
    else:
        results["copyright_tab"] = "already_ok"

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
