package com.kaely22.toolbox.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.core.Fmt
import com.kaely22.toolbox.core.Shell
import com.kaely22.toolbox.data.AppEntry
import com.kaely22.toolbox.data.AppRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppDetailScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apps by AppRepository.apps.collectAsState()
    val frozen by AppRepository.frozen.collectAsState()
    val loading by AppRepository.loading.collectAsState()
    val entry = apps.find { it.packageName == packageName }

    LaunchedEffect(packageName) { AppRepository.load(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Detalle") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        if (entry == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                if (loading) CircularProgressIndicator() else Text("App no encontrada")
            }
            return@Scaffold
        }
        val isFrozen = entry.packageName in frozen
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AppHeader(entry)
            StorageSection(entry)
            ActionGrid(
                entry = entry,
                isFrozen = isFrozen,
                onToggleFreeze = {
                    scope.launch {
                        val res = AppRepository.setFrozen(context, entry.packageName, !isFrozen)
                        Toast.makeText(
                            context,
                            if (res.ok) (if (isFrozen) "Descongelada" else "Congelada") else res.out.take(80),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                },
                onForceStop = {
                    scope.launch {
                        val res = AppRepository.forceStop(entry.packageName)
                        Toast.makeText(context, if (res.ok) "Cerrada" else res.out.take(80), Toast.LENGTH_SHORT).show()
                    }
                },
                onExport = {
                    scope.launch {
                        val msg = AppRepository.exportApk(context, entry.packageName)
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onClearData = {
                    scope.launch {
                        val res = Shell.run("pm clear ${entry.packageName}")
                        Toast.makeText(context, if (res.ok) "Datos limpios" else res.out.take(80), Toast.LENGTH_SHORT).show()
                    }
                },
                onUninstall = {
                    scope.launch {
                        val res = AppRepository.uninstallUser(context, entry.packageName)
                        if (res.ok) {
                            Toast.makeText(context, "Desinstalada", Toast.LENGTH_SHORT).show()
                            onBack()
                        } else {
                            Toast.makeText(context, res.out.take(80), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onOpenSettings = {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    intent.data = Uri.parse("package:${entry.packageName}")
                    context.startActivity(intent)
                }
            )
            InfoSection(entry)
        }
    }
}

@Composable
private fun AppHeader(app: AppEntry) {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(app.packageName, 56.dp)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(app.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "v${app.versionName.ifEmpty { "?" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun StorageSection(app: AppEntry) {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Almacenamiento", fontWeight = FontWeight.Bold)
            StatRow("APK", Fmt.size(app.apkBytes))
            StatRow("Datos", Fmt.size(app.dataBytes))
            StatRow("Caché", Fmt.size(app.cacheBytes))
            StatRow("Externos", Fmt.size(app.extBytes))
            androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            StatRow("Total", Fmt.size(app.totalBytes), bold = true)
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun ActionGrid(
    entry: AppEntry,
    isFrozen: Boolean,
    onToggleFreeze: () -> Unit,
    onForceStop: () -> Unit,
    onExport: () -> Unit,
    onClearData: () -> Unit,
    onUninstall: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                label = if (isFrozen) "Descongelar" else "Congelar",
                icon = Icons.Filled.AcUnit,
                modifier = Modifier.weight(1f),
                onClick = onToggleFreeze
            )
            ActionButton(
                label = "Forzar cierre",
                icon = Icons.Filled.Close,
                modifier = Modifier.weight(1f),
                onClick = onForceStop
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                label = "Exportar APK",
                icon = Icons.Filled.FileDownload,
                modifier = Modifier.weight(1f),
                onClick = onExport
            )
            ActionButton(
                label = "Limpiar datos",
                icon = Icons.Filled.CleaningServices,
                modifier = Modifier.weight(1f),
                onClick = onClearData
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionButton(
                label = "Ajustes Android",
                icon = Icons.Filled.Settings,
                modifier = Modifier.weight(1f),
                onClick = onOpenSettings
            )
            ActionButton(
                label = "Desinstalar",
                icon = Icons.Filled.Delete,
                modifier = Modifier.weight(1f),
                danger = true,
                onClick = onUninstall
            )
        }
    }
}

@Composable
private fun ActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val container = if (danger) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant
    val content = if (danger) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun InfoSection(app: AppEntry) {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sistema", fontWeight = FontWeight.Bold)
            }
            StatRow("Tipo", if (app.isSystem) "Sistema" else "Usuario")
            StatRow("UID", app.uid.toString())
            StatRow("SDK objetivo", app.targetSdk.toString())
            StatRow("Instalada", Fmt.date(app.installedAt))
            StatRow("Actualizada", Fmt.date(app.updatedAt))
            StatRow("Ruta APK", app.apkPath)
        }
    }
}
