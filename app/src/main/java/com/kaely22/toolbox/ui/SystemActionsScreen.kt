package com.kaely22.toolbox.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.utils.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemActionsScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var statusMsg by remember { mutableStateOf("") }

    fun runAction(cmd: String, msg: String) {
        statusMsg = "Ejecutando..."
        scope.launch {
            val res = withContext(Dispatchers.IO) { ShizukuHelper.executeCommand(cmd) }
            statusMsg = if (res.contains("Error")) res else "Comando enviado: $msg"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Acciones de Sistema") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (statusMsg.isNotEmpty()) {
                Text(statusMsg, color = MaterialTheme.colorScheme.primary)
            }
            
            ActionButton("Reiniciar Sistema", Icons.Filled.RestartAlt) { runAction("reboot", "Reinicio") }
            ActionButton("Apagar", Icons.Filled.PowerSettingsNew) { runAction("reboot -p", "Apagado") }
            ActionButton("Reiniciar en Recovery", Icons.Filled.Build) { runAction("reboot recovery", "Recovery") }
            ActionButton("Reiniciar en Bootloader", Icons.Filled.Android) { runAction("reboot bootloader", "Bootloader") }
        }
    }
}

@Composable
fun ActionButton(text: String, icon: ImageVector, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = text, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(16.dp))
            Text(text, style = MaterialTheme.typography.titleMedium)
        }
    }
}
