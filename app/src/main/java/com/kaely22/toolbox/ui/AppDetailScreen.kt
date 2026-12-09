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

    LaunchedEffect(packageName) {
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            try {
                val pkgInfo = pm.getPackageInfo(packageName, PackageManager.GET_PERMISSIONS)
                val appInfo = pkgInfo.applicationInfo
                val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
                
                // Calcular tamaños
                val apkPath = appInfo.sourceDir
                val apkSize = File(apkPath).length() / (1024 * 1024)
                val dataDir = File(appInfo.dataDir)
                var dataSize = 0L
                if (dataDir.exists()) dataDir.walkTopDown().forEach { if (it.isFile) dataSize += it.length() }
                val dataMB = dataSize / (1024 * 1024)

                val list = listOf(
                    "Nombre" to pm.getApplicationLabel(appInfo).toString(),
                    "Paquete" to packageName,
                    "Versión" to (pkgInfo.versionName ?: "Desconocida"),
                    "Código de versión" to pkgInfo.longVersionCode.toString(),
                    "Tamaño APK" to "$apkSize MB",
                    "Tamaño Datos" to "$dataMB MB",
                    "Instalada el" to dateFormat.format(Date(pkgInfo.firstInstallTime)),
                    "Actualizada el" to dateFormat.format(Date(pkgInfo.lastUpdateTime)),
                    "SDK Target" to appInfo.targetSdkVersion.toString(),
                    "Min SDK" to appInfo.minSdkVersion.toString(),
                    "Es Sistema" to if ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0) "Sí" else "No",
                    "UID" to appInfo.uid.toString(),
                    "Ruta APK" to apkPath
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
