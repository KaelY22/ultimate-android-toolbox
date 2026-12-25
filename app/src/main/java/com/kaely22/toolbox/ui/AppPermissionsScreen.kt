package com.kaely22.toolbox.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.core.ShizukuState
import com.kaely22.toolbox.data.AppOpItem
import com.kaely22.toolbox.data.AppPermissionsRepository
import com.kaely22.toolbox.data.AppRepository
import com.kaely22.toolbox.data.PermissionItem
import kotlinx.coroutines.launch

private val OP_OPTIONS = listOf(
    "allow" to "Permitir",
    "foreground" to "Solo en uso",
    "ignore" to "Ignorar",
    "deny" to "Denegar",
    "default" to "Predeterminado"
)

private fun modeLabel(mode: String): String =
    OP_OPTIONS.firstOrNull { it.first == mode }?.second ?: mode

private fun modeColor(mode: String, colors: androidx.compose.material3.ColorScheme): Color = when (mode) {
    "allow", "foreground" -> colors.primary
    "ignore", "deny" -> colors.error
    else -> colors.onSurfaceVariant
}

private fun humanizeOp(op: String): String =
    op.substringAfterLast(':').split('_').joinToString(" ") { part ->
        part.lowercase().replaceFirstChar { it.uppercase() }
    }

private fun toast(context: Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPermissionsScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ready by ShizukuState.ready.collectAsState()
    val apps by AppRepository.apps.collectAsState()
    val appLabel = apps.find { it.packageName == packageName }?.label ?: packageName

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var permissions by remember { mutableStateOf<List<PermissionItem>>(emptyList()) }
    var permsLoading by remember { mutableStateOf(true) }
    var ops by remember { mutableStateOf<List<AppOpItem>>(emptyList()) }
    var opsLoading by remember { mutableStateOf(true) }
    var opsError by remember { mutableStateOf<String?>(null) }
    var busyPerm by remember { mutableStateOf<String?>(null) }
    var busyOp by remember { mutableStateOf<String?>(null) }
    var opDialog by remember { mutableStateOf<AppOpItem?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(packageName, ready, reloadKey) {
        permsLoading = true
        permissions = AppPermissionsRepository.loadPermissions(context, packageName)
        permsLoading = false
        opsLoading = true
        opsError = null
        if (!ready) {
            ops = emptyList()
            opsError = "Shizuku no está activo"
            opsLoading = false
        } else {
            val loaded = AppPermissionsRepository.loadOps(context, packageName)
            ops = loaded.ops
            opsError = loaded.error
            opsLoading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(appLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            packageName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!ready) {
                ToolboxCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.tertiary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            "Shizuku no está activo: solo lectura",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Permisos") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("AppOps") })
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (tab == 0) {
                    PermissionsTab(
                        permissions = permissions,
                        loading = permsLoading,
                        ready = ready,
                        busy = busyPerm != null,
                        onToggle = { item, grant ->
                            busyPerm = item.name
                            scope.launch {
                                val res = AppPermissionsRepository.setPermission(packageName, item.name, grant)
                                if (res.ok) {
                                    permissions = permissions.map { p ->
                                        if (p.name == item.name) p.copy(granted = grant) else p
                                    }
                                    toast(context, if (grant) "Concedido" else "Revocado")
                                } else {
                                    toast(context, res.out.take(80))
                                }
                                busyPerm = null
                            }
                        }
                    )
                } else {
                    AppOpsTab(
                        ops = ops,
                        loading = opsLoading,
                        error = opsError,
                        ready = ready,
                        busy = busyOp != null,
                        onRetry = { reloadKey++ },
                        onClick = { op ->
                            if (!ready) toast(context, "Shizuku no está activo")
                            else if (busyOp == null) opDialog = op
                        }
                    )
                }
            }
        }
    }

    val current = opDialog
    if (current != null) {
        AlertDialog(
            onDismissRequest = { if (busyOp == null) opDialog = null },
            title = { Text(humanizeOp(current.op)) },
            text = {
                Column {
                    Text(
                        current.op,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OP_OPTIONS.forEach { (mode, label) ->
                        TextButton(
                            onClick = {
                                val target = current
                                opDialog = null
                                busyOp = target.op
                                scope.launch {
                                    val res = AppPermissionsRepository.setOp(packageName, target.op, mode)
                                    if (res.ok) {
                                        ops = ops.map { if (it.op == target.op) it.copy(mode = mode) else it }
                                        toast(context, "Modo actualizado")
                                    } else {
                                        toast(context, res.out.take(80))
                                    }
                                    busyOp = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (current.mode == mode) {
                                    Icon(Icons.Filled.Check, null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(label)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { opDialog = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun PermissionsTab(
    permissions: List<PermissionItem>,
    loading: Boolean,
    ready: Boolean,
    busy: Boolean,
    onToggle: (PermissionItem, Boolean) -> Unit
) {
    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val runtime = permissions.filter { it.runtime }
    val others = permissions.filter { !it.runtime }
    if (permissions.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Sin permisos declarados", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (runtime.isNotEmpty()) {
            item(key = "runtime-title") { SectionTitle("Permisos de ejecución (${runtime.size})") }
            items(runtime, key = { "perm-${it.name}" }) { item ->
                PermissionRow(item = item, enabled = ready && !busy, onToggle = onToggle)
            }
        }
        if (others.isNotEmpty()) {
            item(key = "others-title") { SectionTitle("Otros permisos (${others.size})") }
            items(others, key = { "perm-${it.name}" }) { item ->
                ToolboxCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                item.label,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            if (item.granted) "Concedido" else "No concedido",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (item.granted) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }
        }
        item(key = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun PermissionRow(
    item: PermissionItem,
    enabled: Boolean,
    onToggle: (PermissionItem, Boolean) -> Unit
) {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.label,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Switch(
                checked = item.granted,
                onCheckedChange = { onToggle(item, it) },
                enabled = enabled
            )
        }
    }
}

@Composable
private fun AppOpsTab(
    ops: List<AppOpItem>,
    loading: Boolean,
    error: String?,
    ready: Boolean,
    busy: Boolean,
    onRetry: () -> Unit,
    onClick: (AppOpItem) -> Unit
) {
    if (loading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    if (error != null) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    error.take(160),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                if (ready) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRetry) { Text("Reintentar") }
                }
            }
        }
        return
    }
    if (ops.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text("Sin AppOps propios", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ops, key = { "op-${it.op}" }) { item ->
            ToolboxCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { if (!busy) onClick(item) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            humanizeOp(item.op),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            item.op,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val color = modeColor(item.mode, MaterialTheme.colorScheme)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = color.copy(alpha = 0.16f)
                    ) {
                        Text(
                            modeLabel(item.mode),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = color
                        )
                    }
                }
            }
        }
        item(key = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
