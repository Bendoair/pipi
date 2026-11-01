# Feature index

Canonical list of product features. Agents and humans trust this index over tickets or app READMEs.

| Feature | Description | Implemented by |
| --- | --- | --- |
| [encryption](encryption/encryption-feature-design.md) | Device key lifecycle and the sole encrypt/decrypt path for payloads and local message storage | android, shared |
| [discovery](discovery/discovery-feature-design.md) | Peer find/introduce via the discovery server; messages stay direct P2P | android, server |
| [messaging](messaging/messaging-feature-design.md) | Direct QUIC P2P text chat after introduce; encrypted in transit and at rest | android, shared |
