# pipi

Secure peer-to-peer messaging on Android. Device install is the identity. A Ktor discovery server introduces peers and carries WebRTC signaling; message bodies travel P2P over WebRTC DataChannels (ICE via coturn STUN, TURN when direct fails).

## Layout

| Path | Role |
| --- | --- |
| `apps/android` | Android client |
| `apps/server` | Ktor discovery server |
| `packages/shared` | Shared Kotlin contracts |
| `docs/features/` | Feature intent (canonical index) |

Agent map: [AGENTS.md](AGENTS.md). Process reference: [GUIDE.md](GUIDE.md).

## Prerequisites

- JDK **17** for Gradle (Java 25 currently breaks the Gradle Kotlin DSL parser)
- Android SDK for `:android` targets (`local.properties` → `sdk.dir=…`; see `local.properties.example`)

## Commands (repo root only)

Gradle project paths include the leading colon.

```text
./gradlew projects
./gradlew :android:tasks
./gradlew :android:assembleDebug
./gradlew :android:testDebugUnitTest
./gradlew :server:run
./gradlew :server:test
./gradlew :shared:test
./gradlew :shared:test :server:test :android:testDebugUnitTest
```
