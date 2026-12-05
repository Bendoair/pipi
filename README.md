# pipi

Secure peer-to-peer messaging on Android. Installing the app is your identity — no accounts. Phones find each other through a small discovery server, then chat directly over WebRTC DataChannels. Message bodies never go through the server; it only introduces peers and carries signaling (plus short-lived ICE credentials for STUN/TURN).

## What you need

- **JDK 17** for Gradle (newer JDKs may fail parsing `*.gradle.kts`)
- **Android SDK** for the client (`local.properties` → `sdk.dir=…`; see `local.properties.example`)
- A machine that can run the **discovery server** (and optionally **coturn** for STUN/TURN when peers are not on the same LAN)

## Quick start

From the repo root:

```text
./gradlew :server:run
./gradlew :android:assembleDebug
```

Install the debug APK on a device or emulator. In **Settings**, set the discovery server host to a reachable IP (emulator default is `10.0.2.2` → host loopback; a physical phone needs your machine’s LAN IP or a public host). Port defaults to `8080`.

```text
./gradlew :android:testDebugUnitTest
./gradlew :server:test
./gradlew :shared:test
```

## Hosting / public reachability

Peers only need the discovery server (and ICE) to be reachable from both devices.

| Setup | When it fits |
| --- | --- |
| **Same LAN** | Run `:server:run` on a PC; open `8080/tcp` if a firewall is on; point the app at that PC’s LAN IP. |
| **Hosted VPS / cloud** | Run the same Ktor server on a public host (or behind a reverse proxy). Point both clients at that hostname or public IP. |
| **STUN/TURN (coturn)** | Needed when direct P2P fails (strict NATs, cross-network). Run coturn separately; set `PIPI_TURN_SECRET` and `PIPI_ICE_URLS` for the discovery server. See [docs/ops/coturn.md](docs/ops/coturn.md). |

The discovery server is **not** a message relay and **not** TURN. Optional operator UI (Wasm dashboard) is served by `:server` at `/`.

## Layout

| Path | Role |
| --- | --- |
| `apps/android` | Android client |
| `apps/server` | Discovery + signaling (Ktor) |
| `apps/dashboard` | Operator UI (served by the server) |
| `packages/shared` | Shared Kotlin contracts |
| `docs/features/` | Feature intent |
| `docs/ops/` | Ops notes (e.g. coturn) |

Agent map and commands: [AGENTS.md](AGENTS.md).
