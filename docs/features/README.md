# Feature index

Canonical list of product features. Agents and humans trust this index over tickets or app READMEs.

| Feature | Description | Implemented by |
| --- | --- | --- |
| [encryption](encryption/encryption-feature-design.md) | Device key lifecycle and the sole encrypt/decrypt path for payloads and local message storage | android, shared |
| [discovery](discovery/discovery-feature-design.md) | Peer find/introduce + WebRTC signaling; ICE creds for coturn; messages stay off discovery | android, server |
| [messaging](messaging/messaging-feature-design.md) | WebRTC DataChannel text chat after introduce; encrypted in transit and at rest | android, shared |
