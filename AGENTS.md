# Android Toolbox

**Personal** Android app (Kael) that bundles system tools with Shizuku: app manager (real sizes, freezer, categories), system actions, terminal and permissions. Package `com.kaely22.toolbox` (do not change it: it breaks updates).

## Stack

- Kotlin + **Jetpack Compose** (Material 3, `compose-bom:2024.02.00`, `kotlinCompilerExtensionVersion = 1.5.8`). No XML layouts.
- minSdk 26 · compile/target 34 · JDK 17 · AGP as set in the root `build.gradle.kts` · Gradle 8.4 in CI.
- Navigation: `navigation-compose`. State: `object` singletons with `StateFlow` (no ViewModel).
- Persistence: JSON with **org.json** (no Gson) through `data/Config.kt`; atomic tmp+rename write.
- Shizuku 13.1.5 (`api` + `provider`) centralized in `core/Shell.kt` and `core/ShizukuState.kt`.
- No Coil: icons are loaded with `produceState` + `PackageManager.getApplicationIcon` (`ui/Common.kt: AppIcon`).

## Map

| File | Role |
|---|---|
| `MainActivity.kt` | Compose entry + NavHost (routes: home, settings, permissions, apps, app/{pkg}, sys_actions, terminal) |
| `core/Shell.kt` | `Shell.run(cmd, timeout)` through reflection on `Shizuku.newProcess`; `ShellResult(ok, out)` + `isPackage`; stdout/stderr drained on threads so the timeout actually kills hung commands |
| `core/ShizukuState.kt` | `object` with `StateFlow<Boolean> ready`, binder/permission listeners and `requestPermission()` (code 1001) |
| `core/Theme.kt` | `ToolboxTheme` graphite/violet (darkColorScheme) |
| `core/Modules.kt` | `Modules.all` registry (id, title, subtitle, icon, group, needsShizuku); groups APPS/SISTEMA/HERRAMIENTAS |
| `core/Fmt.kt` | `Fmt.size` and `Fmt.date` |
| `data/AppRepository.kt` | `object` with `StateFlow` for apps/frozen/disabled/categories/loading; `load(ctx, force)` (auto-reloads when Shizuku becomes ready), real stats, freezer vs disabled-outside-Toolbox, `setFrozenMany`, `clearData`, `isCritical`, force-stop, uninstall, export, suspend category CRUD |
| `data/Config.kt` | `ToolboxConfig` (categories + frozen + firewall) in `filesDir/config.json` |
| `data/AppPermissionsRepository.kt` | `loadPermissions` (PackageManager; runtime flag), `loadOps` (parses `cmd appops get`, excludes runtime-permission ops), `setPermission` (`pm grant/revoke`), `setOp` (`cmd appops set`) |
| `ui/Common.kt` | `ToolboxCard`, `SectionTitle`, `ConfirmDialog`, `AppIcon` (LruCache icon cache) |
| `ui/HomeScreen.kt` | Shizuku banner, tiles (RAM, free, battery, Android), modules by group |
| `ui/AppsScreen.kt` | Apps tabs (filter/query/sort/scroll state hoisted in `AppsScreen` with `rememberSaveable`, loading spinner in top bar) and Freezer (categories, LazyHorizontalGrid 2 rows, works before the full app list loads) |
| `ui/AppDetailScreen.kt` | Storage breakdown, actions (destructive ones with confirmation), categories chips, copy package, `AppPermissionsSections` and system info |
| `ui/PermissionsScreen.kt` | Toolbox own permissions: Shizuku, Usage access, All files + `hasUsageAccess()` |
| `ui/AppPermissionsSection.kt` | Embedded in app detail: runtime permissions switches, read-only other permissions, AppOps list with mode dialog, network/battery controls (firewall, background data, background activity, Doze whitelist) and HiOS section (whitelist `os_whitelist_provider` + Ultra Power Save shortcut) when `com.transsion.batterylab` exists |
| `ui/SettingsScreen.kt` · `SystemActionsScreen.kt` · `TerminalScreen.kt` | Settings · system actions · terminal |

