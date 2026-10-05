---
name: context-client
description: Load Android client context — app entry, Keystore encryption, shared crypto contracts. Use when working on the Android app, client launch, Keystore, device identity, or client-side messaging/crypto wiring.
---

# Android client context loader

Read every file below in order without summarizing yet, then output the summary format at the end.

## Step 1 — Feature intent

- `docs/features/README.md`
- `docs/features/encryption/encryption-feature-design.md`
- `docs/features/discovery/discovery-feature-design.md`

## Step 2 — Surface map

- `apps/android/AGENTS.md`
- `AGENTS.md`

## Step 3 — Shared contracts

- `packages/shared/src/main/kotlin/pipi/shared/crypto/Encryption.kt`

## Step 4 — Android implementation

- `apps/android/src/main/AndroidManifest.xml`
- `apps/android/src/main/kotlin/pipi/android/MainActivity.kt`
- `apps/android/src/main/kotlin/pipi/android/crypto/KeystoreEncryptionService.kt`
- `apps/android/build.gradle.kts`

## Summary format

- Client role (1–2 sentences)
- Key types / contracts consumed from `:shared`
- Launch / encryption tripwires
- Gaps vs feature docs (what is stubbed or missing)
