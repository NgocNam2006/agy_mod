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

    quick_skills_card = (
        f'{r}.createElement({card_outer},{{id:"agy-mod-quick-skills"}},'
        f'{r}.createElement({card_inner},null,'
        f'{r}.createElement("div",{{style:{{display:"flex",flexWrap:"wrap",alignItems:"center",'
        'justifyContent:"space-between",gap:"12px",width:"100%",padding:"12px 16px"}},'
        f'{r}.createElement("div",{{style:{{minWidth:0,flex:"1 1 200px"}}}},'
        f'{r}.createElement("div",{{style:{{fontSize:"14px",fontWeight:600}}}},"Quick Skills (C\\u00e0i Skill nhanh)"),'
        f'{r}.createElement("div",{{style:{{fontSize:"12px",opacity:0.74,marginTop:"2px"}}}},'
        '"C\\u00e0i l\\u1ebb/theo nh\\u00f3m (Node, Python, PHP, SQL, Firebase, Rust, Java, GitHub, Gemini) ho\\u1eb7c t\\u1eeb URL")),'
        f'{r}.createElement("div",{{style:{{display:"flex",alignItems:"center",gap:"8px",flexShrink:0}}}},'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openQuickSkills(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 12px",borderRadius:"8px",fontSize:"12px",fontWeight:600,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"Install"),'
        f'{r}.createElement("button",{{type:"button",onClick:()=>{{try{{window.Android&&window.Android.openJunkCleaner(window.__AG_NATIVE_BRIDGE_TOKEN__||"")}}catch(_){{}}}},'
        'style:{padding:"6px 10px",borderRadius:"8px",fontSize:"12px",opacity:0.85,cursor:"pointer",'
        'border:"1px solid currentColor",background:"transparent"}},"D\\u1ecdn skill r\\u00e1c")))))'
    )

    gh_token_card = (
        'hasGhSkill&&'
        + action_card(
            "agy-mod-gh-token",
            "GitHub Access Token",
            "L\\u01b0u $GITHUB_TOKEN cho c\\u00e1c d\\u1ef1 \\u00e1n & skill GitHub (ch\\u1ec9 hi\\u1ec7n khi \\u0111\\u00e3 c\\u00e0i skill GitHub)",
            "Token \\u203a",
            "openGitHubToken",
        )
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
        "var [hasGhSkill,setHasGhSkill]=(0," + r + ".useState)(()=>{try{return!!(window.Android&&typeof window.Android.isGitHubSkillInstalled==='function'&&window.Android.isGitHubSkillInstalled())}catch(_){return !1}});"
        f"(0,{r}.useEffect)(()=>{{var rf=()=>{{try{{if(window.Android&&typeof window.Android.isGitHubSkillInstalled==='function')setHasGhSkill(!!window.Android.isGitHubSkillInstalled())}}catch(_){{}}}};window.addEventListener('focus',rf);var t=setInterval(rf,3000);return()=>{{window.removeEventListener('focus',rf);clearInterval(t)}}}},[]);"
        f"return {r}.createElement({screen_wrap},{{title:\"Mod app\",description:\"Antigravity Mod (com.agy.mod) — C\\u00f4ng c\\u1ee5, giao di\\u1ec7n, Quick Skills, Shizuku & OTA\"}},"
        f"{r}.createElement(\"div\",{{className:\"space-y-4\"}},"
        f"{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,"
        f"{r}.createElement({toggle_row},{{label:\"Desktop Mode\","
        "description:\"Use desktop viewport and user agent for the workspace\","
        "checked:isDesktop,onCheckedChange:onDesktopToggle}))),"
        f"{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,"
        f"{r}.createElement({toggle_row},{{label:\"Desktop Layout (Modded)\","
        "description:\"ON = Optimized 860px layout; OFF = Original classic layout\","
        "checked:isDesktopModded,onCheckedChange:onDesktopLayoutToggle}))),"
        + action_card("agy-mod-ui-studio", "UI Studio (T\\u00f9y bi\\u1ebfn Giao di\\u1ec7n)", "Presets, Desktop Width, Sidebar, Wallpaper/Theme .zip, Eco Mode & Full-Screen", "Studio \\u203a", "openUiStudio") + ","
        + action_card("agy-mod-web-preview", "Live Web Preview & Console Catcher", "Xem tr\\u01b0\\u1edbc localhost trong app, t\\u1ef1 b\\u1eaft l\\u1ed7i JS Console & g\\u1eedi cho AI 1 ch\\u1ea1m", "Preview \\u203a", "openWebPreview") + ","
        + action_card("agy-mod-git-checkpoint", "Git Checkpoint & 1-Tap Rollback", "Xem status/diff, l\\u01b0u checkpoint, quay lui an to\\u00e0n (reset --hard) & Push", "Git \\u203a", "openGitCheckpoint") + ","
        + action_card("agy-mod-scaffolder", "1-Tap Project Scaffolder", "Kh\\u1edfi t\\u1ea1o nhanh HTML/Tailwind, React+Vite, Express API, FastAPI + git init", "New \\u203a", "openProjectScaffolder") + ","
        + action_card("agy-mod-env-vault", ".env & API Keys Vault", "L\\u01b0u kh\\u00f3a b\\u1ea3o m\\u1eadt (chmod 600) & b\\u01a1m 1 ch\\u1ea1m v\\u00e0o .env + .gitignore d\\u1ef1 \\u00e1n", ".env \\u203a", "openEnvVault") + ","
        + action_card("agy-mod-api-tester", "Mini API Tester (Postman thu g\\u1ecdn)", "G\\u1eedi GET/POST/PUT/DELETE, xem JSON & g\\u1eedi th\\u1eb3ng cho AI debug", "API \\u203a", "openApiTester") + ","
        + action_card("agy-mod-logcat", "Android Crash / Logcat Catcher", "L\\u1ecdc FATAL EXCEPTION / Error qua Shizuku (rish) & g\\u1eedi Crash cho AI", "Logcat \\u203a", "openLogcatCatcher") + ","
        + action_card("agy-mod-clipboard", "Clipboard History (12 m\\u1ee5c g\\u1ea7n nh\\u1ea5t)", "Ch\\u1ea1m \\u0111\\u1ec3 ch\\u00e8n nhanh \\u0111o\\u1ea1n code ho\\u1eb7c l\\u1ed7i v\\u1eeba copy th\\u1eb3ng v\\u00e0o \\u00f4 chat", "Clip \\u203a", "openClipboardHistory") + ","
        + action_card("agy-mod-shell", "Quick Shell (Mini Terminal)", "Ch\\u1ea1y nhanh l\\u1ec7nh bash / git / pkg / rish ngay trong app", "Shell \\u203a", "openQuickShell") + ","
        + action_card("agy-mod-ports", "Port Radar & LAN Preview", "Qu\\u00e9t c\\u1ed5ng localhost, copy link LAN xem tr\\u00ean PC ho\\u1eb7c kill c\\u1ed5ng k\\u1eb9t", "Ports \\u203a", "openPortRadar") + ","
        + action_card("agy-mod-pkg", "Dev Package Store (pkg)", "C\\u00e0i 1 ch\\u1ea1m Node, Python, Git, Go, Rust, PHP, Clang, OpenSSH, gh...", "pkg \\u203a", "openPkgStore") + ","
        + action_card("agy-mod-snippets", "Prompt Snippets (M\\u1eabu l\\u1ec7nh nhanh)", "Ch\\u00e8n nhanh c\\u00e1c c\\u00e2u prompt th\\u01b0\\u1eddng d\\u00f9ng v\\u00e0o \\u00f4 chat trong 1 ch\\u1ea1m", "Snippets \\u203a", "openPromptSnippets") + ","
        + action_card("agy-mod-rules", "Global Rules (AGENTS.md) & Export .md", "S\\u1eeda lu\\u1eadt to\\u00e0n c\\u1ee5c cho AI ho\\u1eb7c xu\\u1ea5t h\\u1ed9i tho\\u1ea1i ra Markdown", "Rules \\u203a", "openGlobalRules") + ","
        + action_card("agy-mod-ssh", "SSH Key Manager (ed25519)", "T\\u1ea1o & Copy Public Key d\\u00e1n th\\u1eb3ng v\\u00e0o GitHub / GitLab", "SSH \\u203a", "openSshKeys") + ","
        + action_card("agy-mod-mcp", "MCP Server Quick Manager", "B\\u1eadt/t\\u1eaft nhanh Filesystem, GitHub, Context7, Memory, Fetch, SQLite MCP", "MCP \\u203a", "openMcpManager") + ","
        + action_card("agy-mod-daemon", "Background Daemon (agy-daemon)", "Qu\\u1ea3n l\\u00fd t\\u00e1c v\\u1ee5 n\\u1ec1n, ch\\u1ea1y ngay, t\\u1ea1m d\\u1eebng & xem log tr\\u1ef1c quan", "Tasks \\u203a", "openDaemonManager") + ","
        + action_card("agy-mod-lang", "Ng\\u00f4n ng\\u1eef giao di\\u1ec7n Mod (VI / EN)", "Chuy\\u1ec3n \\u0111\\u1ed5i Auto / Ti\\u1ebfng Vi\\u1ec7t / English cho to\\u00e0n b\\u1ed9 Bottom Sheet", "Lang \\u203a", "openModLang") + ","
        + action_card("agy-mod-diag", "Xu\\u1ea5t g\\u00f3i ch\\u1ea9n \\u0111o\\u00e1n (.zip)", "G\\u1ed9p core.log (\\u0111\\u00e3 \\u1ea9n token) & th\\u00f4ng s\\u1ed1 m\\u00e1y ra file .zip", ".zip \\u203a", "exportDiagnostics") + ","
        + f"{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,"
        + f"{r}.createElement({toggle_row},{{label:\"Quick Assistive Dot (N\\u00fat b\\u00f3ng n\\u1ed5i)\","
        + "description:\"Hi\\u1ec7n n\\u00fat tr\\u00f2n nh\\u1ecf m\\u00e9p ph\\u1ea3i m\\u1edf nhanh Snippets, Shell, Port Radar & Export .md\","
        + "checked:isQuickDot,onCheckedChange:onQuickDotToggle}))),"
        + action_card("agy-mod-tools", "Mod Tools", "Backup/Restore .tar.gz, Git Sync, UI Scale, Power, Proxy, Core & Logs", "Open \\u203a", "openModTools") + ","
        + quick_skills_card + ","
        + gh_token_card + ","
        + f"{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,"
        + f"{r}.createElement({toggle_row},{{label:\"App Lock (V\\u00e2n tay / PIN)\","
        + "description:\"Kh\\u00f3a \\u1ee9ng d\\u1ee5ng b\\u1eb1ng v\\u00e2n tay ho\\u1eb7c m\\u00e3 PIN khi m\\u1edf app\","
        + "checked:isAppLock,onCheckedChange:onAppLockToggle}))),"
        + f"{r}.createElement({card_outer},null,{r}.createElement({card_inner},null,"
        + f"{r}.createElement({toggle_row},{{label:\"Auto-Backup tr\\u01b0\\u1edbc khi OTA\","
        + "description:\"T\\u1ef1 t\\u1ea1o b\\u1ea3n sao l\\u01b0u .tar.gz an to\\u00e0n tr\\u01b0\\u1edbc khi t\\u1ea3i b\\u1ea3n c\\u1eadp nh\\u1eadt OTA\","
        + "checked:isAutoBkp,onCheckedChange:onAutoBkpToggle}))),"
        + action_card("agy-mod-shizuku", "Shizuku (ADB Shell)", "Ki\\u1ec3m tra k\\u1ebft n\\u1ed1i rish uid=2000 ho\\u1eb7c m\\u1edf \\u1ee9ng d\\u1ee5ng Shizuku", "Connect \\u203a", "connectShizuku") + ","
        + action_card("agy-mod-device-info", "Device Info (Th\\u00f4ng tin thi\\u1ebft b\\u1ecb)", "CPU/ABI, RAM, Storage, Android API, Core version, Port & Shizuku", "View \\u203a", "openDeviceInfo") + ","
        + action_card("agy-mod-ota", "GitHub Update (OTA)", "\\u0110\\u1ecdc changelog Markdown & t\\u1ea3i/c\\u00e0i APK tr\\u1ef1c ti\\u1ebfp trong app", "Check OTA \\u203a", "checkUpdates")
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
    """Add Copyright item directly under Provide Feedback in both Mobile and Desktop Settings."""
    if 'openCopyright(' in content:
        return content, 0
    changed = 0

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
