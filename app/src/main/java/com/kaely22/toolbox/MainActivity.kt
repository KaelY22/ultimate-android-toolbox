package com.kaely22.toolbox

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import rikka.shizuku.Shizuku

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ToolboxHomeScreen(this)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolboxHomeScreen(activity: ComponentActivity) {
    var hasShizukuPermission by remember { mutableStateOf(false) }

    // Listener para el estado de Shizuku
    val permissionListener = remember {
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == 1) {
                hasShizukuPermission = grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
    }

    DisposableEffect(Unit) {
        Shizuku.addRequestPermissionResultListener(permissionListener)
        onDispose {
            Shizuku.removeRequestPermissionResultListener(permissionListener)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Ultimate Android Toolbox") })
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Bienvenido a tu Toolbox Personal",
                style = MaterialTheme.typography.headlineSmall
            )
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Estado de Shizuku:")
                    Text(
                        text = if (Shizuku.isPreV11()) "No soportado" 
                               else if (hasShizukuPermission) "Conectado y con permisos" 
                               else "Desconectado o sin permisos",
                        color = if (hasShizukuPermission) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    Button(
                        onClick = {
                            if (Shizuku.isPreV11()) return@Button
                            if (!hasShizukuPermission) {
                                Shizuku.requestPermission(1)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Solicitar Permisos de Shizuku")
                    }
                }
            }
        }
    }
}
