# Android Toolbox

App Android **personal** (Kael) que concentra herramientas de sistema con Shizuku: gestor de apps (tamaños reales, freezer, categorías), acciones de sistema, terminal y permisos. Paquete `com.kaely22.toolbox` (no cambiarlo: rompe actualizaciones).

## Stack

- Kotlin + **Jetpack Compose** (Material 3, `compose-bom:2024.02.00`, `kotlinCompilerExtensionVersion = 1.5.8`). Nada de XML layouts.
- minSdk 26 · compile/target 34 · JDK 17 · AGP según `build.gradle.kts` raíz · Gradle 8.4 en CI.
- Navegación: `navigation-compose`. Estado: `ViewModel` + `StateFlow`.
- Persistencia: JSON con Gson vía `utils/ConfigManager.kt` (categorías, ajustes).
- Shizuku 13.1.5 (`api` + `provider`) para todo lo privilegiado (`utils/ShizukuHelper.kt`).

## Mapa

| Archivo | Rol |
|---|---|
| `MainActivity.kt` | Entrada Compose + navegación |
| `ui/AppManagerScreen.kt` · `AppManagerViewModel.kt` | Lista de apps, categorías, freezer, orden, tamaños |
| `ui/AppDetailScreen.kt` | Detalle de una app (info, acciones) |
| `ui/SystemActionsScreen.kt` | Acciones de sistema |
| `ui/PermissionsScreen.kt` | Estado de permisos + acceso a ajustes |
| `ui/TerminalScreen.kt` | Shell por Shizuku |
| `utils/ConfigManager.kt` | JSON persistente (Gson) |
| `utils/ShizukuHelper.kt` | Wrapper de Shizuku y comandos |

## Build / release

- Workflow `.github/workflows/build.yml` en push a `main`/`master`: restaura la keystore desde secrets, `gradle assembleRelease`, verifica con `apksigner` y publica `Toolbox-v1.0.apk` en un Release cuyo tag es **`v1.0.${{ github.run_number }}`** (no usa `versionName`).
- Firma: **keystore universal de Kael** (`~/.local/share/android-keys/kael-release.p12`, alias `kael`), leída de env `RELEASE_STORE_FILE`/`RELEASE_STORE_PASSWORD`/`RELEASE_KEY_ALIAS`/`RELEASE_KEY_PASSWORD`. Sin env, el release se compila sin firmar.
- Secrets del repo: `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
- Subir `versionCode`/`versionName` en `app/build.gradle.kts` antes de publicar (el tag no depende de ellos).
- No compilar en la Latitude E6420 (Compose + SDK no caben): se compila en CI.

## Convenciones

- Español en UI/commits. Código sin comentarios nuevos.
- Sin dependencias nuevas si Compose/Gson/Shizuku ya resuelven.

## ROADMAP (2026-12-17)

El código actual es **borrador**: se reescribe completo, módulo por módulo, empezando por el gestor de apps. Cualquier código open source sirve como referencia (app personal, sin créditos).

Módulos confirmados: gestor de apps (freezer, categorías, tamaños reales, force-stop, desinstalar, exportar APK) · AppOps/permisos por app · batería por app (`dumpsys batterystats`) · info de red · instalador de APK (intent-filter de instalador; abre ese módulo al abrir un `.apk`) · acceso rápido (QS tiles + widget).

Descartados: backup, debloat, limpieza, pantalla, navegador de archivos, ADB (Shizuku ya lo da), logcat.

Arquitectura objetivo: `ModuleRegistry` (una lista genera Home y NavHost) · `Shell` (único punto de Shizuku, timeout y resultado tipado) · `ShizukuState` (`StateFlow` + listeners binder/permiso) · `AppRepository` (un solo pase de datos, caché en memoria). UI grafito/esmeralda, dark-first, misma familia visual que morphe-auto.

**Bug de tamaños (causa raíz)**: `StorageStatsManager` se quitó porque lanzaba `SecurityException` — el appop `PACKAGE_USAGE_STATS` nunca se concedía (`ShizukuHelper.grantUsageStats` existe pero nadie lo llama). Solución: auto-conceder el appop con Shizuku al arrancar y usar `queryStatsForPackage` (es lo que usa Ajustes); fallback a un solo `dumpsys diskstats` parseado.

## ESTADO (2026-12-15)

- Migrado de la keystore pública (`release.keystore` con `password123`, alias `toolbox`) a la llave universal; el archivo se eliminó del repo y quedó en `.gitignore`.
- Release `v1.0.24` firmado con la llave universal e instalado por ADB en el TECNO KN3. La instalación exigió desinstalar la build vieja (firma distinta) → **se perdió la configuración local de categorías**.
