# pipi — agent map

Secure P2P messaging on Android. Device install is the identity. A Ktor discovery server introduces peers and carries WebRTC signaling; message traffic is P2P over WebRTC DataChannels (ICE via coturn STUN, TURN when direct fails).

## What lives where

| Path | Role |
| --- | --- |
| `apps/android` | Android client (primary user surface) |
| `apps/server` | Ktor discovery + signaling (not a message relay; not TURN) |
| `apps/dashboard` | Compose Multiplatform Wasm operator UI (served by `:server`) |
| `packages/shared` | Shared Kotlin entities and encryption contracts |
| `packages/dashboard-api` | Thin KMP DTOs for the operator dashboard snapshot |
| `docs/features/` | **WHAT** — feature intent (canonical index) |
| `docs/style/` | **WHAT** — UI / form conventions |
| `.cursor/rules/` | **HOW** — globbed conventions |
| `.claude/skills/` | Procedures (add only when workflows repeat) |

## WHAT

Feature index: [docs/features/README.md](docs/features/README.md)

Start with [encryption](docs/features/encryption/encryption-feature-design.md). Discovery is outlined in [discovery](docs/features/discovery/discovery-feature-design.md). Direct chat is [messaging](docs/features/messaging/messaging-feature-design.md) (WebRTC DataChannel after introduce).

UI style: [docs/style/README.md](docs/style/README.md) (input fields and shared controls).

## HOW

- Behavioral rules: `.cursor/rules/behavioral/`
- Stack / per-project rules: add under `.cursor/rules/stack/` or `.cursor/rules/repo/<project>/` when HOW repeats

## Commands (root only)

Use Gradle (`./gradlew`). Do not `cd` into a module and invoke Gradle there. Project paths keep the leading colon.

```text
./gradlew projects
./gradlew :android:tasks
./gradlew :android:assembleDebug
./gradlew :android:testDebugUnitTest
./gradlew :server:run
./gradlew :server:test
./gradlew :dashboard:wasmJsBrowserDistribution
./gradlew :shared:test
./gradlew :shared:test :server:test :android:testDebugUnitTest
```

Inspect tasks with `./gradlew :<name>:tasks` if a task is missing.

## SSOT

- Entity and crypto **contracts** live in `packages/shared`.
- Android owns Keystore-backed encryption implementation.
- Do not redefine the same models in the server or app.

## JDK

Run Gradle with **JDK 17**. Newer JDKs (e.g. 25) may fail parsing `*.gradle.kts`.
