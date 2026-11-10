# Discovery — feature design

## Intention

Peers find each other through a Ktor discovery server so they can open a **direct** P2P channel (QUIC †). The server introduces or locates peers; it does not carry message plaintext.

## Connections

- Called from the Android client when a user needs to locate or introduce a peer.
- Implemented by `apps/android` (client) and `apps/server` (Ktor discovery).
- May advertise the device **public** key from the encryption feature; never the private key.
- A friend list is resolved from public keys the client already holds. Removing a friend forgets that stored public key and username on this device; it does not erase chat history by itself.
- A direct-add token `username#publicKeyHash` introduces a specific peer, including one who is not listed for everyone. Both sides derive that hash from the public key.
- After introduction, message traffic is device ↔ device (QUIC †), not via the discovery server.
- An operator dashboard shows who is present. It is not on the message path.

## Tripwires

- Discovery server is not a message relay and must not require or store raw private keys, or a hash of a private key.
- Do not send plaintext message bodies to the discovery server.
- Encryption identity must exist before advertising a public key for discovery.

## Decisions

- Discovery-only server with direct P2P for messages — keeps the server out of the confidentiality path.
- The device public key is the presence identity. Usernames may be shared by more than one live peer.
- A peer stays present for 60 seconds after its last heartbeat, then it is removed.
- The peer reports its own IP and QUIC port. The server stores that address for introduction.
- Friends are located by public key. The SHA-256 hash of that public key is derived locally on the server and on the client. It is not a field in the heartbeat.
- The client can drop a friend entry so that public key is no longer treated as known; discovery of that peer again requires add / direct-add.
- Direct add uses `username#publicKeyHash` and resolves a live peer even when that peer is private. That is how someone adds a friend who is not listed for everyone.
- `DISCOVERABLE` peers may appear in a public directory of everyone online. `PRIVATE` peers are left out of that directory and are reached by the direct-add token or by a known public key.
- The operator dashboard shows live presence, counts, and last seen.

## Future

- Stable peer addressing and reconnect after network changes.
- Public directory of discoverable peers.
- NAT traversal / hole punching so peers behind cellular NATs can meet without a relay (QUIC migration is not hole punching). †
