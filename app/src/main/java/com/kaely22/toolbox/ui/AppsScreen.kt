package com.kaely22.toolbox.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kaely22.toolbox.core.Fmt
import com.kaely22.toolbox.data.AppEntry
import com.kaely22.toolbox.data.AppRepository
import kotlinx.coroutines.launch

private fun toast(context: Context, msg: String) {
    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(onBack: () -> Unit, onOpenDetail: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val apps by AppRepository.apps.collectAsState()
    val frozen by AppRepository.frozen.collectAsState()
    val categories by AppRepository.categories.collectAsState()
    val loading by AppRepository.loading.collectAsState()

    var tab by remember { mutableIntStateOf(0) }
    var showCreateCategory by remember { mutableStateOf(false) }
    var addToCategoryPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { AppRepository.load(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestor de apps") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            AppRepository.load(context, force = true)
                            toast(context, "Actualizado")
                        }
                    }) { Icon(Icons.Filled.Refresh, "Recargar") }
                    if (tab == 1) {
                        IconButton(onClick = { showCreateCategory = true }) {
                            Icon(Icons.Filled.Add, "Nueva categoría")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Apps") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Freezer") })
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (tab == 0) {
                    if (loading && apps.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        AppsTab(
                            apps = apps,
                            frozen = frozen,
                            onOpenDetail = onOpenDetail,
                            onAddToCategory = { addToCategoryPkg = it }
                        )
                    }
                } else {
                    FreezerTab(categories = categories, apps = apps, frozen = frozen)
                }
            }
        }
    }

    if (showCreateCategory) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateCategory = false },
            title = { Text("Nueva categoría") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nombre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        AppRepository.createCategory(context, name.trim())
                        showCreateCategory = false
                    }
                }) { Text("Crear") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateCategory = false }) { Text("Cancelar") }
            }
        )
    }

    val addPkg = addToCategoryPkg
    if (addPkg != null) {
        val names = categories.keys.toList()
        AlertDialog(
            onDismissRequest = { addToCategoryPkg = null },
            title = { Text("Añadir al Freezer") },
            text = {
                if (names.isEmpty()) {
                    Text("No hay categorías. Crea una en la pestaña Freezer.")
                } else {
                    Column(modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState())) {
                        names.forEach { name ->
                            Text(
                                text = name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        AppRepository.addToCategory(context, name, addPkg)
                                        addToCategoryPkg = null
                                        toast(context, "Añadido a $name")
                                    }
                                    .padding(vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { addToCategoryPkg = null }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
private fun AppsTab(
    apps: List<AppEntry>,
    frozen: Set<String>,
    onOpenDetail: (String) -> Unit,
    onAddToCategory: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var sortBySize by remember { mutableStateOf(true) }
    var filter by remember { mutableIntStateOf(0) }
    var showFilters by remember { mutableStateOf(false) }

    val filtered = remember(apps, query, filter, sortBySize) {
        val q = query.trim()
        apps.asSequence()
            .filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
            .filter {
                when (filter) {
                    1 -> !it.isSystem
                    2 -> it.isSystem
                    else -> true
                }
            }
            .let { seq ->
                if (sortBySize) seq.sortedByDescending { it.totalBytes }
                else seq.sortedBy { it.label.lowercase() }
            }
            .toList()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Buscar app o paquete") },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box {
                IconButton(onClick = { showFilters = true }) {
                    Icon(Icons.Filled.FilterList, "Filtros")
                }
                DropdownMenu(expanded = showFilters, onDismissRequest = { showFilters = false }) {
                    DropdownMenuItem(text = { Text("Todas") }, onClick = { filter = 0; showFilters = false })
                    DropdownMenuItem(text = { Text("Solo usuario") }, onClick = { filter = 1; showFilters = false })
                    DropdownMenuItem(text = { Text("Solo sistema") }, onClick = { filter = 2; showFilters = false })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text("Por tamaño") }, onClick = { sortBySize = true; showFilters = false })
                    DropdownMenuItem(text = { Text("Por nombre") }, onClick = { sortBySize = false; showFilters = false })
                }
            }
        }
        Text(
            text = "${filtered.size} apps · ${Fmt.size(filtered.sumOf { it.totalBytes })}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                AppRow(
                    app = app,
                    isFrozen = app.packageName in frozen,
                    onOpenDetail = onOpenDetail,
                    onAddToCategory = onAddToCategory
                )
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    isFrozen: Boolean,
    onOpenDetail: (String) -> Unit,
    onAddToCategory: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }

    ToolboxCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpenDetail(app.packageName) }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(app.packageName, 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    app.label,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    app.sizeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = {
                scope.launch {
                    val res = AppRepository.setFrozen(context, app.packageName, !isFrozen)
                    if (res.ok) toast(context, if (isFrozen) "Descongelada" else "Congelada")
                    else toast(context, res.out.take(80))
                }
            }) {
                Icon(
                    Icons.Filled.AcUnit,
                    contentDescription = "Congelar",
                    tint = if (isFrozen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.Filled.MoreVert, "Opciones")
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(
                        text = { Text("Ver detalle") },
                        leadingIcon = { Icon(Icons.Filled.Info, null) },
                        onClick = { menu = false; onOpenDetail(app.packageName) }
                    )
                    DropdownMenuItem(
                        text = { Text("Añadir a categoría") },
                        leadingIcon = { Icon(Icons.Filled.PlaylistAdd, null) },
                        onClick = { menu = false; onAddToCategory(app.packageName) }
                    )
                    DropdownMenuItem(
                        text = { Text(if (isFrozen) "Descongelar" else "Congelar") },
                        leadingIcon = { Icon(Icons.Filled.AcUnit, null) },
                        onClick = {
                            menu = false
                            scope.launch {
                                val res = AppRepository.setFrozen(context, app.packageName, !isFrozen)
                                if (res.ok) toast(context, if (isFrozen) "Descongelada" else "Congelada")
                                else toast(context, res.out.take(80))
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Forzar cierre") },
                        leadingIcon = { Icon(Icons.Filled.Close, null) },
                        onClick = {
                            menu = false
                            scope.launch {
                                val res = AppRepository.forceStop(app.packageName)
                                toast(context, if (res.ok) "Cerrada" else res.out.take(80))
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Exportar APK") },
                        leadingIcon = { Icon(Icons.Filled.FileDownload, null) },
                        onClick = {
                            menu = false
                            scope.launch {
                                val msg = AppRepository.exportApk(context, app.packageName)
                                toast(context, msg)
                            }
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Limpiar datos") },
                        leadingIcon = { Icon(Icons.Filled.CleaningServices, null) },
                        onClick = {
                            menu = false
                            scope.launch {
                                val res = com.kaely22.toolbox.core.Shell.run("pm clear ${app.packageName}")
                                toast(context, if (res.ok) "Datos limpios" else res.out.take(80))
                            }
                        }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Desinstalar (user 0)") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = {
                            menu = false
                            scope.launch {
                                val res = AppRepository.uninstallUser(context, app.packageName)
                                toast(context, if (res.ok) "Desinstalada" else res.out.take(80))
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FreezerTab(categories: Map<String, List<String>>, apps: List<AppEntry>, frozen: Set<String>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val byPkg = remember(apps) { apps.associateBy { it.packageName } }
    val names = remember(categories) { categories.keys.toList() }

    if (names.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                "No hay categorías. Usa el botón + para crear una.",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(names, key = { it }) { name ->
            val pkgs = categories[name] ?: emptyList()
            val entries = remember(pkgs, byPkg) { pkgs.mapNotNull { byPkg[it] }.sortedBy { it.label.lowercase() } }
            CategoryCard(
                name = name,
                pkgs = pkgs,
                entries = entries,
                frozen = frozen,
                onFreezeAll = {
                    scope.launch {
                        var ok = 0
                        for (p in pkgs) {
                            if (AppRepository.setFrozen(context, p, true).ok) ok++
                        }
                        toast(context, "Congeladas: $ok/${pkgs.size}")
                    }
                },
                onUnfreezeAll = {
                    scope.launch {
                        var ok = 0
                        for (p in pkgs) {
                            if (AppRepository.setFrozen(context, p, false).ok) ok++
                        }
                        toast(context, "Descongeladas: $ok/${pkgs.size}")
                    }
                }
            )
        }
    }
}

@Composable
private fun CategoryCard(
    name: String,
    pkgs: List<String>,
    entries: List<AppEntry>,
    frozen: Set<String>,
    onFreezeAll: () -> Unit,
    onUnfreezeAll: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "${pkgs.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, null)
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Congelar todas") }, onClick = { menu = false; onFreezeAll() })
                        DropdownMenuItem(text = { Text("Descongelar todas") }, onClick = { menu = false; onUnfreezeAll() })
                        HorizontalDivider()
                        DropdownMenuItem(text = { Text("Renombrar") }, onClick = { menu = false; showRename = true })
                        DropdownMenuItem(text = { Text("Eliminar categoría") }, onClick = { menu = false; showDelete = true })
                    }
                }
            }

            if (entries.isEmpty()) {
                Text(
                    "Vacía. Añade apps desde la pestaña Apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(2),
                    modifier = Modifier.height(150.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(entries, key = { it.packageName }) { app ->
                        val isFrozen = app.packageName in frozen
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(68.dp)
                        ) {
                            Box {
                                ToolboxCard(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                    onClick = {
                                        scope.launch {
                                            val res = AppRepository.setFrozen(context, app.packageName, !isFrozen)
                                            if (!res.ok) toast(context, res.out.take(80))
                                        }
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier.size(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppIcon(app.packageName, 34.dp)
                                        if (isFrozen) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    Icons.Filled.Cancel,
                                    contentDescription = "Quitar",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable {
                                            AppRepository.removeFromCategory(context, name, app.packageName)
                                        }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                app.label,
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

    if (showRename) {
        var newName by remember { mutableStateOf(name) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Renombrar categoría") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nuevo nombre") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    AppRepository.renameCategory(context, name, newName.trim())
                    showRename = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text("Eliminar categoría") },
            text = { Text("¿Eliminar '$name'? Las apps no se borran, solo se quitan de la lista.") },
            confirmButton = {
                TextButton(onClick = {
                    AppRepository.deleteCategory(context, name)
                    showDelete = false
                }) { Text("Eliminar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text("Cancelar") }
            }
        )
    }
}
