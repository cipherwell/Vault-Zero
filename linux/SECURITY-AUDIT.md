# VaultZero for Linux — security audit and penetration test

**Date:** 8 December 2026
**Scope:** native Linux desktop app in `linux/` (Compose Desktop JVM), source commit under review
**Assessment type:** self-directed code review, cryptographic vector testing and adversarial input testing
**Result:** no known Critical or High findings remain after fixes; not a substitute for an independent audit

## 1. Architecture and threat model

The Linux app stores one encrypted vault file locally. It does not contain networking code, an
account system, telemetry, sync or cloud APIs.

- **Data at rest:** AES-256-GCM over the serialized vault.
- **Password KDF:** Argon2id, 128 MiB, t=3, p=1.
- **Recovery:** a second AES-256-GCM envelope keyed by a BIP-39 12-word phrase.
- **Key custody:** derived keys exist only in process memory while unlocked; the master password
  and recovery phrase are never stored.
- **Storage:** `$XDG_DATA_HOME/vaultzero/vault.vz` (or `~/.local/share/vaultzero/vault.vz`),
  owner-only permissions, atomic replacement.

Adversaries considered: an attacker with read access to the vault file or a backup, a malicious
vault/backup file, a local user process, accidental data loss, and a user who backgrounds/locks the
app at the wrong moment. A compromised OS, root, keylogger, memory scraper, or physical attacker
with an unlocked session is outside the protection boundary.

## 2. Findings

| ID | Severity | Finding | Status |
| --- | --- | --- | --- |
| VZ-LINUX-001 | High | A create/unlock/save/import operation already in flight could finish after the user locked the vault and re-open it. | **Fixed:** operation token invalidates results; `lock()` clears state, cancels the job and forces locked state; a busy guard prevents overlapping work. |
| VZ-LINUX-002 | Medium | A crafted vault file could specify arbitrary syntactically valid Argon2id parameters and turn unlock into a memory/CPU denial of service. | **Fixed:** the Linux format accepts only the current 128 MiB / t=3 / p=1 profile and a 16-byte salt. |
| VZ-LINUX-003 | Medium | The vault directory inherited the process umask (commonly `0755`), exposing the vault filename and directory contents to other local users. | **Fixed:** directory is forced to `0700`; vault and temp files are `0600`. |
| VZ-LINUX-004 | Medium | Concurrent save/import/lock operations could overwrite each other or lose the last edit. | **Fixed:** single-operation guard plus lock-token invalidation. |
| VZ-LINUX-005 | Low | Write failures on filesystems without atomic rename were unhandled; temp files could remain. | **Fixed:** atomic rename with a safe fallback, file `fsync`, and temp cleanup. |
| VZ-LINUX-006 | Low | Password/phrase input had no upper bound, allowing a local denial of service through huge input. | **Fixed:** passwords are bounded to 10–1024 characters and phrases to 1024 characters. |
| VZ-LINUX-007 | Low | Malformed vault JSON could surface a raw parser exception instead of a controlled unlock error. | **Fixed:** malformed files are wrapped in a generic `VaultUnlockException`. |

## 3. Penetration tests performed

All of the following passed on the Linux JVM test suite:

- **47 tests, 0 failures** across the Linux project:
  - Argon2id RFC 9106 known-answer vector and KDF spec handling.
  - AES-256-GCM round trip and ciphertext tamper rejection.
  - BIP-39 recovery phrase validation and checksum rejection.
  - Vault create/unlock/recovery round trips.
  - Wrong master password rejection.
  - Master-password rewrite while preserving recovery access.
  - Vault-file bit-flip/tamper rejection.
  - Encrypted backup export/import round trip.
  - Malicious high-cost KDF parameter rejection before derivation (under 2 seconds).
  - Invalid salt length rejection.
  - Oversized password rejection.
  - Malformed JSON rejection.
  - Owner-only file and directory permissions.
- **Static review:** no `java.net`, socket, HTTP, `ProcessBuilder`, `Runtime.exec`, shell execution,
  logging of secrets, or embedded local paths in the application artifact.
- **Packaged artifact:** portable app launches under Wayland; the app image contains no
  `/home/<user>`, project path or test credential strings.
- **Clipboard:** auto-clear only clears the value VaultZero placed on the clipboard; a value copied
  by another application is not erased.

## 4. Residual risks

These are accepted limitations of the initial desktop release, not fixed findings:

1. **No code signing of the Linux artifact.** A SHA-256 checksum is produced; users must verify it.
   There is no platform-independent signature chain comparable to Android APK signing.
2. **No secure memory / mlock / zeroization.** Decrypted Kotlin strings and the in-memory key can be
   captured by a compromised OS, debugger or swap; this is outside the threat model.
3. **No OS keyring integration or biometrics.** The master password is the only local unlock factor.
4. **No independent audit.** This is a self-assessment by the implementation team.
5. **No persistence of desktop preferences.** Theme, auto-lock and clipboard choices reset on launch;
   security-relevant defaults remain off as intended.
6. **Backup import requires the password**, not recovery-phrase-only import. A recovery-only backup
   restore is a future feature.
7. **No auto-update or signed update channel.** Linux packages must be distributed and verified by
   the project/repository.

## 5. Recommendations

- Commission an independent audit of `VaultStore`, `VaultCrypto`, and the desktop UI before claiming
  production-grade security.
- Publish signed release artifacts and checksums for Linux packages.
- Consider a shared JVM crypto module between Android and Linux to prevent implementation drift;
  the Linux app currently uses vendored copies of the Android crypto/model sources.
- Add OS keyring support as an optional convenience, never as a replacement for the master password.
- Add a recovery-phrase-only backup import path and persist user preferences.
- Add a memory-hardening review if the threat model expands to local malware or a compromised host.

## 6. Verdict

The Linux app is suitable for **beta/testing use** with non-critical secrets. Vault confidentiality,
recovery and tamper detection are sound in the reviewed design, and the identified High/Medium
implementation issues have been fixed and tested. It is not yet an independently audited product.
