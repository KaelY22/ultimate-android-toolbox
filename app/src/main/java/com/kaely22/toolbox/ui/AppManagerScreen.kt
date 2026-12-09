package com.kaely22.toolbox.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.utils.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen(onBack: () -> Unit) {
    var apps by remember { mutableStateOf<List<String>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    val scope = rememberCoroutineScope()

    fun loadApps() {
        isLoading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                ShizukuHelper.executeCommand("pm list packages -3")
            }
            apps = result.split("\n").filter { it.startsWith("package:") }.map { it.replace("package:", "") }.sorted()
            isLoading = false
        }
    }

    LaunchedEffect(Unit) { loadApps() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestor de Apps") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                }
            )
        }
    ) { padding ->
        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding)) {
                items(apps) { pkg ->
                    ListItem(
                        headlineText = { Text(pkg) },
                        trailingContent = {
                            IconButton(onClick = {
                                scope.launch {
                                    withContext(Dispatchers.IO) { ShizukuHelper.executeCommand("am force-stop $pkg") }
                                    // Lo removemos visualmente para dar feedback
                                    apps = apps.filter { it != pkg }
                                }
                            }) {
                                Icon(Icons.Filled.Close, "Matar app", tint = MaterialTheme.colorScheme.error)
                            }
                        },
                        modifier = Modifier.clickable { }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}
