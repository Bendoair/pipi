# Discovery — feature design

## Intention

Peers find each other through a Ktor discovery server so they can open a **direct** P2P channel (QUIC †). The server introduces or locates peers; it does not carry message plaintext.

## Connections

- Called from the Android client when a user needs to locate or introduce a peer.
- Implemented by `apps/android` (client) and `apps/server` (Ktor discovery).
- May advertise the device **public** key from the encryption feature; never the private key.
- After introduction, message traffic is device ↔ device (QUIC †), not via the discovery server.

## Tripwires

- Discovery server is not a message relay and must not require or store private keys.
- Do not send plaintext message bodies to the discovery server.
- Encryption identity must exist before advertising a public key for discovery.

## Decisions

- Discovery-only server with direct P2P for messages — keeps the server out of the confidentiality path.
- Protocol and addressing details (how peers are named, NAT traversal, QUIC stack) are specified when this feature is implemented beyond the stub.

## Future

- Stable peer addressing and reconnect after network changes.
- Optional operator-facing server dash for health and peer presence — not required for the message path.
