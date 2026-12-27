# 10-git-fix.sh -- auto-fix stale git SSL CA path and safe.directory on Android sandbox.
if [ -n "${HOME:-}" ] && [ -n "${PREFIX:-}" ]; then
    _agy_ca="$PREFIX/etc/tls/cert.pem"
    _agy_gitconfig="$HOME/.gitconfig"

    if [ -f "$_agy_gitconfig" ]; then
        # Fix stale sslcainfo left behind from another package sandbox (e.g. com.agy -> com.agy.mod)
        if grep -qE 'sslcainfo[[:space:]]*=[[:space:]]*/data/user/0/com\.agy' "$_agy_gitconfig" 2>/dev/null; then
            if ! grep -qF "$_agy_ca" "$_agy_gitconfig" 2>/dev/null; then
                sed -i "s|/data/user/0/com\.agy[^[:space:]]*/etc/tls/cert\.pem|$_agy_ca|g" "$_agy_gitconfig" 2>/dev/null || true
            fi
        fi
        # Ensure safe.directory = * for Android shared storage (/storage/emulated/0)
        if ! grep -qE 'directory[[:space:]]*=[[:space:]]*\*' "$_agy_gitconfig" 2>/dev/null; then
            printf '\n[safe]\n\tdirectory = *\n' >> "$_agy_gitconfig" 2>/dev/null || true
        fi
    else
        printf '[safe]\n\tdirectory = *\n' > "$_agy_gitconfig" 2>/dev/null || true
    fi

    unset _agy_ca _agy_gitconfig
fi
