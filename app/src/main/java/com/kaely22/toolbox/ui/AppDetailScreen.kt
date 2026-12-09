package com.kaely22.toolbox.ui

import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.utils.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var details by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    // Función para formatear bytes a texto legible
    fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.1f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    LaunchedEffect(packageName) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            try {
                val pkgInfo = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                val appInfo = pkgInfo.applicationInfo
                val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                
                // Tamaño del APK
                val apkSize = java.io.File(appInfo.sourceDir).length()
                
                // Usar Shizuku para calcular el tamaño real de Datos y Caché
                val dataDir = "/data/user/0/$packageName"
                val cacheDir = "$dataDir/cache"
                
                val dataResult = ShizukuHelper.executeCommand("du -sb $dataDir 2>/dev/null")
                val cacheResult = ShizukuHelper.executeCommand("du -sb $cacheDir 2>/dev/null")
                
                // Parsear la salida de du (ej: "1048576\t/data/user/0/com.ejemplo")
                val dataSize = dataResult.split("\t").firstOrNull()?.trim()?.toLongOrNull() ?: 0L
                val cacheSize = cacheResult.split("\t").firstOrNull()?.trim()?.toLongOrNull() ?: 0L
                val totalSize = apkSize + dataSize

                val list = listOf(
                    "Nombre" to pm.getApplicationLabel(appInfo).toString(),
                    "Paquete" to packageName,
                    "Versión" to (pkgInfo.versionName ?: "Desconocida"),
                    "Código de versión" to pkgInfo.longVersionCode.toString(),
                    "Tamaño APK" to formatSize(apkSize),
                    "Tamaño Datos" to formatSize(dataSize),
                    "Tamaño Caché" to formatSize(cacheSize),
                    "Tamaño Total" to formatSize(totalSize),
                    "Instalada el" to dateFormat.format(Date(pkgInfo.firstInstallTime)),
                    "Actualizada el" to dateFormat.format(Date(pkgInfo.lastUpdateTime)),
                    "SDK Target" to appInfo.targetSdkVersion.toString(),
                    "Min SDK" to appInfo.minSdkVersion.toString(),
                    "Es Sistema" to if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) "Sí" else "No",
                    "UID" to appInfo.uid.toString(),
                    "Ruta APK" to appInfo.sourceDir
                )
                details = list
            } catch (e: Exception) {
                details = listOf("Error" to "No se pudo cargar la info: ${e.message}")
            }
            isLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalles de la App") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                details.forEach { (label, value) ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(value, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
