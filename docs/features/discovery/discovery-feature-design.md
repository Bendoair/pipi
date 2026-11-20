# Discovery — feature design

## Intention

Peers find each other through a Ktor discovery server so they can open a **P2P** channel (WebRTC DataChannel). The server introduces peers, carries **signaling** (SDP / ICE candidates), and hands out short-lived ICE credentials for coturn. It does not carry message plaintext and is not a TURN relay.

## Connections

- Called from the Android client when a user needs to locate, introduce, or signal a peer.
- Implemented by `apps/android` (client) and `apps/server` (Ktor discovery).
- May advertise the device **public** key from the encryption feature; never the private key.
- A friend list is resolved from public keys the client already holds. Removing a friend forgets that stored public key and username on this device; it does not erase chat history by itself.
- A direct-add token `username#publicKeyHash` introduces a specific peer, including one who is not listed for everyone. Both sides derive that hash from the public key.
- After introduction, message traffic is device ↔ device (WebRTC), or via **coturn TURN** when ICE cannot go direct — never via the discovery process as a message bus.
- An operator dashboard shows who is present. It is not on the message path.
- coturn (external) provides STUN and TURN; discovery mints time-limited TURN credentials from a shared secret.

## Tripwires

- Discovery server is not a message relay and must not require or store raw private keys, or a hash of a private key.
- Do not send plaintext message bodies to the discovery server.
- Encryption identity must exist before advertising a public key for discovery.
- The long-term TURN auth secret stays on the server; clients receive only short-lived credentials.
- Signaling may carry SDP and ICE candidates only — never chat bodies.

## Decisions

- Discovery-only server for presence and WebRTC signaling — keeps the server out of the confidentiality path for message content.
- The device public key is the presence identity. Usernames may be shared by more than one live peer.
- A peer stays present for 60 seconds after its last heartbeat, then it is removed.
- Presence may record an HTTP-observed client address for the operator dashboard. That address is **not** the dial target; WebRTC ICE (STUN then TURN) establishes the path.
- Heartbeats can return pending signaling envelopes so peers exchange offers, answers, and trickle ICE without a separate push channel.
- Friends are located by public key. The SHA-256 hash of that public key is derived locally on the server and on the client. It is not a field in the heartbeat.
- The client can drop a friend entry so that public key is no longer treated as known; discovery of that peer again requires add / direct-add.
- Direct add uses `username#publicKeyHash` and resolves a live peer even when that peer is private. That is how someone adds a friend who is not listed for everyone.
- `DISCOVERABLE` peers may appear in a public directory of everyone online. `PRIVATE` peers are left out of that directory and are reached by the direct-add token or by a known public key.
- The operator dashboard shows live presence, counts, and last seen.
- ICE URLs and minted TURN credentials are available to live clients so PeerConnections can use coturn.

## Future

- Stable peer addressing and reconnect after network changes.
- Public directory of discoverable peers.
- Faster signaling (WebSocket or similar) instead of heartbeat-polled envelopes.
