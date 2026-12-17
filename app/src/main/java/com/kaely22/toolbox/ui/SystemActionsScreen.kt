package com.kaely22.toolbox.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.core.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SystemAction(
    val title: String,
    val command: String,
    val icon: ImageVector,
    val danger: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemActionsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<SystemAction?>(null) }
    var status by remember { mutableStateOf("") }

    val actions = listOf(
        SystemAction("Reiniciar", "reboot", Icons.Filled.RestartAlt),
        SystemAction("Apagar", "reboot -p", Icons.Filled.PowerSettingsNew, danger = true),
        SystemAction("Recovery", "reboot recovery", Icons.Filled.Build),
        SystemAction("Bootloader", "reboot bootloader", Icons.Filled.Android)
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acciones de sistema") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (status.isNotEmpty()) {
                Text(status, color = MaterialTheme.colorScheme.primary)
            }
            actions.forEach { action ->
                ToolboxCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { pending = action }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            action.icon,
                            contentDescription = null,
                            tint = if (action.danger) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(action.title, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    val target = pending
    if (target != null) {
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("¿${target.title}?") },
            text = { Text("Se enviará el comando \"${target.command}\" al sistema.") },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    scope.launch {
                        status = "Ejecutando..."
                        val res = withContext(Dispatchers.IO) { Shell.run(target.command) }
                        status = if (res.ok) "Comando enviado" else res.out.take(120)
                    }
                }) { Text("Confirmar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Cancelar") }
            }
        )
    }
}
