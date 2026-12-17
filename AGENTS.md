# Android Toolbox

App Android **personal** (Kael) que concentra herramientas de sistema con Shizuku: gestor de apps (tamaños reales, freezer, categorías), acciones de sistema, terminal y permisos. Paquete `com.kaely22.toolbox` (no cambiarlo: rompe actualizaciones).

## Stack

- Kotlin + **Jetpack Compose** (Material 3, `compose-bom:2024.02.00`, `kotlinCompilerExtensionVersion = 1.5.8`). Nada de XML layouts.
- minSdk 26 · compile/target 34 · JDK 17 · AGP según `build.gradle.kts` raíz · Gradle 8.4 en CI.
- Navegación: `navigation-compose`. Estado: objetos `object` con `StateFlow` (sin ViewModel).
- Persistencia: JSON con **org.json** (sin Gson) vía `data/Config.kt`; escritura atómica tmp+rename.
- Shizuku 13.1.5 (`api` + `provider`) centralizado en `core/Shell.kt` y `core/ShizukuState.kt`.
- Sin Coil: los iconos se cargan con `produceState` + `PackageManager.getApplicationIcon` (`ui/Common.kt: AppIcon`).

## Mapa

| Archivo | Rol |
|---|---|
| `MainActivity.kt` | Entrada Compose + NavHost (rutas: home, settings, permissions, apps, app/{pkg}, sys_actions, terminal) |
| `core/Shell.kt` | `Shell.run(cmd, timeout)` por reflection `Shizuku.newProcess`; `ShellResult(ok, out)` + `isPackage` |
| `core/ShizukuState.kt` | `object` con `StateFlow<Boolean> ready`, listeners binder/permiso y `requestPermission()` (code 1001) |
| `core/Theme.kt` | `ToolboxTheme` grafito/esmeralda (darkColorScheme) |
| `core/Modules.kt` | Registro `Modules.all` (id, título, subtítulo, icono, grupo, needsShizuku); grupos APPS/SISTEMA/HERRAMIENTAS |
| `core/Fmt.kt` | `Fmt.size` y `Fmt.date` |
| `data/AppRepository.kt` | `object` con `StateFlow` apps/frozen/categories/loading; `load(ctx, force)`, stats reales, freezer, force-stop, uninstall, export, CRUD categorías |
| `data/Config.kt` | `ToolboxConfig` (categorías + frozen) en `filesDir/config.json` |
| `ui/Common.kt` | `ToolboxCard`, `SectionTitle`, `AppIcon` |
| `ui/HomeScreen.kt` | Banner Shizuku, tiles (RAM, libre, batería, Android), módulos por grupo |
| `ui/AppsScreen.kt` | Tabs Apps (búsqueda, filtro, orden, fila compacta con congelar y menú) y Freezer (categorías, LazyHorizontalGrid 2 filas) |
| `ui/AppDetailScreen.kt` | Desglose de almacenamiento, acciones e info del sistema |
| `ui/PermissionsScreen.kt` | Shizuku, Acceso de uso, Todos los archivos + `hasUsageAccess()` |
| `ui/SettingsScreen.kt` · `SystemActionsScreen.kt` · `TerminalScreen.kt` | Ajustes · acciones de sistema · terminal |

## Build / release

- Workflow `.github/workflows/build.yml` en push a `main`/`master`: restaura la keystore desde secrets, `gradle assembleRelease`, verifica con `apksigner` y publica `Toolbox-v1.0.apk` en un Release cuyo tag es **`v1.0.${{ github.run_number }}`** (no usa `versionName`).
- Firma: **keystore universal de Kael** (`~/.local/share/android-keys/kael-release.p12`, alias `kael`), leída de env `RELEASE_STORE_FILE`/`RELEASE_STORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD`. Sin env, el release se compila sin firmar.
- Secrets del repo: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- Subir `versionCode`/`versionName` en `app/build.gradle.kts` antes de publicar (el tag no depende de ellos).
- No compilar en la Latitude E6420 (Compose + SDK no caben): se compila en CI.

## Convenciones

- Español en UI/commits. Código sin comentarios nuevos.
- Sin dependencias nuevas si Compose/Shizuku/org.json ya resuelven.

## ROADMAP (2026-12-17)

Se reescribió completo, módulo por módulo, empezando por el gestor de apps (12-17). Cualquier código open source sirve como referencia (app personal, sin créditos).

Módulos confirmados: gestor de apps (freezer, categorías, tamaños reales, force-stop, desinstalar, exportar APK) · AppOps/permisos por app · batería por app (`dumpsys batterystats`) · info de red · instalador de APK (intent-filter de instalador; abre ese módulo al abrir un `.apk`) · acceso rápido (QS tiles + widget).

Descartados: backup, debloat, limpieza, pantalla, navegador de archivos, ADB (Shizuku ya lo da), logcat.

Arquitectura objetivo: `ModuleRegistry` (una lista genera Home y NavHost) · `Shell` (único punto de Shizuku, timeout y resultado tipado) · `ShizukuState` (`StateFlow` + listeners binder/permiso) · `AppRepository` (un solo pase de datos, caché en memoria). UI grafito/esmeralda, dark-first, misma familia visual que morphe-auto.

**Bug de tamaños (causa raíz)**: `StorageStatsManager` se quitó porque lanzaba `SecurityException` — el appop `PACKAGE_USAGE_STATS` nunca se concedía (`ShizukuHelper.grantUsageStats` existe pero nadie lo llama). Solución: auto-conceder el appop con Shizuku al arrancar y usar `queryStatsForPackage` (es lo que usa Ajustes); fallback a un solo `dumpsys diskstats` parseado.

## ESTADO (2026-12-17)

- **Reescritura v1.1.0 (versionCode 3)** — release `v1.0.29`. Núcleo nuevo (`core/`), `AppRepository` con tamaños reales (StorageStatsManager + auto-grant `appops set <pkg> GET_USAGE_STATS allow`; fallback un solo `dumpsys diskstats`), `ShizukuState` observable, tema grafito/esmeralda, Config con org.json, eliminados Gson/Coil/ViewModels/setup.py.
- Gestor de apps terminado: lista compacta con búsqueda/filtros/orden, congelar directo y por menú, Freezer con categorías, detalle con desglose y acciones (congelar, force-stop, exportar APK con splits, limpiar datos, ajustes Android, desinstalar user 0).
- Permisos: `StorageStats.getExternalCacheBytes` es lo único externo que expone la API (no hay `externalDataBytes`).
- Siguiente: AppOps/permisos por app · batería por app · info de red · instalador APK (intent-filter) · QS tiles + widget.

## HISTORIAL

- Migrado de la keystore pública (`release.keystore` con `password123`, alias `toolbox`) a la llave universal; el archivo se eliminó del repo y quedó en `.gitignore`.
- Release `v1.0.24` firmado con la llave universal e instalado por ADB en el TECNO KN3. La instalación exigió desinstalar la build vieja (firma distinta) → **se perdió la configuración local de categorías**.
