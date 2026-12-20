# Android Toolbox

Personal Android app that bundles the system tools that normally require root, solved with **Shizuku**: app manager with real sizes, freezer, categories, system actions, permissions and terminal.

- **Package**: `com.kaely22.toolbox` (do not change it: it breaks updates)
- **Requirements**: Android 8.0+ (minSdk 26) and [Shizuku](https://shizuku.rikka.app/) running
- **Download**: [latest release](../../releases/latest) (`Toolbox-v1.0.apk`)

---

## What it includes

### App manager
- List of installed apps with their **real** size on disk (APK + data + cache).
- Custom **categories** and custom order; stored in JSON.
- **Freezer**: freezes apps in the background (`pm suspend`) so they stop consuming battery.
- Per-app detail: info, permissions, quick actions.

### System
- System actions through Shizuku (clear cache, force stop, uninstall, etc.).
- **Terminal** with a privileged shell, no root.
- **Permissions** screen: status of each permission and a shortcut to the system settings.

## Stack

| Piece | Use |
|---|---|
| Kotlin + Jetpack Compose | Full UI (Material 3, no XML layouts) |
| navigation-compose | Navigation between screens |
| ViewModel + StateFlow | UI state |
| Gson | Persistence of categories and settings (`ConfigManager`) |
| Shizuku 13.1.5 | Everything privileged (`ShizukuHelper`) |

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
├── ui/
│   ├── AppManagerScreen.kt      List, categories, freezer, order, sizes
│   ├── AppManagerViewModel.kt   Manager state
│   ├── AppDetailScreen.kt       Detail of a single app
│   ├── SystemActionsScreen.kt   System actions
│   ├── PermissionsScreen.kt     Permission status
│   └── TerminalScreen.kt        Shell through Shizuku
└── utils/
    ├── ConfigManager.kt         Persistent JSON (Gson)
    └── ShizukuHelper.kt         Shizuku wrapper and commands
```

## License

Personal use. No public redistribution license.
