# Android Toolbox

App Android personal que concentra las herramientas de sistema que normalmente necesitan root, resueltas con **Shizuku**: gestor de apps con tamaños reales, freezer, categorías, acciones de sistema, permisos y terminal.

- **Paquete**: `com.kaely22.toolbox` (no cambiarlo: rompe las actualizaciones)
- **Requisitos**: Android 8.0+ (minSdk 26) y [Shizuku](https://shizuku.rikka.app/) activo
- **Descarga**: [último release](../../releases/latest) (`Toolbox-v1.0.apk`)

---

## Qué incluye

### Gestor de apps
- Lista de apps instaladas con **tamaño real** en disco (APK + datos + caché).
- **Categorías** personalizadas y orden propio; se guardan en JSON.
- **Freezer**: congela apps en segundo plano (`pm suspend`) para que no consuman batería.
- Detalle por app: info, permisos, acciones rápidas.

### Sistema
- Acciones de sistema por Shizuku (limpiar caché, forzar parada, desinstalar, etc.).
- **Terminal** con shell privilegiado sin root.
- Pantalla de **permisos**: estado de cada permiso y atajo a los ajustes del sistema.

## Stack

| Pieza | Uso |
|---|---|
| Kotlin + Jetpack Compose | UI completa (Material 3, sin XML layouts) |
| navigation-compose | Navegación entre pantallas |
| ViewModel + StateFlow | Estado de la UI |
| Gson | Persistencia de categorías y ajustes (`ConfigManager`) |
| Shizuku 13.1.5 | Todo lo privilegiado (`ShizukuHelper`) |

minSdk 26 · compile/target SDK 34 · JDK 17 · Gradle 8.4 en CI.

## Compilar

```bash
./gradlew assembleDebug
```

Requiere JDK 17 y Android SDK 34. **No se compila en la laptop vieja** (Compose + SDK no caben): el release se arma en GitHub Actions.

## Release y firma

Cada push a `main` compila `assembleRelease`, verifica la firma con `apksigner` y publica `Toolbox-v1.0.apk` en un Release con tag `v1.0.<run_number>`.

La app se firma con la **keystore universal** del autor, leída de los secrets `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` y `ANDROID_KEY_PASSWORD`. Sin ellos el build sale sin firmar.

## Estructura

```
app/src/main/java/com/kaely22/toolbox/
├── MainActivity.kt              Entrada Compose + navegación
├── ui/
│   ├── AppManagerScreen.kt      Lista, categorías, freezer, orden, tamaños
│   ├── AppManagerViewModel.kt   Estado del gestor
│   ├── AppDetailScreen.kt       Detalle de una app
│   ├── SystemActionsScreen.kt   Acciones de sistema
│   ├── PermissionsScreen.kt     Estado de permisos
│   └── TerminalScreen.kt        Shell por Shizuku
└── utils/
    ├── ConfigManager.kt         JSON persistente (Gson)
    └── ShizukuHelper.kt         Wrapper de Shizuku y comandos
```

## Licencia

Uso personal. Sin licencia pública de redistribución.
