# OmniShizuku Architecture

## 1. High-Level System Architecture

OmniShizuku is a multi-module Android privilege-management and device-utility platform built on **Java 21**, **Kotlin 2.4**, and **Jetpack Compose Material 3 Expressive**.

```text
+-------------------------------------------------------------------+
| :manager (com.krishna.omnishizuku)                                |
|  - Compose UI: Home, Modules, Labs, System/Comput, Settings       |
|  - Privilege Backends: Shizuku Binder, Root (libsu), Wireless ADB,|
|    Dhizuku Device Owner                                           |
|  - Plugin Engines: AdbModuleManager, ModuleWebViewActivity,       |
|    LabPluginManager, DolphyScreen, BackupRestoreUtil              |
+-------------------------------+-----------------------------------+
                                | Binder / AIDL / AppProcess / Room
       +------------------------+------------------------+
       v                        v                        v
+--------------+      +-----------------------+      +------------------+
| :server      |      | :api (vendored:       |      | :database (Room) |
| ShizukuService      | :aidl, :shared, :rish,|      | ActivityLogDao   |
| + core Plus  |      | :provider dual-compat,|      | AppContextMgr    |
| & ConfigMgr  |      | :server-shared,       |      | ShizukuProcess   |
+--------------+      | ShizukuPlusAPI)       |      +------------------+
                      +-----------------------+
       ^
       | Watchdog / Automation / Stubs
+------+-------+----------------+----------------+-----------------+
| :nightdog    | :tasker        | :starter       | :shell / :stub  |
| Watchdog     | Tasker/Macro   | Native/Java    | rish & stealth  |
+--------------+----------------+----------------+-----------------+
```

## 2. Privilege & Execution Paths

1. **Shizuku Binder (`moe.shizuku.server.IShizukuService` + `ShizukuPlusAPI`):** Primary unprivileged-to-shell bridge using vendored `ShizukuPlus-API` (`13.2.0-plus`, `784e2935`) merged into `api/` (`14.5.0-plus`). `ShizukuShell.kt` (`runShellResult`, `runShellCommand`, `newShellProcess` — reflection removed) and `ShizukuProcessUtils.kt` delegate to `ShizukuPlusAPI.executeShell` (15s timeout / bounded capture), alongside `PrivilegedFilesService.kt` (`IPrivilegedFiles`, 30s timeout).
   - **Extended AIDL & callbacks:** `IShizukuService` exposes Plus methods `= 107..130` (core feature/setting/log/elevate/bridge handlers active; 17 `I*Plus` sub-service getters permission-checked `null` stubs), and `IShizukuApplication` adds `dispatchLog` (`= 3`) and `dispatchSentryEvent` (`= 4`).
   - **Custom binder transactions (`ServerConstants`):** `10001` (`getApplications`), `10002` (`isCustomApiEnabled`), `10003` (`getDhizukuBinder`), `10004` (`getServerPatchVersion`), and relocated NightDog codes `10102` (`setNightDogEnabled`) / `10103` (`getNightDogEnabled`).
   - **Dual compatibility:** `ShizukuProvider`, `ShizukuManagerProvider`, `AuthorizationManager`, `BinderSender`, `ShizukuConfigManager`, and `ShizukuService` accept both `moe.shizuku.*` and `af.shizuku.plus.*` permissions/`V3_SUPPORT` metadata, all three `BinderContainer` variants (`moe.shizuku.api`, `af.shizuku.api`, `rikka.shizuku`), and raw `"binder"` extras.
2. **Wireless ADB & Pairing (`AdbPairingStateMachine`, `AdbStartStateMachine`, `MultiDeviceShizukuManager`):** Uses mDNS discovery + TLS pairing on Android 11+ (API 30+), or TCP/5555 fallback.
3. **Root (`com.topjohnwu.superuser.Shell`):** Optional root shell fallback for Private DNS, module actions, and companion app management.
4. **Dhizuku (`DhizukuService.kt`):** Device/Profile Owner `DevicePolicyManager` bridge for `enableAdb`, `getAdbPort`, `bindAdbTcp` (ports `1024..65535`), and bounded `runCommand` (15s timeout).

## 3. Navigation & UI Structure

- **`HomeActivity.kt`**: Hosts the 5-tab navigation (`Home`, `Modules`, `Labs`, `System/Comput`, `Settings`) with `ExpressiveFloatingNavigationBar` / `RefreshedNavigationBar`, `UniversalSearchSheet`, `CustomizeNavBarSheet`, and `DetailHost.kt` for sub-screens (`Detail` enum).
- **Theme**: `ShizukuExpressiveTheme` (`ui/theme/Theme.kt`, `ui/compose/`).
