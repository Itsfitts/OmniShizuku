# Module Catalog

| Gradle Module | Directory | Purpose | Key Classes | Tests |
| --- | --- | --- | --- | --- |
| `:manager` | `manager/` | Main Android application, Compose UI, privilege managers, plugin stores, diagnostics | `HomeActivity`, `DetailHost`, `AdbModuleManager`, `ModuleWebViewActivity`, `ModuleJsBridge`, `ShizukuShell`, `BackupRestoreUtil`, `LogRedactor`, `DeviceCompatibilityHelper` | 57 unit test files, 6 `androidTest` files |
| `:common` | `common/` | Shared OS and environment utilities | `EnvironmentUtils`, `OsUtils` | `EnvironmentUtilsTest`, `OsUtilsTest` |
| `:database` | `database/` | Room persistence for activity logs, app context, and privileged capture helper | `ActivityLogDao`, `AppContextManager`, `ShizukuProcessUtils` (`ShizukuPlusAPI.executeShell`) | `ActivityLogDaoTest`, `AppContextManagerTest` |
| `:server` | `server/` | Shizuku privileged server process, dual-compat auth, core Plus endpoints & config | `ShizukuService`, `ServerConstants`, `ShizukuConfigManager` | `ShizukuConfigManagerTest`, `ServerConstantsAndPlusCompatTest` |
| `:starter` | `starter/` | Native/Java server starter binary | `Starter` | Verified via `:starter:assembleDebug` |
| `:shell` | `shell/` | `rish` terminal wrapper | `Shell` | Verified via `:shell:assembleDebug` |
| `:stub` | `stub/` | Stealth / stub APK generator support | `Stub` | Verified via `:stub:assembleDebug` |
| `:nightdog` | `nightdog/` | Background service watchdog & recovery | `NightDogCoordinator` | `NightDogCoordinatorTest` |
| `:tasker` | `tasker/` | Tasker & MacroDroid plugin contract | `PluginContract` | `PluginContractTest` |
| `:app-process` | `app-process/` | Native `app_process` launcher helper | Java/JNI sources | Compiled with NDK `29.0.14206865` |
| `:api` (vendored) | `api/` | Vendored `RikkaApps/Shizuku-API` + merged `thejaustin/ShizukuPlus-API` (`13.2.0-plus`) + OmniShizuku hardening (`:aidl`, `:rish`, `:shared`, `:api`, `:provider`, `:server-shared`) | `Shizuku`, `ShizukuPlusAPI`, `ShizukuProvider` | `UserServiceManagerTest`, `porsh` & `sdk-extras` tests |
