# shared

Shared Kotlin contracts (entities, `EncryptionService`). Imported by `:android` and `:server`.

- Do not put Android Keystore or Ktor-specific code here.
- Preferred target: `./gradlew :shared:test`.
- Feature intent starts at [docs/features/encryption/encryption-feature-design.md](../../docs/features/encryption/encryption-feature-design.md).
