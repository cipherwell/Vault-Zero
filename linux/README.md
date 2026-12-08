# VaultZero for Linux

VaultZero for Linux is a native **Compose Desktop** application that reuses VaultZero's
Argon2id/AES-256-GCM/BIP-39 cryptography and an encrypted local vault file.

## Features

- Create/unlock with a master password; one-time 12-word recovery kit.
- Password and recovery envelopes both protect the same vault with Argon2id (128 MiB, t=3).
- AES-256-GCM vault file with a per-save random IV and authenticated encryption.
- Lock/unlock, search, category filters and record CRUD.
- Logins, payment cards, API secrets, crypto wallets, secure notes and identities.
- Generated passwords with a strength meter.
- Encrypted backup export/import, including restore with the recovery phrase.
- Configurable inactivity auto-lock (Off by default) and clipboard auto-clear.
- Theme, auto-lock and clipboard preferences persist in a non-secret settings file.
- No networking code, accounts, telemetry or cloud APIs.

## Requirements

- Linux x86_64
- JDK **17** for building
- The included Gradle wrapper

## Run from source

```bash
cd linux
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew run
```

## Build a portable distribution

```bash
cd linux
./package-linux.sh
```

Outputs:

- `dist/VaultZero-1.9.1-linux-x86_64.tar.gz` — portable app with bundled runtime
- `dist/VaultZero_1.9.1_amd64.deb` — Debian package (built with `dpkg-deb` or `ar`)

Run the portable build:

```bash
tar -xzf dist/VaultZero-1.9.1-linux-x86_64.tar.gz
./VaultZero/bin/VaultZero
```

Arch/CachyOS package:

```bash
./package-arch.sh
sudo pacman -U dist/vaultzero-bin-1.9.1-1-x86_64.pkg.tar.zst
```

Every artifact has a matching `.sha256` file. These platform artifacts are published on the
**same `v<version>` GitHub release as the Android APK**; do not create a separate Linux-only
release or mark it as Latest.

## Data and security

- Vault file: `$XDG_DATA_HOME/vaultzero/vault.vz`, falling back to
  `~/.local/share/vaultzero/vault.vz`.
- The file is created with `0600` permissions and written via a temporary file plus an atomic move.
- The master password and recovery phrase are never stored.
- The KDF is Argon2id with 128 MiB memory, 3 iterations and 1 lane.
- Backup export copies the encrypted vault file. Restore supports either the backup password
  or its recovery phrase plus a new local master password.
- Clipboard auto-clear only clears text that VaultZero placed there.
- Desktop preferences live at `$XDG_CONFIG_HOME/vaultzero/settings.properties` (or
  `~/.config/vaultzero/settings.properties`) and never contain secrets.

## UI

The [UI audit](UI-AUDIT.md) documents the screens, acceptance test and known accessibility limits.
KDE users can install the portable build into the application menu with:

```bash
./install-kde.sh
```

This creates a KDE application-menu entry, icon, and KRunner-launchable desktop file under
`~/.local/share/applications`, with the runtime installed under `~/.local/opt/vaultzero`.

## Security

The Linux implementation has a self-directed [security audit and pentest](SECURITY-AUDIT.md).
The portable archive is accompanied by a SHA-256 checksum. This is not an independent audit.

## Tests

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew test
```

Tests cover create/unlock/recovery, wrong-password rejection, password rotation, tamper rejection,
backup export/import, AES-GCM round trips and BIP-39 validation.

## Third-party notices

The distribution bundles Kotlin, Compose Multiplatform, Skiko, Bouncy Castle, org.json and an
OpenJDK runtime. See [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md) and the runtime legal notices
under `lib/runtime/legal/`.

## Limitations

- No biometric unlock or OS keyring integration.
- No sync, sharing or recipient-based backup encryption.
- UI is English-only in this initial desktop release.
- Not independently audited; Linux artifacts are checksummed but not code-signed.
