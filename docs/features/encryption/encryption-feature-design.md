# Encryption — feature design

## Intention

On first launch, the Android client creates a device keypair and persists it safely. One encryption service owns all encrypt and decrypt operations for in-transit message payloads and at-rest local message storage. There is no user account: the device install is the identity.

## Connections

- Persisted as `DeviceIdentity` (public key material + a private-key handle in platform secure storage) and `CipherPayload` (nonce, ciphertext, algorithm metadata).
- Called from the Android app on launch (ensure keys exist) and from any messaging or local-storage path that must protect content.
- Shares types with `packages/shared` (Kotlin contracts). Android owns the Keystore-backed implementation.
- Public key may be advertised during discovery so peers can address ciphertext to this device.
- Private key never leaves the device. The discovery server never receives plaintext message content or private keys.
- WebRTC/DTLS protects the transport hop; it does not replace app-level encryption of message content.

```mermaid
flowchart LR
  Launch["App launch"] --> Ensure["Ensure DeviceIdentity"]
  Ensure --> Keystore["Android Keystore"]
  Msg["Message / storage"] --> Svc["Encryption service"]
  Svc --> Cipher["CipherPayload"]
  Svc --> Keystore
  Pub["Public key"] --> Discovery["Discovery advertise"]
```

## Tripwires

- Ordering: key ensure-or-generate must complete before any encrypt, decrypt, or discovery advertise that needs the public key.
- Generate once per install; do not rotate or regenerate silently on every launch.
- Private key material stays in Keystore (or equivalent); do not persist raw private keys in app storage or logs.
- All encrypt/decrypt goes through this service — no hand-rolled crypto in messaging, storage, or UI layers.
- Reinstall yields a new identity; v1 has no account recovery.
- Do not treat transport encryption (WebRTC/DTLS) as sufficient for message confidentiality between peers.

## Decisions

- Device-as-identity (no accounts) because the product is peer devices talking directly, not cloud user profiles.
- Single encryption service for transit and at-rest so ciphertext formats and key usage cannot fork.
- Shared Kotlin contracts in `packages/shared`; Android implements Keystore binding — Kotlin-only, no multi-language codegen.
- Concrete asymmetric identity algorithms and AEAD choices are fixed at implementation time; prefer modern AEAD with Keystore-backed private keys.

## Future

- Per-channel or session keys derived for ongoing P2P conversations.
- Key rotation and peer re-key without inventing user accounts.
- Explicit ciphertext versioning so peers can negotiate algorithm upgrades.
