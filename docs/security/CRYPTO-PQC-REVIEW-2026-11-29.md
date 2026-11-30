# VaultZero cryptographic inventory and post-quantum readiness review

**Date:** 29 November 2026
**Scope:** cryptographic inventory, algorithm selection, migration planning
**Audience:** maintainers, auditors, and technically interested users

## 1. Purpose

This review documents the primitives used by VaultZero, evaluates proposals to increase symmetric
key sizes and to introduce sntrup761, and sets out a migration plan for post-quantum cryptography.
It is an engineering assessment, not an independent audit.

## 2. Executive summary

- Vault records and backups are protected with **AES-256-GCM** under a random 256-bit Vault Master
  Key. Passwords and recovery phrases are converted to keys with **Argon2id**; biometric unlocking
  wraps the VMK with a **256-bit AES-GCM Android Keystore key**.
- The vault, backup and biometric paths contain **no RSA or ECC**. RSA-4096 is used only for APK and
  F-Droid repository signing.
- **AES-256 is the largest key size defined for AES.** There is no 4096-bit AES parameter; extending
  a symmetric key beyond 256 bits does not increase the security of AES-256-GCM.
- **sntrup761 is a key-encapsulation mechanism for network key exchange**, specified for hybrid SSH
  in RFC 9941 (Informational). It is not an authenticated cipher and has no role in an offline,
  at-rest vault. For future key establishment, ML-KEM (FIPS 203) is the standards-based choice.
- Confidentiality of the encrypted vault relies on symmetric cryptography: AES-256 retains
  approximately 128-bit security against Grover-style quantum search. The practical attack surface
  is the Master Password, which is why the KDF work factor matters.
- **v1.8.0 raises Argon2id memory from 64 MiB to 128 MiB** and migrates existing vaults on unlock.
  No cipher, key length, recovery-kit or backup-format change is made.

## 3. Cryptographic inventory

| Component | Algorithm and parameters | Role |
| --- | --- | --- |
| Record and backup encryption | AES-256-GCM, 96-bit random IV, 128-bit tag, per-record AAD | Confidentiality and integrity of all records |
| Vault Master Key | 256 random bits from `SecureRandom` | Root key, never derived from a password |
| Password KDF | Argon2id v1.3, **128 MiB**, t=3, p=1, 128-bit salt | Password → key-encryption key |
| Recovery KDF | Argon2id v1.3, same parameters, independent salt | BIP-39 phrase → key-encryption key |
| Recovery phrase | BIP-39, 12 words (128-bit entropy) | Offline recovery |
| Biometric wrapping | AES-256-GCM in Android Keystore, per-use biometric authorisation, StrongBox if available | Binds the VMK to device hardware |
| Backup envelope | AES-256-GCM; KDF specifications stored per envelope; format 3.3 | Portable encrypted backup |
| APK signing | RSA-4096, APK Signature Scheme v2 | Update authenticity only |
| F-Droid repository signing | RSA-4096 | Repository index authenticity |
| Network access | None; no INTERNET permission | No transport cryptography in the app |

## 4. Algorithm assessment

### 4.1 Symmetric encryption and key size

AES is standardised by FIPS 197 with 128-, 192- and 256-bit keys. AES-256 is the maximum standard
parameter and is already used for every record, backup and biometric wrapping key. A "4096-bit AES"
construction is not defined by any recognised standard; a custom wider-key variant would be
unreviewed, incompatible with platform crypto providers, and would not raise the security level of
AES-256-GCM.

The relevant questions for a local vault are nonce management, key custody and password strength,
not key length beyond 256 bits. VaultZero uses a random 96-bit GCM nonce per record and a random
256-bit VMK; the expected number of records is far below the point where GCM nonce collision risk is
material.

### 4.2 Key establishment and sntrup761

A KEM establishes a shared secret between two parties over a channel. VaultZero has no network and
no second party, so there is no key exchange to protect. Adding a KEM to the local format would
require storing a private key on the same device, adding complexity without protecting against an
attacker who already has the encrypted database.

sntrup761 is one component of the **sntrup761x25519-sha512** SSH key-exchange method described in
RFC 9941. That document is Informational, not an Internet Standard, and its use is SSH transport.
It is not a replacement for AES-GCM at rest. If VaultZero later adds synchronisation or secret
sharing, the appropriate design is a hybrid **X25519 + ML-KEM** exchange (for example ML-KEM-768,
or ML-KEM-1024 for higher margins), with a reviewed key combiner and HKDF-SHA-384.

### 4.3 Password-based key derivation

Argon2id is a memory-hard KDF designed for password-based key derivation (RFC 9106). The previous
64 MiB, t=3, p=1 profile already met the RFC's second recommended profile (64 MiB, t=3) and exceeded
the OWASP minimum (19 MiB, t=2, p=1). The new 128 MiB profile doubles the memory cost of offline
guessing while remaining within the application's supported and validated range.

