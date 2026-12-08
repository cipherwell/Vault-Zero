#!/usr/bin/env bash
# Build the portable app image and a Debian package from it.
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERSION="1.9.1"
APP="$ROOT/build/compose/binaries/main/app/VaultZero"
OUT="$ROOT/dist"
STAGE="$ROOT/build/linux-package"

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk}"
cd "$ROOT"
./gradlew createDistributable --console=plain

rm -rf "$OUT" "$STAGE"
mkdir -p "$OUT" "$STAGE/DEBIAN" "$STAGE/opt" "$STAGE/usr/bin" \
  "$STAGE/usr/share/applications" "$STAGE/usr/share/icons/hicolor/256x256/apps"

cp -a "$APP" "$STAGE/opt/vaultzero"
ln -s /opt/vaultzero/bin/VaultZero "$STAGE/usr/bin/vaultzero"
cp "$APP/lib/VaultZero.png" "$STAGE/usr/share/icons/hicolor/256x256/apps/vaultzero.png"
cat > "$STAGE/usr/share/applications/vaultzero.desktop" <<'DESKTOP'
[Desktop Entry]
Type=Application
Name=VaultZero
Comment=Offline zero-knowledge password manager
Exec=/opt/vaultzero/bin/VaultZero
Icon=/usr/share/icons/hicolor/256x256/apps/vaultzero.png
Terminal=false
Categories=Utility;Security;
DESKTOP
cat > "$STAGE/DEBIAN/control" <<CONTROL
Package: vaultzero
Version: $VERSION
Section: utils
Priority: optional
Architecture: amd64
Maintainer: Cipherwell <cipherwell@proton.me>
Description: Offline, zero-knowledge password manager and encrypted vault
 VaultZero protects local records with AES-256-GCM and Argon2id, with no
 network permission, accounts, cloud sync or telemetry.
CONTROL
if command -v dpkg-deb >/dev/null 2>&1; then
    fakeroot dpkg-deb --build --root-owner-group "$STAGE" "$OUT/VaultZero_${VERSION}_amd64.deb" >/dev/null
else
    echo "dpkg-deb not available; skipping .deb (portable tar.gz will still be built)"
fi
tar -C "$APP/.." -czf "$OUT/VaultZero-${VERSION}-linux-x86_64.tar.gz" VaultZero
(cd "$OUT" && sha256sum "VaultZero-${VERSION}-linux-x86_64.tar.gz" > "VaultZero-${VERSION}-linux-x86_64.tar.gz.sha256")
echo "Built:"
ls -lh "$OUT"
