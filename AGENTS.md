# ModeLLM agent guide

Offline-first Android client for [models.dev](https://models.dev); Room is the source of truth and network sync replaces all tables in one transaction. There is no bundled seed catalog (fresh installs start empty).

## Build and verify

```powershell
gradlew.bat assembleDebug
gradlew.bat test
gradlew.bat detekt
gradlew.bat detektDebug                    # Also runs type-resolved rules
gradlew.bat connectedDebugAndroidTest      # Requires a connected device or emulator
gradlew.bat :app:generateBaselineProfile   # Requires API 28+ device
```

- Unit tests cover data contracts only; build and run the app to verify UI or end-to-end behavior changes.
- Keep Detekt on `2.0.x` (`1.23.x` cannot read Kotlin 2.3 metadata) and keep `gradle/gradle-daemon-jvm.properties` (provisions JDK 25 for the Gradle daemon).
- `:app:generateBaselineProfile` updates `app/src/release/generated/baselineProfiles/`; commit changed profiles, keep journeys independent of synced catalog rows, and stop any `android layout` or `UiAutomation` client first.
- If `keystore.properties` exists at the repository root, all four keys (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) must be non-blank or every Gradle task fails during configuration. Never commit `keystore.properties` or `*.jks`/`*.keystore`.

## Architectural invariants

- Upstream `models.dev` JSON drifts without schema versioning: decode via lenient `CatalogJson` and keep all `data/remote/dto/` properties nullable.
- `CatalogSyncer.validatePayload()` rejects responses with `< 500` canonical or search models, `< 50` labs, or empty providers/models; keep this guard and size test fixtures accordingly.
- Automatic WorkManager syncs fetch only when `lastSyncedAt == null` or `>= 24h` old and retry up to 3 times; manual sync (`force_refresh`) always fetches and never retries.
- `CanonicalCatalogBuilder` is the sole place resolving provider variants into canonical models and labs (case-insensitive IDs; excludes `status == "alpha"`). Match canonical and model IDs case-insensitively (`LOWER(...)`) in DAO queries.
- Room uses `fallbackToDestructiveMigration(dropAllTables = true)` because the catalog is re-downloadable: bump `@Database(version = ...)` and commit exported `app/schemas/` JSON without writing migrations.
- Add pushed destinations as `@Serializable` `NavKey` types in `ui/navigation/Routes.kt`, and use `LocalAppPalette` and `Dimens` instead of hardcoded colors or spacing outside `ui/theme/`.
- Format commit subjects as lowercase Conventional Commits (`feat: ...`, `fix(ui): ...`, `chore: ...`).
