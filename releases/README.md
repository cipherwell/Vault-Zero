# 📦 VaultZero — Releases & Verification Center

Compiled binaries are distributed through
[**GitHub Releases**](https://github.com/cipherwell/Vault-Zero/releases). The source tree stays clean
for F-Droid/IzzyOnDroid; store uploads use the same source and are signed with the production key.

## ⬇️ Latest: `v1.8.0` (Argon2id 128 MiB + PQC review)

| Asset | File | Size | SHA-256 |
| --- | --- | ---: | --- |
| **APK (direct)** | [`VaultZero-v1.8.0.apk`](https://github.com/cipherwell/Vault-Zero/releases/download/v1.8.0/VaultZero-v1.8.0.apk) | 2,232,313 B | `b6db7e685e9741a200878fe5be5e320cf9c073ed20c46aab4df2e24065e41880` |
| **Checksums** | `VaultZero-v1.8.0.apk.sha256` | — | full digest |
| **Release notes** | [`v1.8.0.md`](v1.8.0.md) | — | Argon2id 128 MiB, PQC review |

**Application ID:** `com.cipherwell.vaultzero`  
**Signing certificate:** `6292a1fc630c200e7ec5342248ba7a6ae30a893fd882b2ad4188f699bbb607e7`

```bash
sha256sum -c VaultZero-v1.8.0.apk.sha256
apksigner verify --print-certs VaultZero-v1.8.0.apk
```

### Upgrading

`v1.6.0` installs over `v1.5.0` (same Cipherwell signing identity). Existing vaults and backups keep
working: PBKDF2 envelopes are transparently migrated to Argon2id on the next successful unlock.
Package migrations from the old `com.aistudio.vaultzero.secvlt` identity are documented in
[`v1.5.0.md`](v1.5.0.md).
