# dashboard

Compose Multiplatform `wasmJs` operator UI for the discovery server.

- Build artifacts: `./gradlew :dashboard:wasmJsBrowserDistribution`
- Served by `:server` from classpath `dashboard/` at `/`
- Fetches `GET /api/dashboard` every ~2 seconds
- Android app is unrelated — stays AndroidX Compose
