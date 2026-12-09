package com.kaely22.toolbox.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.kaely22.toolbox.utils.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class AppItem(
    val packageName: String,
    val appName: String,
    val icon: android.graphics.drawable.Drawable?,
    val isSystem: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var allApps by remember { mutableStateOf<List<AppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var showSystemApps by remember { mutableStateOf(false) }

    // Cargar apps en segundo plano
    LaunchedEffect(showSystemApps) {
        isLoading = true
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
                .filter { if (showSystemApps) true else (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0 }
                .map {
                    AppItem(
                        packageName = it.packageName,
                        appName = pm.getApplicationLabel(it).toString(),
                        icon = pm.getApplicationIcon(it),
                        isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                    )
                }
                .sortedBy { it.appName.lowercase() }
            allApps = apps
        }
        isLoading = false
    }

    val filteredApps = if (searchQuery.isBlank()) allApps else {
        allApps.filter { it.appName.contains(searchQuery, ignoreCase = true) || it.packageName.contains(searchQuery, ignoreCase = true) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestor de Apps Pro") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                },
                actions = {
                    IconButton(onClick = { showSystemApps = !showSystemApps }) {
                        Icon(if (showSystemApps) Icons.Filled.Visibility else Icons.Filled.VisibilityOff, "Apps de Sistema")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Buscador
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                placeholder = { Text("Buscar app...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        AppRow(app)
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
fun AppRow(app: AppItem) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showMenu by remember { mutableStateOf(false) }

    ListItem(
        headlineContent = { 
            Text(app.appName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = { 
            Text(app.packageName, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        leadingContent = {
            if (app.icon != null) {
                Image(
                    bitmap = app.icon.toBitmap(48, 48).asImageBitmap(),
                    contentDescription = app.appName,
                    modifier = Modifier.size(48.dp)
                )
            } else {
                Icon(Icons.Filled.Android, contentDescription = null)
            }
        },
        trailingContent = {
            Box {
                IconButton(onClick = { showMenu = true }) {
                    Icon(Icons.Filled.MoreVert, "Opciones")
                }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(
                        text = { Text("Forzar Cierre") },
                        leadingIcon = { Icon(Icons.Filled.Close, null) },
                        onClick = {
                            showMenu = false
                            scope.launch { ShizukuHelper.forceStop(app.packageName) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Congelar App") },
                        leadingIcon = { Icon(Icons.Filled.AcUnit, null) },
                        onClick = {
                            showMenu = false
                            scope.launch { ShizukuHelper.disableApp(app.packageName) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Limpiar Datos") },
                        leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) },
                        onClick = {
                            showMenu = false
                            scope.launch { ShizukuHelper.clearData(app.packageName) }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Desinstalar (Usuario 0)") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = {
                            showMenu = false
                            scope.launch { ShizukuHelper.uninstallUser(app.packageName) }
                        }
                    )
                }
            }
        }
    )
}
