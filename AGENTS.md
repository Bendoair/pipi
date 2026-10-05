# pipi — agent map

Secure P2P messaging on Android. Device install is the identity. A Ktor discovery server introduces peers; message traffic is direct P2P (QUIC †).

## What lives where

| Path | Role |
| --- | --- |
| `apps/android` | Android client (primary user surface) |
| `apps/server` | Ktor discovery server (not a message relay) |
| `packages/shared` | Shared Kotlin entities and encryption contracts |
| `docs/features/` | **WHAT** — feature intent (canonical index) |
| `.cursor/rules/` | **HOW** — globbed conventions |
| `.claude/skills/` | Procedures (add only when workflows repeat) |

## WHAT

Feature index: [docs/features/README.md](docs/features/README.md)

Start with [encryption](docs/features/encryption/encryption-feature-design.md). Discovery is outlined in [discovery](docs/features/discovery/discovery-feature-design.md).

## HOW

- Behavioral rules: `.cursor/rules/behavioral/`
- Stack / per-project rules: add under `.cursor/rules/stack/` or `.cursor/rules/repo/<project>/` when HOW repeats

## Commands (root only)

Use Nx (`./nx` or `npx nx`). Do not `cd` into a module and run Gradle as the documented workflow. Gradle project names keep the leading colon.

```text
./nx show projects
./nx show project :android
./nx run :android:assembleDebug
./nx run :android:testDebugUnitTest
./nx run :server:run
./nx run :server:test
./nx run :shared:test
./nx run-many -t test
```

Inspect targets with `./nx show project :<name>` if a task is missing.

## SSOT

- Entity and crypto **contracts** live in `packages/shared`.
- Android owns Keystore-backed encryption implementation.
- Do not redefine the same models in the server or app.

## JDK

Run Gradle/Nx with **JDK 17**. Newer JDKs (e.g. 25) may fail parsing `*.gradle.kts`.
