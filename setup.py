import os

# Definir estructura de carpetas
dirs = [
    "app/src/main/java/com/kaely22/toolbox",
    "app/src/main/res/values",
    ".github/workflows"
]

for d in dirs:
    os.makedirs(d, exist_ok=True)

# 1. Archivo settings.gradle.kts
with open("settings.gradle.kts", "w") as f:
    f.write('''pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://api.xposed.info/") } // Para Shizuku
    }
}
rootProject.name = "Ultimate Android Toolbox"
include(":app")
''')

# 2. Archivo build.gradle.kts (raíz)
with open("build.gradle.kts", "w") as f:
    f.write('''// Top-level build file
plugins {
    id("com.android.application") version "8.2.2" apply false
    id("org.jetbrains.kotlin.android") version "1.9.22" apply false
}
''')

# 3. Archivo gradle.properties
with open("gradle.properties", "w") as f:
    f.write('''org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
android.nonTransitiveRClass=true
''')

# 4. Archivo app/build.gradle.kts
with open("app/build.gradle.kts", "w") as f:
    f.write('''plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.kaely22.toolbox"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.kaely22.toolbox"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.8"
    }
}

dependencies {
    // Core Android
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.7.0")
    implementation("androidx.activity:activity-compose:1.8.2")

    // Jetpack Compose (UI Moderna)
    implementation(platform("androidx.compose:compose-bom:2024.02.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    
    // Shizuku API
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
''')

# 5. AndroidManifest.xml con soporte para Shizuku
with open("app/src/main/AndroidManifest.xml", "w") as f:
    f.write('''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <!-- Permisos de Shizuku (siempre se solicitan en tiempo de ejecución) -->
    <uses-permission android:name="moe.shizuku.manager.permission.API" />

    <application
        android:allowBackup="true"
        android:label="Toolbox"
        android:supportsRtl="true"
        android:theme="@style/Theme.Material3.Dark.NoActionBar">
        
        <!-- Proveedor de Shizuku requerido -->
        <provider
            android:name="rikka.shizuku.ShizukuProvider"
            android:authorities="${applicationId}.shizuku"
            android:enabled="true"
            android:exported="true"
            android:multiprocess="false"
            android:permission="android.permission.INTERACT_ACROSS_USERS_FULL" />

        <activity
            android:name=".MainActivity"
            android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
''')

# 6. MainActivity.kt (UI Principal con Compose y validación de Shizuku)
with open("app/src/main/java/com/kaely22/toolbox/MainActivity.kt", "w") as f:
    f.write('''package com.kaely22.toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ToolboxHomeScreen(this)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolboxHomeScreen(activity: ComponentActivity) {
    var hasShizukuPermission by remember { mutableStateOf(false) }

    // Listener para el estado de Shizuku
    val permissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == 1) {
                hasShizukuPermission = grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
    }

    DisposableEffect(Unit) {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        onDispose {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Ultimate Android Toolbox") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Bienvenido a tu Toolbox Personal",
                style = MaterialTheme.typography.headlineSmall
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estado de Shizuku:")
                    Text(
                        text = if (Shizuku.isPreV11()) "No soportado" 
                               else if (hasShizukuPermission) "Conectado y con permisos" 
                               else "Desconectado o sin permisos",
                        color = if (hasShizukuPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = {
                            if (Shizuku.isPreV11()) return@Button
                            if (!hasShizukuPermission) {
                                Shizuku.requestPermission(1)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Solicitar Permisos de Shizuku")
                    }
                }
            }
        }
    }
}
''')

print("¡Estructura del proyecto creada con éxito!")
