# Messaging — feature design

## Intention

Peers exchange text messages on a **direct** P2P channel after discovery introduces them. The discovery server never carries message plaintext. Each device listens for inbound peers and dials a partner using the IP, QUIC port, and public key from presence. Message bodies are encrypted with the shared encryption service before they leave the device; the same service protects chat and friend records at rest.

## Connections

- Depends on [encryption](../encryption/encryption-feature-design.md) for identity, in-transit `CipherPayload`, and at-rest storage.
- Depends on [discovery](../discovery/discovery-feature-design.md) only to resolve a live partner to `{ip, port, publicKey}`.
- Implemented by `apps/android` (QUIC peer runtime, chat UI, encrypted local store). Shared wire/crypto contracts live in `packages/shared`.
- Friends open or resume a chat keyed by peer public key. Active sessions show history above a divider, then the live segment, with a composer. Logs shows the full transcript (folded history plus any not-yet-folded live segment) without a composer or live link. Disconnect folds the live segment into history.
- Connection keepalive and IP-change handling are owned by the QUIC stack. On hard failure the client re-queries presence and redials.
- Peer-link RTT (smoothed) drives the chat ping badge while connected.

```mermaid
flowchart LR
  Discover["Discovery introduce"] --> Addr["ip + port + publicKey"]
  Addr --> Quic["Direct QUIC"]
  Quic --> AppCrypto["EncryptionService"]
  AppCrypto --> UI["Chat UI"]
  AppCrypto --> Disk["Encrypted local store"]
```

## Tripwires

- Do not relay message plaintext through the discovery server.
- QUIC/TLS protects the hop; it does not replace app-level encryption of message content.
- Encrypt and decrypt only through the encryption service — no ad-hoc crypto in UI or transport framing.
- Private keys and plaintext bodies must not be logged.
- v1 assumes the partner address from presence is reachable (LAN or otherwise dialable). QUIC connection migration is not NAT hole punching.
- One live session per peer public key; competing dials resolve with a deterministic race rule.

## Decisions

- Direct P2P after introduce keeps the server off the confidentiality path.
- Partner addressing is IP + QUIC port + public key from presence — no separate messaging directory.
- Active = live P2P session with composer; Logs = read-only transcript without a live link. Both modes show folded history and any current live-segment messages; only Active draws the divider and composer.
- A pure-Java QUIC stack (Kwik †) provides client and server roles on device so peers do not invent UDP framing or keepalive.
- At-rest chats and friends use the same encrypt-to-recipient path, targeting this device’s public key.

## Future

- NAT traversal and hole punching so peers behind cellular NATs can meet without a relay. †
- Stable reconnect after long offline periods without user action.
- Per-conversation session keys and richer media payloads.
