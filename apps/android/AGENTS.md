# android

Consumer Android client. Feature intent: [docs/features/README.md](../../docs/features/README.md).

- Encryption Keystore impl lives here; contracts come from `:shared`.
- P2P messaging (WebRTC DataChannel) lives under `pipi.android.p2p`; discovery introduces peers and carries signaling.
- Preferred targets: `./gradlew :android:assembleDebug`, `./gradlew :android:testDebugUnitTest`.
