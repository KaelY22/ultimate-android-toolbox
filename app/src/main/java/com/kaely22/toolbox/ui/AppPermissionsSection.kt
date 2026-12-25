package com.kaely22.toolbox.ui

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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

@Composable
fun AppPermissionsSections(packageName: String, uid: Int) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val ready by ShizukuState.ready.collectAsState()
    val firewall by AppRepository.firewall.collectAsState()

    var permissions by remember { mutableStateOf<List<PermissionItem>>(emptyList()) }
    var permsLoading by remember { mutableStateOf(true) }
    var ops by remember { mutableStateOf<List<AppOpItem>>(emptyList()) }
    var opsLoading by remember { mutableStateOf(true) }
    var opsError by remember { mutableStateOf<String?>(null) }
    var busyPerm by remember { mutableStateOf<String?>(null) }
    var busyOp by remember { mutableStateOf<String?>(null) }
    var busyControl by remember { mutableStateOf<String?>(null) }
    var opDialog by remember { mutableStateOf<AppOpItem?>(null) }
    var restrictBg by remember { mutableStateOf(false) }
    var restrictActivity by remember { mutableStateOf(false) }
    var batteryWhite by remember { mutableStateOf(false) }
    var hiosWhite by remember { mutableStateOf(false) }
    var reloadKey by remember { mutableIntStateOf(0) }
    val hios = remember { AppPermissionsRepository.isHios(context) }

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
            restrictBg = false
            restrictActivity = false
            batteryWhite = false
            hiosWhite = false
        } else {
            val loaded = AppPermissionsRepository.loadOps(context, packageName)
            ops = loaded.ops
            opsError = loaded.error
            opsLoading = false
            restrictBg = AppPermissionsRepository.isBackgroundRestricted(uid)
            restrictActivity = AppPermissionsRepository.isBackgroundActivityRestricted(packageName)
            batteryWhite = AppPermissionsRepository.isBatteryWhitelisted(packageName)
            hiosWhite = if (hios) AppPermissionsRepository.isHiosWhitelisted(packageName) else false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionTitle("Permisos")
        if (permsLoading) {
            LoadingCard()
        } else if (permissions.isEmpty()) {
            MessageCard("Sin permisos declarados")
        } else {
            PermissionsCard(
                permissions = permissions,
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
        }

        SectionTitle("AppOps")
        when {
            opsLoading -> LoadingCard()
            opsError != null -> ToolboxCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        opsError.orEmpty().take(160),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (ready) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(onClick = { reloadKey++ }) { Text("Reintentar") }
                    }
                }
            }
            ops.isEmpty() -> MessageCard("Sin AppOps propios")
            else -> ToolboxCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ops.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider()
                        AppOpRow(
                            item = item,
                            busy = busyOp != null,
                            onClick = {
                                if (!ready) toast(context, "Shizuku no está activo")
                                else if (busyOp == null) opDialog = item
                            }
                        )
                    }
                }
            }
        }

        SectionTitle("Red y batería")
        ToolboxCard(modifier = Modifier.fillMaxWidth()) {
            Column {
                ControlSwitchRow(
                    title = "Bloquear internet",
                    subtitle = "Firewall del sistema; se reaplica al abrir Toolbox",
                    checked = packageName in firewall,
                    enabled = ready && busyControl == null,
                    onChange = { blocked ->
                        busyControl = "firewall"
                        scope.launch {
                            val res = AppRepository.setFirewall(context, packageName, blocked)
                            if (!res.ok) toast(context, res.out.take(80))
                            busyControl = null
                        }
                    }
                )
                HorizontalDivider()
                ControlSwitchRow(
                    title = "Restringir datos en segundo plano",
                    subtitle = "Bloquea la red cuando la app está en segundo plano",
                    checked = restrictBg,
                    enabled = ready && uid > 0 && busyControl == null,
                    onChange = { restricted ->
                        busyControl = "bg"
                        scope.launch {
                            val res = AppPermissionsRepository.setBackgroundRestricted(uid, restricted)
                            if (res.ok) {
                                restrictBg = restricted
                                toast(context, if (restricted) "Datos en segundo plano restringidos" else "Datos en segundo plano permitidos")
                            } else {
                                toast(context, res.out.take(80))
                            }
                            busyControl = null
                        }
                    }
                )
                HorizontalDivider()
                ControlSwitchRow(
                    title = "Restringir actividad en segundo plano",
                    subtitle = "AppOps RUN_ANY_IN_BACKGROUND: no ejecutar en segundo plano",
                    checked = restrictActivity,
                    enabled = ready && busyControl == null,
                    onChange = { restricted ->
                        busyControl = "activity"
                        scope.launch {
                            val res = AppPermissionsRepository.setBackgroundActivityRestricted(packageName, restricted)
                            if (res.ok) {
                                restrictActivity = restricted
                                toast(context, if (restricted) "Actividad en segundo plano restringida" else "Actividad en segundo plano permitida")
                            } else {
                                toast(context, res.out.take(80))
                            }
                            busyControl = null
                        }
                    }
                )
                HorizontalDivider()
                ControlSwitchRow(
                    title = "Excluir de Doze",
                    subtitle = "Whitelist de Doze (deviceidle): permite ejecutarse en reposo",
                    checked = batteryWhite,
                    enabled = ready && busyControl == null,
                    onChange = { white ->
                        busyControl = "battery"
                        scope.launch {
                            val res = AppPermissionsRepository.setBatteryWhitelisted(packageName, white)
                            if (res.ok) {
                                batteryWhite = white
                                toast(context, if (white) "Sin restricciones de batería" else "Optimización normal")
                            } else {
                                toast(context, res.out.take(80))
                            }
                            busyControl = null
                        }
                    }
                )
            }
        }
        if (hios) {
            SectionTitle("HiOS")
            ToolboxCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    ControlSwitchRow(
                        title = "Whitelist de HiOS",
                        subtitle = "Lista os_whitelist_provider para segundo plano",
                        checked = hiosWhite,
                        enabled = ready && busyControl == null,
                        onChange = { allowed ->
                            busyControl = "hios"
                            scope.launch {
                                val res = AppPermissionsRepository.setHiosWhitelisted(packageName, allowed)
                                if (res.ok) {
                                    hiosWhite = allowed
                                    toast(context, if (allowed) "En whitelist de HiOS" else "Fuera de la whitelist de HiOS")
                                } else {
                                    toast(context, res.out.take(80))
                                }
                                busyControl = null
                            }
                        }
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Ultra Power Save", fontWeight = FontWeight.Bold)
                            Text(
                                "La lista de apps permitidas se edita en HiOS",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent("android.settings.TRAN_POWER_SAVE").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }.onFailure { toast(context, "No disponible en este sistema") }
                        }) { Text("Abrir") }
                    }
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
private fun LoadingCard() {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        }
    }
}

@Composable
private fun MessageCard(text: String) {
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionsCard(
    permissions: List<PermissionItem>,
    ready: Boolean,
    busy: Boolean,
    onToggle: (PermissionItem, Boolean) -> Unit
) {
    val runtime = permissions.filter { it.runtime }
    val others = permissions.filter { !it.runtime }
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            if (runtime.isNotEmpty()) {
                Text(
                    "De ejecución (${runtime.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp)
                )
                runtime.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                item.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Switch(
                            checked = item.granted,
                            onCheckedChange = { onToggle(item, it) },
                            enabled = ready && !busy
                        )
                    }
                }
            }
            if (others.isNotEmpty()) {
                if (runtime.isNotEmpty()) HorizontalDivider()
                Text(
                    "Otros permisos (${others.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 14.dp, top = 12.dp, bottom = 4.dp)
                )
                others.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                            color = if (item.granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppOpRow(item: AppOpItem, busy: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !busy) { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(humanizeOp(item.op), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
        Surface(shape = RoundedCornerShape(8.dp), color = color.copy(alpha = 0.16f)) {
            Text(
                modeLabel(item.mode),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
    }
}

@Composable
private fun ControlSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
