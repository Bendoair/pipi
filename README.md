# pipi

Secure peer-to-peer messaging on Android. Device install is the identity. A Ktor discovery server introduces peers; message bodies travel direct P2P (QUIC †), not through the server.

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

Nx + `@nx/gradle` infer Gradle tasks. Project names include the Gradle colon prefix.

```text
./nx show projects
./nx show project :android
./nx run :android:assembleDebug
./nx run :server:run
./nx run :server:test
./nx run :shared:test
./nx run-many -t test
```

`npx nx …` works the same once Nx is available.
