#!/usr/bin/env bash
# Build the Arch/CachyOS package from the portable dist archive.
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$ROOT/packaging"
makepkg -f --nocheck
mkdir -p "$ROOT/dist"
cp -f vaultzero-bin-*.pkg.tar.zst "$ROOT/dist/"
(cd "$ROOT/dist" && sha256sum vaultzero-bin-*.pkg.tar.zst > vaultzero-bin-1.9.1-1-x86_64.pkg.tar.zst.sha256)
echo "Built Arch package in $ROOT/dist"
