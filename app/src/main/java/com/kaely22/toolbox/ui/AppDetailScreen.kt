package com.kaely22.toolbox.ui

import android.app.usage.StorageStatsManager
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.storage.StorageManager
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var isLoading by remember { mutableStateOf(true) }
    var details by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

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
                
                var apkSize = 0L
                var dataSize = 0L
                var cacheSize = 0L
                var totalSize = 0L
                var usedFallback = false

                try {
                    val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
                    val uuid = StorageManager.UUID_DEFAULT
                    val stats = storageStatsManager.queryStatsForPackage(uuid, packageName, android.os.Process.myUserHandle())
                    
                    apkSize = stats.appBytes
                    dataSize = stats.dataBytes
                    cacheSize = stats.cacheBytes
                    totalSize = apkSize + dataSize + cacheSize + stats.externalDataBytes + stats.externalCacheBytes
                } catch (e: Exception) {
                    // Fallback a Dumpsys
                    usedFallback = true
                    val dumpsysStats = ShizukuHelper.getAppStatsFromDumpsys(packageName)
                    apkSize = dumpsysStats["app"] ?: 0L
                    dataSize = dumpsysStats["data"] ?: 0L
                    cacheSize = dumpsysStats["cache"] ?: 0L
                    totalSize = dumpsysStats["total"] ?: 0L
                }

                // Si dumpsys también falló, usamos el tamaño del archivo APK físico
                if (apkSize == 0L) apkSize = File(appInfo.sourceDir).length()

                val list = listOf(
                    "Nombre" to pm.getApplicationLabel(appInfo).toString(),
                    "Paquete" to packageName,
                    "Versión" to (pkgInfo.versionName ?: "Desconocida"),
                    "Código de versión" to pkgInfo.longVersionCode.toString(),
                    "--- ALMACENAMIENTO ---" to "---",
                    "Tamaño APK" to formatSize(apkSize),
                    "Datos Internos" to formatSize(dataSize),
                    "Caché Interna" to formatSize(cacheSize),
                    "Tamaño Total (con Ext)" to formatSize(totalSize),
                    "Método de lectura" to if (usedFallback) "Shizuku (dumpsys)" else "API Android",
                    "--- INFORMACIÓN DEL SISTEMA ---" to "---",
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
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                details.forEach { (label, value) ->
                    if (label.startsWith("---")) {
                        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                    } else {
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
}
