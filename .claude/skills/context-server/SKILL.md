---
name: context-server
description: Load discovery server context — Ktor health/entry, shared contracts, discovery intent. Use when working on the Ktor server, peer discovery, introduce endpoints, or server-side shared types.
---

# Discovery server context loader

Read every file below in order without summarizing yet, then output the summary format at the end.

## Step 1 — Feature intent

- `docs/features/README.md`
- `docs/features/discovery/discovery-feature-design.md`
- `docs/features/encryption/encryption-feature-design.md`

## Step 2 — Surface map

- `apps/server/AGENTS.md`
- `AGENTS.md`

## Step 3 — Shared contracts

- `packages/shared/src/main/kotlin/pipi/shared/crypto/Encryption.kt`

## Step 4 — Server implementation

- `apps/server/src/main/kotlin/pipi/server/Application.kt`
- `apps/server/src/test/kotlin/pipi/server/HealthTest.kt`
- `apps/server/build.gradle.kts`

## Summary format

- Server role (1–2 sentences) — discovery only, not a message relay
- Current HTTP surface
- Shared contracts used (and what must never touch the server)
- Gaps vs discovery feature doc (what is stubbed or missing)
