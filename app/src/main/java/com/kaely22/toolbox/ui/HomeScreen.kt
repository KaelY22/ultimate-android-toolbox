package com.kaely22.toolbox.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.core.Fmt
import com.kaely22.toolbox.core.Module
import com.kaely22.toolbox.core.ModuleGroup
import com.kaely22.toolbox.core.Modules
import com.kaely22.toolbox.core.ShizukuState

private data class DeviceSnapshot(
    val ramUsed: Long,
    val ramTotal: Long,
    val storageFree: Long,
    val storageTotal: Long,
    val batteryPct: Int,
    val android: String,
    val model: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(onOpenModule: (String) -> Unit, onOpenSettings: () -> Unit) {
    val shizukuReady by ShizukuState.ready.collectAsState()
    val context = LocalContext.current
    val snapshot = remember { readSnapshot(context) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Toolbox", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Ajustes")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!shizukuReady) {
                ShizukuBanner(onClick = { onOpenModule("permissions") })
            }
            InfoGrid(snapshot)
            Modules.all.groupBy { it.group }.forEach { (group, modules) ->
                SectionTitle(group.label)
                modules.forEach { module ->
                    ModuleCard(module, shizukuReady) { onOpenModule(module.id) }
                }
            }
        }
    }
}

@Composable
private fun ShizukuBanner(onClick: () -> Unit) {
    ToolboxCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Shizuku sin permisos", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
                Text(
                    "Los módulos avanzados no funcionarán hasta concederlo",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun InfoGrid(snapshot: DeviceSnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTile("RAM", "${Fmt.size(snapshot.ramUsed)} / ${Fmt.size(snapshot.ramTotal)}", Modifier.weight(1f))
            InfoTile("Libre", Fmt.size(snapshot.storageFree), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            InfoTile("Batería", "${snapshot.batteryPct}%", Modifier.weight(1f))
            InfoTile("Sistema", "Android ${snapshot.android}", Modifier.weight(1f))
        }
    }
}

@Composable
private fun InfoTile(label: String, value: String, modifier: Modifier = Modifier) {
    ToolboxCard(modifier = modifier) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ModuleCard(module: Module, shizukuReady: Boolean, onClick: () -> Unit) {
    ToolboxCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        module.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(module.title, fontWeight = FontWeight.Bold)
                    if (module.needsShizuku && !shizukuReady) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "sin shizuku",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
                Text(
                    module.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun readSnapshot(context: Context): DeviceSnapshot {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mem = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mem)
    val stat = StatFs(Environment.getDataDirectory().path)
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val battery = if (level >= 0 && scale > 0) level * 100 / scale else 0
    return DeviceSnapshot(
        ramUsed = mem.totalMem - mem.availMem,
        ramTotal = mem.totalMem,
        storageFree = stat.availableBlocksLong * stat.blockSizeLong,
        storageTotal = stat.blockCountLong * stat.blockSizeLong,
        batteryPct = battery,
        android = Build.VERSION.RELEASE ?: "?",
        model = Build.MODEL ?: ""
    )
}
