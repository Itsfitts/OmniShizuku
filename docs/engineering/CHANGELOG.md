# Engineering Changelog

## Unreleased (ShizukuPlus-API Transition)

### ShizukuPlus-API Client & AIDL Surface (`api/`)
- Selectively merged [`thejaustin/ShizukuPlus-API`](https://github.com/thejaustin/ShizukuPlus-API) (`13.2.0-plus`, commit `784e2935`) into the vendored `api/` tree (`api_version_name = 14.5.0-plus`, keeping `SERVER_VERSION = 14`).
- Added `ShizukuPlusAPI.java` with backward-compatible `CommandResult.timedOut` and timeout/bounded-capture `executeShell(...)` overloads, `ITaskManagerPlus.aidl`, 24 `IShizukuService.aidl` Plus methods (`= 107..130`), and `IShizukuApplication.aidl` callbacks (`dispatchLog = 3`, `dispatchSentryEvent = 4`), plus descriptor comments on `IRemoteProcess.aidl` and `IShizukuApplication.aidl`.
- Updated `Shizuku.java` (`volatile` state fields, `OnLogListener`/`OnSentryEventListener`, `isCustomApiEnabled()` tx `10002`, and `Dhizuku.getBinder()` tx `10003`), `ShizukuRemoteProcess.java` (constructor null check, non-throwing `destroy()`, `DeadObjectException` -> `false` in `alive()`), `SystemServiceHelper.java` (evict dead cached binders, skip caching nulls, log instead of `printStackTrace`), and `Sui.java`.
- Preserved OmniShizuku security and reliability patches: `UserServiceManager` input validators (`validateClassName`, `validateProcessNameSuffix`, `validateTag`) and spawn retries, `Service.newProcess` argument checks, `ShizukuServiceConnection` `CopyOnWriteArraySet`, `RishTerminal` reply parcels and daemon watcher, and `attachApplication` code `18` (`TRANSACTION_attachApplication_v13`).

### Dual Compatibility (`:provider`, `:server`, `:manager`)
- Added `af.shizuku.api.BinderContainer` and `rikka.shizuku.BinderContainer`, removed `@RestrictTo` from `moe.shizuku.api.BinderContainer`, and added R8 keep rules for all three variants (plus `ShizukuPlusAPI` and `af.shizuku.server.**`) in `api/provider/consumer-rules.pro` and `manager/proguard-rules.pro`.
- Declared dual `<uses-permission>` and `V3_SUPPORT` `<meta-data>` entries (`moe.shizuku.*` and `af.shizuku.plus.*`) in `api/provider/src/main/AndroidManifest.xml` without declaring a duplicate `<permission>` in `:manager`.
- Added `ShizukuProvider.extractBinder(Bundle)`, dual `BINDER_RECEIVED` broadcasts, and raw `"binder"` extra support via `Bundle.putBinder`.
- Updated `ShizukuManagerProvider.kt`, `AuthorizationManager.kt`, `BinderSender.kt`, `ShizukuConfigManager.java`, and `ShizukuService.java` for dual `moe.shizuku.*` / `af.shizuku.plus.*` (and `com.krishna.omnishizuku.permission.API_V23`) discovery, checks, grants, and binder delivery.

### Server-Side Plus Wiring & Reliability (`:server`, `:server-shared`, `:rish`)
- Relocated NightDog binder transaction codes from `10002`/`10003` to `10102`/`10103` in `ServerConstants.java` to eliminate collisions with `ShizukuPlus-API` (`isCustomApiEnabled = 10002`, `getDhizukuBinder = 10003`).
- Implemented core Plus handlers in `ShizukuService.java`: tx `10002` (`isCustomApiEnabled`), tx `10003` (`getDhizukuBinder`), tx `10004` (`getServerPatchVersion`), `newProcess`, `updatePlusFeatureEnabled`/`isPlusFeatureEnabled`, `setPlusSetting`/`getPlusSetting` (enforcing manager-only privacy filters), UID-scoped `getRecentLogs`, `elevateApp`, `registerAIAutomationBridge`, `onClientEvent` -> `dispatchLog`, `Logger.EventDispatcher` -> `dispatchSentryEvent`, and permission-checked `null` stubs for the 17 `af.shizuku.server.I*Plus` sub-service getters.
- Added `api project(':common')` to `api/server-shared/build.gradle` and merged `Android17Compat` calls, Android 12+ Cached Apps Freezer temp-whitelist and retry backoff (`ClientRecord`, `UserServiceRecord`, `UserServiceManager`), `CopyOnWriteArrayList` + Android 14 consent-race backoff (`ClientManager`), `packageUserServiceRecords` leak fix and `ArrayList` copy in `removeUserServicesForPackage`, `transactRemote` guards & lazy descriptor cache, `newProcessInternal` with `FailedProcess` stub and detached-process support, safe `code == 17` shifted-client `attachApplication` compat, and `Logger.EventDispatcher` (append mode).
- Hardened `:rish`: POSIX signal exit codes (`128 + WTERMSIG(status)`) in `rikka_rish_RishHost.cpp`, `waitThread.join(2500)` in `RishHost.java`, `ConcurrentHashMap` / null `env` guard / `HOSTS.remove` in `getExitCode` (`RishService.java`), and stderr diagnostics in `Rish.java` / `RishTerminal.java`.
- Added `ServerConstantsAndPlusCompatTest.java` verifying transaction-code separation and API permission helpers.

### Internal Shell Migration & Attribution
- Migrated `ShizukuShell.kt` (removing reflection on `Shizuku.newProcess`) and `ShizukuProcessUtils.kt` to `ShizukuPlusAPI.executeShell`.
- Updated `NOTICE`, `api/README.md`, and `docs/engineering/` documentation, and wrote the updated submodule reference to `.gitmodules.shizukuplus` (leaving the attached `.gitmodules` file untouched).

## Unreleased (V3 Audit & Hardening — `feat/v3-audit-security-hardening`)

### Security & Privacy
- Added `LogRedactor` (`manager/.../utils/LogRedactor.kt`) and applied automatic redaction of GitHub PATs, Bearer/Authorization tokens, Sentry/GlitchTip DSN credentials, Wi-Fi PSKs, API keys, serial numbers, and email addresses in `LogShare.kt` and `BugsinkReporter.kt`.
- Hardened `DhizukuService.kt` with a 15-second command timeout, forced process termination, null-byte filtering, redacted command logging, and `1024..65535` TCP port validation.
- Hardened `PrivilegedFilesService.kt` with a 30-second execution timeout, 1 MiB output cap, forced termination, and path/command null-byte validation.
- Hardened `BackupRestoreUtil.kt` with `inspectBackup()` restore preview, 2048-entry and 64 MiB Zip-bomb limits, canonical path containment checks, `backup_manifest.json` metadata, and staged atomic module swap with rollback on failure.

### Compatibility, Privacy UI & Diagnostics
- Wired `BackupRestoreUtil.inspectBackup()` confirmation preview dialog into `SettingsScreen.kt` restore flow.
- Wired `DeviceCompatibilityHelper` into `HomeDiagnostics.kt` and `SecuritySettingsScreen.kt` (with OEM guidance dialog).
- Added Privacy & Telemetry Dashboard to `SecuritySettingsScreen.kt` (local-only crash capture toggle, authorized apps footprint, redacted log export, and one-tap clear logs/crash data).
- Added `DeviceCompatibilityHelper` (`manager/.../compat/DeviceCompatibilityHelper.kt`) for OEM family classification (Google Pixel, Samsung, Xiaomi/Redmi/POCO, OnePlus/OPPO/Realme, Motorola) and SDK capability/background-restriction guidance.

### CI/CD, Documentation & Localization
- Fixed `.github/workflows/agent-autofix.yml` to deduplicate open CI Auto-Fix issues by `(workflow, branch)` instead of per-commit SHA.
- Added `renovate.json` with grouped AndroidX/Compose, Kotlin/KSP, Gradle, and GitHub Actions rules, PR concurrency limits, and security priority.
- Updated `README.md` minimum SDK badges and requirements from Android 5.0 / API 21 to Android 8.0 / API 26 to match `build.gradle`.
- Removed Russian localization (`values-ru`, `values-ru-rBY`, `readme/README.ru.md`) while preserving all other supported languages.
- Added complete `docs/engineering/` audit, architecture, security, compatibility, testing, release, and roadmap documentation.