Memory-hardness does not compensate for a weak or reused Master Password; the generator, strength
meter and recovery-kit design remain part of the security model.

### 4.4 Update signing and RSA

The Android APK is signed with an RSA-4096 key using APK Signature Scheme v2. RSA-4096 is also used
for the F-Droid repository index. These keys protect update authenticity; they do not encrypt vault
records.

No public, practical break of RSA-2048 has been demonstrated. The public factoring record is RSA-250
(829 bits, 2020), far below deployed 2048-bit keys. Separately, a sufficiently capable quantum
computer running Shor's algorithm would break RSA regardless of whether the key is 2048 or 4096
bits, and NIST IR 8547 sets a transition away from quantum-vulnerable public-key algorithms
(deprecated after 2030, disallowed after 2035).

Android 17 introduces APK Signature Scheme v3.2, which combines a classical signature with ML-DSA-65
or ML-DSA-87 and lets older Android releases fall back to the v3.0/v3.1 block. This is the correct
direction for update signing, but it requires new signing keys, a shared signing lineage, a retained
classical fallback block, and tooling support from the distribution channel. It is a planned
migration, not an emergency change.

### 4.5 Post-quantum scope

Post-quantum algorithms address public-key operations: key establishment and signatures. They do not
replace symmetric ciphers. For VaultZero:

- **Data at rest:** AES-256-GCM remains appropriate. Grover's algorithm gives at most a quadratic
  speed-up; AES-256 still provides a large security margin, and NIST assesses that practical Grover
  attacks are unlikely to provide an advantage against AES.
- **Key establishment:** not present today. A future sync/sharing feature should use hybrid
  X25519 + ML-KEM.
- **Signatures:** APK/repository signing should move to hybrid ML-DSA when the Android and F-Droid
  ecosystems support it.
- **Password KDF:** Argon2id remains the right primitive; increasing its cost is the meaningful
  at-rest hardening.

## 5. Changes in v1.8.0

- Argon2id memory raised from 65,536 KiB (64 MiB) to 131,072 KiB (128 MiB), with t=3 and p=1.
- New vaults use the 128 MiB specification. Existing vaults re-wrap both key envelopes on the first
  successful unlock; the specification is stored per envelope so older 64 MiB vaults and backups
  remain readable.
- No change to AES-256-GCM, VMK length, BIP-39 recovery, Keystore biometrics, or the backup format.
- Expected cost: roughly twice the KDF time, including a one-time migration unlock.

## 6. Roadmap

1. **Crypto agility:** add explicit cipher and envelope version identifiers so a future cipher or
   hybrid-KEM migration can be introduced without ambiguity.
2. **Compatibility testing:** cross-version restore tests for PBKDF2, 64 MiB Argon2id and 128 MiB
   Argon2id vaults; backup import/export round trips.
3. **Post-quantum transport (if sync is added):** X25519 + ML-KEM-768/1024, HKDF-SHA-384,
   AES-256-GCM, stored algorithm identifiers, reviewed combiner.
4. **Post-quantum update signing:** Android 17 APK Signature Scheme v3.2 hybrid ML-DSA-65/87 with a
   classical v3.0/v3.1 fallback, after distribution tooling support.
5. **Independent audit:** external review of the envelope, KDF, backup and platform-key code before
   any stable 1.0 claim.

## 7. References

- NIST FIPS 203, *Module-Lattice-Based Key-Encapsulation Mechanism Standard*, August 2024 —
  <https://csrc.nist.gov/pubs/fips/203/final>
- NIST, *First 3 Finalized Post-Quantum Encryption Standards*, August 2024 —
  <https://www.nist.gov/news-events/news/2024/08/nist-releases-first-3-finalized-post-quantum-encryption-standards>
- NIST IR 8547, *Transition to Post-Quantum Cryptography Standards*, October 2026 —
  <https://csrc.nist.gov/pubs/ir/8547/final>
- NIST PQC FAQ (symmetric algorithms and Grover) —
  <https://csrc.nist.gov/projects/post-quantum-cryptography/faqs>
- NIST FIPS 197, *Advanced Encryption Standard (AES)*
- RFC 9106, *Argon2 Memory-Hard Function for Password Hashing and Proof-of-Work Applications* —
  <https://www.rfc-editor.org/rfc/rfc9106.html>
- OWASP, *Password Storage Cheat Sheet* —
  <https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html>
- RFC 9941, *sntrup761x25519-sha512 for SSH* (Informational) —
  <https://www.rfc-editor.org/rfc/rfc9941.html>
- Android Open Source Project, *APK signature scheme v3.2* —
  <https://source.android.com/docs/security/features/apksigning/v3-2>
- NSA, *Commercial National Security Algorithm Suite 2.0* —
  <https://media.defense.gov/2022/Sep/07/2003071834/-1/-1/0/CSA_CNSA_2.0_ALGORITHMS_.PDF>
