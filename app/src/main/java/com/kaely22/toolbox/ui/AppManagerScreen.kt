package com.kaely22.toolbox.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.utils.ShizukuHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppManagerScreen(
    viewModel: AppManagerViewModel,
    onBack: () -> Unit, 
    onNavigateToDetail: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    
    var showCreateCategoryDialog by remember { mutableStateOf(false) }
    var showAddToCategoryDialog by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadData(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestor de Apps") },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") } },
                actions = {
                    IconButton(onClick = { viewModel.loadData(context, forceRefresh = true) }) {
                        Icon(Icons.Filled.Refresh, "Recargar")
                    }
                    if (selectedTab == 1) {
                        IconButton(onClick = { showCreateCategoryDialog = true }) {
                            Icon(Icons.Filled.Add, "Nueva Categoría")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Todas las Apps") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Freezer") })
            }

            // El Freezer ya no depende del isLoading general para mostrarse
            if (selectedTab == 0) {
                if (viewModel.isLoading.value) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                } else {
                    AppListTab(viewModel, onNavigateToDetail, onAddToCategoryClick = { pkg -> showAddToCategoryDialog = pkg })
                }
            } else {
                FreezerTab(viewModel)
            }
        }
    }

    if (showCreateCategoryDialog) {
        var catName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCategoryDialog = false },
            title = { Text("Nueva Categoría") },
            text = { OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Nombre") }) },
            confirmButton = {
                TextButton(onClick = {
                    if (catName.isNotBlank()) { viewModel.createCategory(context, catName); showCreateCategoryDialog = false }
                }) { Text("Crear") }
            },
            dismissButton = { TextButton(onClick = { showCreateCategoryDialog = false }) { Text("Cancelar") } }
        )
    }

    if (showAddToCategoryDialog != null) {
        val pkg = showAddToCategoryDialog!!
        val categories = viewModel.config.value.freezerCategories.keys.toList()
        AlertDialog(
            onDismissRequest = { showAddToCategoryDialog = null },
            title = { Text("Añadir al Freezer") },
            text = {
                if (categories.isEmpty()) Text("No hay categorías. Crea una en la pestaña Freezer primero.")
                else LazyColumn {
                    items(categories) { cat ->
                        ListItem(
                            headlineContent = { Text(cat) },
                            modifier = Modifier.clickable {
                                viewModel.addToFreezerCategory(context, cat, pkg)
                                showAddToCategoryDialog = null
                                Toast.makeText(context, "Añadido a $cat", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddToCategoryDialog = null }) { Text("Cerrar") } }
        )
    }
}

@Composable
fun AppListTab(viewModel: AppManagerViewModel, onNavigateToDetail: (String) -> Unit, onAddToCategoryClick: (String) -> Unit) {
    var showSortMenu by remember { mutableStateOf(false) }

    val query = viewModel.searchQuery.value
    val filterMode = viewModel.filterMode.value
    val sortMode = viewModel.sortMode.value

    val filteredApps = viewModel.allApps.filter {
        val matchesQuery = it.appName.contains(query, true) || it.packageName.contains(query, true)
        val matchesFilter = when (filterMode) {
            1 -> !it.isSystem
            2 -> it.isSystem
            else -> true
        }
        matchesQuery && matchesFilter
    }.let {
        if (sortMode == 1) it.sortedByDescending { app -> app.totalSizeBytes }
        else it.sortedBy { app -> app.appName.lowercase() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query, onValueChange = { viewModel.searchQuery.value = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Buscar aplicación...") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box {
                IconButton(onClick = { showSortMenu = true }) { Icon(Icons.Filled.FilterList, "Filtros") }
                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                    DropdownMenuItem(text = { Text("Todas") }, onClick = { viewModel.filterMode.intValue = 0; showSortMenu = false })
                    DropdownMenuItem(text = { Text("Solo Usuario") }, onClick = { viewModel.filterMode.intValue = 1; showSortMenu = false })
                    DropdownMenuItem(text = { Text("Solo Sistema") }, onClick = { viewModel.filterMode.intValue = 2; showSortMenu = false })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Ordenar por Nombre") }, onClick = { viewModel.sortMode.intValue = 0; showSortMenu = false })
                    DropdownMenuItem(text = { Text("Ordenar por Tamaño") }, onClick = { viewModel.sortMode.intValue = 1; showSortMenu = false })
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
            items(filteredApps, key = { it.packageName }) { app ->
                val isFrozen = viewModel.frozenApps.contains(app.packageName)
                AppCard(app, isFrozen, onNavigateToDetail, onAddToCategoryClick, viewModel)
            }
        }
    }
}

@Composable
fun AppCard(app: AppModel, isFrozen: Boolean, onDetail: (String) -> Unit, onAddCat: (String) -> Unit, viewModel: AppManagerViewModel) {
    val context = LocalContext.current
    var showMenu by remember { mutableStateOf(false) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (app.bitmapIcon != null) {
                Image(
                    bitmap = app.bitmapIcon.asImageBitmap(), contentDescription = null,
                    modifier = Modifier.size(48.dp),
                    colorFilter = if (isFrozen) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
                )
            } else Icon(Icons.Filled.Android, null, modifier = Modifier.size(48.dp))
            
            Spacer(modifier = Modifier.width(16.dp))
            
            Column(modifier = Modifier.weight(1f).clickable { onDetail(app.packageName) }) {
                Text(app.appName, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.packageName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(app.sizeText, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }

            Box {
                IconButton(onClick = { showMenu = true }) { Icon(Icons.Filled.MoreVert, "Opciones") }
                DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                    DropdownMenuItem(text = { Text("Ver Información") }, leadingIcon = { Icon(Icons.Filled.Info, null) }, onClick = { showMenu = false; onDetail(app.packageName) })
                    DropdownMenuItem(text = { Text("Añadir a Freezer") }, leadingIcon = { Icon(Icons.Filled.PlaylistAdd, null) }, onClick = { showMenu = false; onAddCat(app.packageName) })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Forzar Cierre") }, leadingIcon = { Icon(Icons.Filled.Close, null) }, onClick = { showMenu = false; ShizukuHelper.forceStop(app.packageName) })
                    DropdownMenuItem(
                        text = { Text(if (isFrozen) "Descongelar App" else "Congelar App") },
                        leadingIcon = { Icon(if (isFrozen) Icons.Filled.PlayArrow else Icons.Filled.AcUnit, null) },
                        onClick = { showMenu = false; viewModel.toggleFreeze(context, app.packageName, !isFrozen) }
                    )
                    DropdownMenuItem(text = { Text("Limpiar Datos") }, leadingIcon = { Icon(Icons.Filled.DeleteSweep, null) }, onClick = { showMenu = false; ShizukuHelper.clearData(app.packageName) })
                    DropdownMenuItem(text = { Text("Limpiar Caché") }, leadingIcon = { Icon(Icons.Filled.CleaningServices, null) }, onClick = { showMenu = false; ShizukuHelper.clearCache(app.packageName) })
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(if (app.isSystem) "Desinstalar Usuario 0" else "Desinstalar") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = { showMenu = false; ShizukuHelper.uninstallUser(app.packageName) }
                    )
                }
            }
        }
    }
}

@Composable
fun FreezerTab(viewModel: AppManagerViewModel) {
    val context = LocalContext.current
    val categories = viewModel.config.value.freezerCategories

    LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        if (categories.isEmpty()) {
            item { Text("No hay categorías. Usa el botón + de arriba para crear una.", style = MaterialTheme.typography.bodyLarge) }
        }
        items(categories.keys.toList()) { catName ->
            val catApps = categories[catName] ?: emptyList()
            var showCatMenu by remember { mutableStateOf(false) }
            
            var showRenameDialog by remember { mutableStateOf(false) }
            var showDeleteDialog by remember { mutableStateOf(false) }

            // Mapear los paquetes a sus modelos de app y ORDENAR ALFABÉTICAMENTE
            val sortedAppModels = catApps.mapNotNull { pkg -> viewModel.allApps.find { it.packageName == pkg } }
                                        .sortedBy { it.appName.lowercase() }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(catName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Box {
                            IconButton(onClick = { showCatMenu = true }) { Icon(Icons.Filled.MoreVert, null) }
                            DropdownMenu(expanded = showCatMenu, onDismissRequest = { showCatMenu = false }) {
                                DropdownMenuItem(text = { Text("Congelar Todas") }, onClick = { 
                                    showCatMenu = false
                                    catApps.forEach { if (!viewModel.frozenApps.contains(it)) viewModel.toggleFreeze(context, it, true) }
                                })
                                DropdownMenuItem(text = { Text("Descongelar Todas") }, onClick = { 
                                    showCatMenu = false
                                    catApps.forEach { if (viewModel.frozenApps.contains(it)) viewModel.toggleFreeze(context, it, false) }
                                })
                                HorizontalDivider()
                                DropdownMenuItem(text = { Text("Renombrar Categoría") }, onClick = { showCatMenu = false; showRenameDialog = true })
                                DropdownMenuItem(text = { Text("Eliminar Categoría") }, onClick = { showCatMenu = false; showDeleteDialog = true })
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (catApps.isEmpty()) {
                        Text("Vacío. Añade apps desde la pestaña principal.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        // GRID HORIZONTAL CON 2 FILAS FIJAS
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            modifier = Modifier.height(160.dp).fillMaxWidth(), // Altura fija para 2 filas
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(sortedAppModels, key = { it.packageName }) { appInfo ->
                                val isFrozen = viewModel.frozenApps.contains(appInfo.packageName)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(72.dp) // Ancho fijo para mantener la forma
                                ) {
                                    Box {
                                        Card(
                                            modifier = Modifier.size(56.dp).clickable { viewModel.toggleFreeze(context, appInfo.packageName, !isFrozen) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isFrozen) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
                                            )
                                        ) {
                                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                                if (appInfo.bitmapIcon != null) {
                                                    Image(
                                                        bitmap = appInfo.bitmapIcon.asImageBitmap(), contentDescription = appInfo.appName,
                                                        modifier = Modifier.size(36.dp),
                                                        colorFilter = if (isFrozen) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) }) else null
                                                    )
                                                }
                                            }
                                        }
                                        // Botón para eliminar la app de la categoría
                                        Icon(
                                            imageVector = Icons.Filled.Cancel,
                                            contentDescription = "Quitar",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier
                                                .size(18.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surface)
                                                .clickable { viewModel.removeAppFromCategory(context, catName, appInfo.packageName) }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        appInfo.appName,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Diálogos para renombrar y eliminar
            if (showRenameDialog) {
                var newName by remember { mutableStateOf(catName) }
                AlertDialog(
                    onDismissRequest = { showRenameDialog = false },
                    title = { Text("Renombrar Categoría") },
                    text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nuevo Nombre") }) },
                    confirmButton = {
                        TextButton(onClick = { viewModel.renameCategory(context, catName, newName); showRenameDialog = false }) { Text("Guardar") }
                    },
                    dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Cancelar") } }
                )
            }

            if (showDeleteDialog) {
                AlertDialog(
                    onDismissRequest = { showDeleteDialog = false },
                    title = { Text("Eliminar Categoría") },
                    text = { Text("¿Seguro que quieres eliminar la categoría '$catName'? Las apps no se borrarán, solo se quitarán de esta lista.") },
                    confirmButton = {
                        TextButton(onClick = { viewModel.deleteCategory(context, catName); showDeleteDialog = false }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
                    },
                    dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") } }
                )
            }
        }
    }
}
