# Android Toolbox

Personal Android app that bundles the system tools that normally require root, solved with **Shizuku**: app manager with real sizes, freezer, categories, system actions, permissions and terminal.

- **Package**: `com.kaely22.toolbox` (do not change it: it breaks updates)
- **Requirements**: Android 8.0+ (minSdk 26) and [Shizuku](https://shizuku.rikka.app/) running
- **Download**: [latest release](../../releases/latest) (`Toolbox-v1.0.apk`)

---

## What it includes

### App manager
- List of installed apps with their **real** size on disk (APK + data + cache).
- Custom **categories** and custom order; stored in JSON. Create, rename, delete and toggle membership from the app detail.
- Filter (all / user / system / frozen / disabled), search and sort by size or name; filter, query, sort and scroll position survive switching to Freezer.
- **Freezer**: freezes apps with `pm disable-user --user 0` so they stop consuming battery. Frozen (by Toolbox) and disabled outside Toolbox are tracked separately. Critical system packages (SystemUI, launcher, settings, phone, installers...) are protected.
- **Uninstall**: user apps are removed completely (`pm uninstall`); system apps are removed for user 0 (`pm uninstall --user 0`) and can be restored from the "Desinstaladas" filter (`pm install-existing --user 0`).
- Per-app detail: storage breakdown, actions (freeze, force-stop, export APK, clear data, uninstall, Android settings), categories, package copy and confirmation for destructive actions.
- **Inside the app detail**: runtime permissions with switches, read-only other permissions, AppOps with modes (allow/foreground/ignore/deny/default), and per-app controls: **internet firewall** (system chain, reapplied when Toolbox opens), **restrict background data**, **restrict background activity** (AppOps `RUN_ANY_IN_BACKGROUND`), **exclude from Doze** (deviceidle whitelist), plus a **HiOS-only** section on TECNO/HiOS devices with the **HiOS whitelist** (`os_whitelist_provider`) and a shortcut to HiOS **Ultra Power Save**.

### System
- System actions through Shizuku (clear cache, force stop, uninstall, etc.).
- **Terminal** with a privileged shell, no root.
- **Toolbox permissions** (Settings): status of Toolbox's own permissions (Shizuku, usage access, all files).

## Stack

| Piece | Use |
|---|---|
| Kotlin + Jetpack Compose | Full UI (Material 3, no XML layouts) |
| navigation-compose | Navigation between screens |
| StateFlow objects | UI state (`AppRepository`, `ShizukuState`, `AppPermissionsRepository`) |
| org.json | Persistence of categories, frozen apps and firewall (`Config`) |
| Shizuku 13.1.5 | Everything privileged (`Shell`) |

minSdk 26 · compile/target SDK 34 · JDK 17 · Gradle 8.4 in CI.

## Build

```bash
./gradlew assembleDebug
```

Requires JDK 17 and Android SDK 34. **It does not build on the old laptop** (Compose + SDK do not fit): the release is assembled in GitHub Actions.

## Release and signing

Every push to `main` builds `assembleRelease`, verifies the signature with `apksigner` and publishes `Toolbox-v1.0.apk` in a Release tagged `v1.0.<run_number>`.

The app is signed with the author's **universal keystore**, read from the secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`. Without them the build comes out unsigned.

## Structure

```
app/src/main/java/com/kaely22/toolbox/
├── MainActivity.kt              Compose entry + navigation
├── core/
│   ├── Shell.kt                 Shizuku shell with real timeout
│   ├── ShizukuState.kt          Shizuku binder + permission state
│   ├── Modules.kt               Module registry (Home tiles)
│   ├── Theme.kt                 Graphite + violet theme
│   └── Fmt.kt                   Size and date formatting
├── data/
│   ├── AppRepository.kt         Apps, real sizes, freezer, categories
│   ├── AppPermissionsRepository.kt  Per-app permissions and AppOps
│   └── Config.kt                JSON persistence (org.json, atomic write)
└── ui/
    ├── AppsScreen.kt            List, filters, freezer categories
    ├── AppDetailScreen.kt       Detail of a single app
    ├── SystemActionsScreen.kt   System actions
    ├── PermissionsScreen.kt     Toolbox own permissions
    ├── AppPermissionsSection.kt Permissions, AppOps, red and HiOS controls inside app detail
    ├── SettingsScreen.kt        Settings
    ├── TerminalScreen.kt        Privileged shell
    └── Common.kt                Cards, confirm dialog, cached icons
```

## License

Personal use. No public redistribution license.
