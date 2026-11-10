# dashboard-api

Thin KMP DTOs (`DashboardSnapshot`) shared by JVM `:server` and Wasm `:dashboard`.

- Prefer `./gradlew :dashboard-api:compileKotlinJvm` / `:dashboard-api:compileKotlinWasmJs`.
- Keep this module free of crypto, presence logic, and UI.
