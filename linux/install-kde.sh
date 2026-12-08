#!/usr/bin/env bash
# Install the portable build into the user's KDE application menu.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRC="$ROOT/build/compose/binaries/main/app/VaultZero"
PREFIX="${XDG_DATA_HOME:-$HOME/.local/share}"
APP="$HOME/.local/opt/vaultzero"

if [ ! -x "$SRC/bin/VaultZero" ]; then
  echo "Build the app first: ./package-linux.sh" >&2
  exit 1
fi

case "$APP" in
  "$HOME/.local/opt/vaultzero") ;;
  *) echo "Refusing unexpected install target: $APP" >&2; exit 1 ;;
esac
if [ -d "$APP" ]; then
  rm -rf -- "$APP"
fi
mkdir -p "$APP" "$PREFIX/applications" "$PREFIX/icons/hicolor/256x256/apps" "$PREFIX/doc/vaultzero"
cp -a "$SRC/." "$APP/"
cp "$SRC/lib/VaultZero.png" "$PREFIX/icons/hicolor/256x256/apps/vaultzero.png"
cp "$ROOT/../LICENSE" "$PREFIX/doc/vaultzero/LICENSE"
cp "$ROOT/THIRD-PARTY-NOTICES.md" "$PREFIX/doc/vaultzero/THIRD-PARTY-NOTICES.md"
sed "s#^Exec=.*#Exec=$APP/bin/VaultZero#; s#^Icon=.*#Icon=$PREFIX/icons/hicolor/256x256/apps/vaultzero.png#" \
  "$ROOT/packaging/vaultzero.desktop" > "$PREFIX/applications/vaultzero.desktop"
chmod 644 "$PREFIX/applications/vaultzero.desktop"
if command -v kbuildsycoca6 >/dev/null 2>&1; then
  kbuildsycoca6 >/dev/null 2>&1 || true
fi
echo "Installed VaultZero in the KDE application menu."
echo "Launch it from the menu, KRunner, or: $APP/bin/VaultZero"
