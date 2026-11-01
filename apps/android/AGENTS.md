# android

Consumer Android client. Feature intent: [docs/features/README.md](../../docs/features/README.md).

- Encryption Keystore impl lives here; contracts come from `:shared`.
- P2P messaging (Kwik QUIC) lives under `pipi.android.p2p`; discovery introduces peers only.
- Preferred targets: `./gradlew :android:assembleDebug`, `./gradlew :android:testDebugUnitTest`.