## Build / release

- Workflow `.github/workflows/build.yml` on push to `main`/`master`: restores the keystore from secrets, `gradle assembleRelease`, verifies with `apksigner` and publishes `Toolbox-v1.0.apk` in a Release whose tag is **`v1.0.${{ github.run_number }}`** (it does not use `versionName`).
- Signing: **Kael's universal keystore** (`~/.local/share/android-keys/kael-release.p12`, alias `kael`), read from the env vars `RELEASE_STORE_FILE`/`RELEASE_STORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD`. Without the env vars, the release is built unsigned.
- Repo secrets: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- Bump `versionCode`/`versionName` in `app/build.gradle.kts` before publishing (the tag does not depend on them).
- Do not build on the Latitude E6420 (Compose + SDK do not fit): it is built in CI.

## Conventions

- Spanish in UI/commits. Code without new comments.
- No new dependencies if Compose/Shizuku/org.json already solve it.

## ROADMAP (2026-12-17)

It was fully rewritten, module by module, starting with the app manager (12-17). Any open source code works as reference (personal app, no credits).

Confirmed modules: app manager (freezer, categories, real sizes, force-stop, uninstall, export APK) · AppOps/permissions per app · battery per app (`dumpsys batterystats`) · network info · APK installer (installer intent-filter; opens that module when opening an `.apk`) · quick access (QS tiles + widget).

Discarded: backup, debloat, cleaning, screen, file browser, ADB (Shizuku already provides it), logcat.

Target architecture: `ModuleRegistry` (a single list generates Home and NavHost) · `Shell` (single Shizuku entry point, timeout and typed result) · `ShizukuState` (`StateFlow` + binder/permission listeners) · `AppRepository` (a single data pass, in-memory cache). Graphite/emerald UI, dark-first, same visual family as morphe-auto.

**Size bug (root cause)**: `StorageStatsManager` was removed because it threw `SecurityException` — the `PACKAGE_USAGE_STATS` appop was never granted (`ShizukuHelper.grantUsageStats` exists but nobody calls it). Fix: auto-grant the appop with Shizuku on startup and use `queryStatsForPackage` (which is what Settings uses); fall back to a single parsed `dumpsys diskstats`.

## STATUS (2026-12-25)

