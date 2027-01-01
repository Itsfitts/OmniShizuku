# Feature Implementation Status

Classification legend:
- **Fully implemented and tested**: Implemented in code + verified by automated unit/instrumentation tests.
- **Implemented but not fully tested**: Implemented in code; unit tests partial or requires real device/emulator validation.
- **Partially implemented**: Core logic exists, but missing edge-case handling, UI wiring, or device verification.
- **UI only**: Screen/control exists without complete backend execution.
- **Broken**: Known failure or regression.
- **Planned but not implemented**: Documented/requested but not present.

| Feature | Status | Primary Source Files | Notes |
| --- | --- | --- | --- |
| Shizuku Binder & Shell Execution | Implemented but not fully tested | `utils/ShizukuShell.kt`, `database/.../ShizukuProcessUtils.kt`, `files/PrivilegedFilesService.kt`, `service/DaemonLifecycleMachine.kt` | Migrated to `ShizukuPlusAPI.executeShell` (reflection removed, bounded capture & timeouts); `FailedProcess` stub & detached process support in `:server-shared`; live Binder requires device/emulator |
| ShizukuPlus-API Client Wrapper & AIDL Surface | Implemented but not fully tested | `api/api/.../ShizukuPlusAPI.java`, `api/api/.../Shizuku.java`, `api/aidl/.../IShizukuService.aidl`, `api/aidl/.../ITaskManagerPlus.aidl` | Merged from `thejaustin/ShizukuPlus-API` (`13.2.0-plus`, `784e2935`) with timeout/bounded-capture overloads, `OnLogListener`/`OnSentryEventListener`, `isCustomApiEnabled()`, `Dhizuku.getBinder()`; CI Gradle build & device validation pending |
| Dual Shizuku / Shizuku+ Client & Provider Compatibility | Implemented but not fully tested | `api/provider/.../ShizukuProvider.java`, `manager/.../ShizukuManagerProvider.kt`, `manager/.../AuthorizationManager.kt`, `server/.../BinderSender.kt`, `server/.../ShizukuConfigManager.java` | Supports `moe.shizuku.*`, `af.shizuku.plus.*`, all 3 `BinderContainer` variants, and raw `"binder"` extra; live multi-client device test pending |
| Shizuku+ Core Server Endpoints & Event Logging | Implemented but not fully tested | `server/.../ServerConstants.java`, `server/.../ShizukuService.java`, `server/src/test/.../ServerConstantsAndPlusCompatTest.java` | Tx `10002`–`10004`, relocated NightDog `10102`–`10103`, feature/setting/log/elevate/bridge methods, `dispatchLog`/`dispatchSentryEvent`; CI JUnit & live device validation pending |
| Shizuku+ Extended Sub-Services (17 `I*Plus` Binders) | Partially implemented | `api/aidl/src/main/aidl/af/shizuku/server/*.aidl`, `api/api/.../ShizukuPlusAPI.java`, `server/.../ShizukuService.java` | All 18 AIDLs (incl. `IAIAutomationBridge`) and client wrappers are complete; server getters enforce calling permission and return `null` stubs until individually implemented |
| Server-Shared & Rish Reliability Hardening | Implemented but not fully tested | `api/server-shared/.../Service.java`, `ClientManager.java`, `ClientRecord.java`, `UserServiceManager.java`, `UserServiceRecord.java`, `api/rish/` | `Android17Compat`, Cached Apps Freezer temp-whitelist & backoff retries, Android 14 consent-race backoff, `CopyOnWriteArrayList`, leak/CME fixes, safe `code == 17` compat, POSIX signal exit codes; CI & device validation pending |
| Wireless ADB Pairing & Start | Implemented but not fully tested | `adb/AdbPairingStateMachine.kt`, `start/AdbStartStateMachine.kt` | State machines unit tested; mDNS/TLS requires Android 11+ device |
| Dhizuku Device Owner Bridge | Implemented but not fully tested | `dhizuku/DhizukuService.kt` | Bounded 15s timeout & port range check added; requires Device Owner |
| ADB / Magisk / KernelSU ZIP Modules | Implemented but not fully tested | `module/AdbModuleManager.kt`, `module/update/ModuleInstaller.kt` | Zip-bomb caps, canonical path checks, antivirus scan; script execution requires device |
| Module WebUI & JS Bridge | Implemented but not fully tested | `module/ModuleWebViewActivity.kt`, `module/ModuleJsBridge.kt`, `module/ModuleWebUi.kt` | `https://module.local` origin check + per-command approval dialog; runtime WebView tests needed |
| Labs & Companion Plugin Store | Implemented but not fully tested | `feature/plugin/LabPluginManager.kt`, `feature/plugin/LabsPluginStoreCatalog.kt` | Catalog + antivirus scan + installer; external repo network calls |
| Private DNS Controller | Implemented but not fully tested | `dns/PrivateDnsManager.kt`, `utils/DnsHostnameValidator.kt` | Hostname validation & unit tests pass; system setting write needs device |
| Universal Debloater & App Freezer | Implemented but not fully tested | `debloater/`, `freeze/`, `utils/PackageNameValidator.kt` | Package validation tested; `pm` commands require Shizuku/Root |
| ShizuWall Firewall & Tracker Scan | Implemented but not fully tested | `shizuwall/` | Unit tests pass; `connectivity`/`appops` enforcement requires device |
| Backup & Restore | Implemented but not fully tested (UI) / Tested (logic) | `utils/BackupRestoreUtil.kt`, `settings/SettingsScreen.kt`, `BackupRestoreUtilTest.kt` | `inspectBackup()` preview dialog wired in `SettingsScreen.kt`; Zip-bomb/path/rollback unit-tested |
| Sensitive Log Redaction & Bug Reports | Fully implemented and tested (logic) | `utils/LogRedactor.kt`, `utils/LogShare.kt`, `utils/BugsinkReporter.kt` | Token/DSN/PSK/email/serial redaction unit-tested |
| OEM & Android Compatibility Diagnostics | Fully implemented and tested (logic) | `compat/DeviceCompatibilityHelper.kt`, `home/HomeDiagnostics.kt` | OEM classification & SDK capability unit-tested |
| Quick Settings Tiles (Native `TileService`) | Implemented but not fully tested | `dns/PrivateDnsTileService.kt`, `tile/SettingsPrivacyTileService.kt` | Native `TileService` classes exist; ADB module WebUI in PR #286 is separate (WebUI dashboard, not native `TileService`) |
| Wallpaper Studio & Labs | Implemented but not fully tested | `wallpaper/` | Unit tests pass (`WallpaperUnitTests`); UI needs device |
| Tasker / MacroDroid Integration | Implemented but not fully tested | `tasker/` | `PluginContractTest` passes; live Tasker host needed |
| Built-in Privacy Dashboard Screen | Implemented but not fully tested | `settings/SecuritySettingsScreen.kt`, `utils/FirebaseTelemetry.kt`, `utils/LogRedactor.kt` | Privacy & Telemetry Dashboard + OEM Compatibility wired in `SecuritySettingsScreen.kt`; live UI requires device |
