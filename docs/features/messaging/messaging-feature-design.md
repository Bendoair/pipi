# Messaging — feature design

## Intention

Peers exchange text messages on a **WebRTC DataChannel** after discovery introduces them and carries signaling. The discovery server never carries message plaintext. Message bodies are encrypted with the shared encryption service before they leave the device; the same service protects chat and friend records at rest. WebRTC DTLS protects the hop; it does not replace app-level encryption.

## Connections

- Depends on [encryption](../encryption/encryption-feature-design.md) for identity, in-transit `CipherPayload`, and at-rest storage.
- Depends on [discovery](../discovery/discovery-feature-design.md) to resolve a live partner, exchange SDP / ICE candidates, and obtain ICE (STUN/TURN) config.
- Implemented by `apps/android` (WebRTC peer runtime, chat UI, encrypted local store). Shared wire/crypto contracts live in `packages/shared`.
- Friends open or resume a chat keyed by peer public key. Active sessions show history above a divider, then the live segment, with a composer. Logs shows the full transcript (folded history plus any not-yet-folded live segment) without a composer or live link. Disconnect folds the live segment into history.
- NAT traversal is owned by WebRTC ICE: prefer direct (host / server-reflexive via STUN); degrade to coturn TURN when direct fails.
- On hard failure the client re-queries presence and restarts signaling.
- Peer-link RTT (from WebRTC stats or app ping frames) drives the chat ping badge while connected.

```mermaid
flowchart LR
  Discover["Discovery introduce + signal"] --> Ice["ICE STUN then TURN"]
  Ice --> Dc["WebRTC DataChannel"]
  Dc --> AppCrypto["EncryptionService"]
  AppCrypto --> UI["Chat UI"]
  AppCrypto --> Disk["Encrypted local store"]
```

## Tripwires

- Do not relay message plaintext through the discovery server or coturn (TURN forwards ciphertext only).
- WebRTC/DTLS protects the hop; it does not replace app-level encryption of message content.
- Encrypt and decrypt only through the encryption service — no ad-hoc crypto in UI or transport framing.
- Private keys and plaintext bodies must not be logged.
- One live session per peer public key; competing offers resolve with a deterministic race rule (smaller public-key hash creates the offer).

## Decisions

- WebRTC DataChannel after introduce keeps discovery off the confidentiality path for content; TURN is a last-resort path chosen by ICE.
- Partner identity is the public key from presence; connectivity is ICE, not a presence-advertised dial IP/port.
- Active = live P2P session with composer; Logs = read-only transcript without a live link. Both modes show folded history and any current live-segment messages; only Active draws the divider and composer.
- A native WebRTC stack on Android provides PeerConnection + DataChannel so peers do not invent ICE or UDP keepalive.
- Wire framing (`WireEnvelope` / `WireMessage` / HELLO) rides on the DataChannel.
- At-rest chats and friends use the same encrypt-to-recipient path, targeting this device’s public key.

## Future

- Stable reconnect after long offline periods without user action.
- Per-conversation session keys and richer media payloads.