- **v1.5.1 (versionCode 10)**: permissions and AppOps moved inside app detail (separate module removed from Home); Toolbox's own permissions remain in Settings. Per-app controls in `AppPermissionsSection`: internet firewall (`ConnectivityManager` chain3 via `cmd connectivity set-package-networking-enabled`, persisted in Config and reapplied on load), restrict background data (`cmd netpolicy restrict-background-blacklist <uid>`), restrict background activity (`cmd appops set <pkg> RUN_ANY_IN_BACKGROUND ignore|allow`, checked from `cmd appops get <pkg> RUN_ANY_IN_BACKGROUND`), exclude from Doze (`cmd deviceidle whitelist +pkg|-pkg`). HiOS section (when `com.transsion.batterylab` exists): whitelist `os_whitelist_provider` toggle (HiOS background whitelist) + button that opens native Ultra Power Save (`android.settings.TRAN_POWER_SAVE`); the previous "Ultra Power Save" toggle was wrong because `os_whitelist_provider` is not the Ultra Power selected-app list (BatteryLab keeps that in `content://com.transsion.powersave.provider`, not writable via `content insert/delete` from shell).
- **v1.4.0 (versionCode 8)**: AppOps/permissions per app module. `AppPermissionsRepository`: per-app requested permissions from `PackageManager.GET_PERMISSIONS` (granted via `checkPermission`, runtime if base `protectionLevel and 0xf == PROTECTION_DANGEROUS`), grant/revoke with `pm grant`/`pm revoke`; AppOps parsed from `cmd appops get <pkg>` (strips `Uid mode:` prefix, mode before `;`, excludes runtime-permission-backed ops), set with `cmd appops set <pkg> <op> <allow|foreground|ignore|deny|default>`. New `AppPermissionsScreen` (route `perm/{pkg}`): tabs Permisos (runtime switches, others read-only) and AppOps (tap row → mode dialog), non-Shizuku banner. `PermissionsScreen` keeps Toolbox cards + searchable app picker. `AppDetailScreen` adds "Permisos y AppOps" action. Icons: new adaptive purple toolbox icon (v1.3.1, release v1.0.36).
- **v1.3.0 (versionCode 6)**: Shell fixed: Shizuku's `ShizukuRemoteProcess` does not override `waitFor(long, TimeUnit)`; default `Process.waitFor(long, Unit)` polls remote `exitValue()`, which throws `IllegalThreadStateException("process hasn't exited")` across binder as a plain RuntimeException → every shell call failed. Now the shell waits with blocking `waitFor()` in a daemon thread and `join(timeout)`; timeout calls `destroy()`. New "Desinstaladas" filter: `AppRepository.removed` (from `getInstalledPackages(MATCH_UNINSTALLED_PACKAGES)` minus installed) lists apps removed for user 0, with "Reinstalar" (`pm install-existing --user 0` + force reload); AppIcon falls back to `getApplicationInfo(pkg, MATCH_UNINSTALLED_PACKAGES)` so removed app icons still load. Uninstall behavior now: user apps → full `pm uninstall <pkg>`; system apps → `pm uninstall --user 0 <pkg>` (recoverable in Desinstaladas); critical packages cannot be uninstalled either (repository guard + UI toast). Updated confirm texts.
- **v1.2.0 app manager polish (versionCode 4)**: Shell timeout actually works (readers on threads, `destroyForcibly`); freezer distinguishes Toolbox-frozen (`pm disable-user --user 0` / `pm enable --user 0`) from disabled-outside-Toolbox (`disabled` flow, shown as "Deshabilitada"), adding `lock` icon and "Habilitar app" with confirm; critical packages blocked (SystemUI, launcher resolved via HOME intent, settings, phone, installers, bluetooth, networkstack, own package); confirmations for clear data/uninstall; batch freeze-all uses one shell call; clear data reloads stats; auto-reload when Shizuku becomes ready (`loadedWithShizuku`); filter Congeladas/Deshabilitadas; query/filter/sort/scroll survive tab switch; spinner while refreshing; Freezer renders from config before apps finish loading; icon LruCache; detail shows categories chips + copy package; purple theme (graphite #0C0A12 + violet #9D7BFF).
- **v1.1.0 rewrite (versionCode 3)** — release `v1.0.29`. New core (`core/`), `AppRepository` with real sizes (StorageStatsManager + auto-grant `appops set <pkg> GET_USAGE_STATS allow`; fallback to a single `dumpsys diskstats`), observable `ShizukuState`, graphite/emerald theme, Config with org.json, Gson/Coil/ViewModels/setup.py removed.
- App manager finished: compact list with search/filters/order, direct and menu freeze, Freezer with categories, detail with breakdown and actions (freeze, force-stop, export APK with splits, clear data, Android settings, uninstall: full for user apps / user 0 for system apps with restore in "Desinstaladas").
- Permissions: `StorageStats.getExternalCacheBytes` is the only external value the API exposes (there is no `externalDataBytes`).
- Next: battery per app · network info · APK installer (intent-filter) · QS tiles + widget.

## HISTORY

- Migrated from the public keystore (`release.keystore` with `password123`, alias `toolbox`) to the universal key; the file was removed from the repo and added to `.gitignore`.
- Release `v1.0.24` signed with the universal key and installed via ADB on the TECNO KN3. The installation required uninstalling the old build (different signature) → **the local category configuration was lost**.
