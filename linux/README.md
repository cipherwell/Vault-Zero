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
- Encrypted backup export/import.
- Configurable inactivity auto-lock (Off by default) and clipboard auto-clear.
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
- `dist/VaultZero_1.9.1_amd64.deb` — produced automatically when `dpkg-deb` is available

Run the portable build:

```bash
tar -xzf dist/VaultZero-1.9.1-linux-x86_64.tar.gz
./VaultZero/bin/VaultZero
```

## Data and security

- Vault file: `$XDG_DATA_HOME/vaultzero/vault.vz`, falling back to
  `~/.local/share/vaultzero/vault.vz`.
- The file is created with `0600` permissions and written via a temporary file plus an atomic move.
- The master password and recovery phrase are never stored.
- The KDF is Argon2id with 128 MiB memory, 3 iterations and 1 lane.
- Backup export copies the encrypted vault file; restore requires the source password.
- Clipboard auto-clear only clears text that VaultZero placed there.

## Security

The Linux implementation has a self-directed [security audit and pentest](SECURITY-AUDIT.md).
The portable archive is accompanied by a SHA-256 checksum. This is not an independent audit.

## Tests

```bash
JAVA_HOME=/usr/lib/jvm/java-17-openjdk ./gradlew test
```

Tests cover create/unlock/recovery, wrong-password rejection, password rotation, tamper rejection,
backup export/import, AES-GCM round trips and BIP-39 validation.

## Limitations

- No biometric unlock or OS keyring integration.
- No sync, sharing or recipient-based backup encryption.
- UI is English-only in this initial desktop release.
- Not independently audited.
