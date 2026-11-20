# server

Ktor discovery server — introduces peers and carries WebRTC signaling; does not relay message plaintext. Feature intent: [docs/features/discovery/discovery-feature-design.md](../../docs/features/discovery/discovery-feature-design.md).

- Preferred targets: `./gradlew :server:run`, `./gradlew :server:test`.
- Depends on `:shared` for shared contracts and `:dashboard-api` for the operator snapshot DTO.
- Operator UI is Compose Multiplatform Wasm (`:dashboard`), served as static assets at `/`.
- Live data: `GET /api/dashboard` (JSON). The Wasm UI polls it about every 2s.
- ICE: `GET /presence/ice` returns STUN/TURN URLs and short-lived TURN credentials (env `PIPI_TURN_SECRET`, `PIPI_ICE_URLS`). coturn runs separately.
- `:server:run` / `:server:test` build `:dashboard:wasmJsBrowserDistribution` and copy it onto the classpath under `dashboard/`.
- Wasm tooling needs network on first build (Node/Yarn/Binaryen). JDK **17** toolchain; Gradle may download it.
