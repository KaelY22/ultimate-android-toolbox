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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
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
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.kaely22.toolbox.core.ShizukuState
import com.kaely22.toolbox.data.AppEntry
import com.kaely22.toolbox.data.AppRepository
import com.kaely22.toolbox.data.RemovedEntry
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
    val disabled by AppRepository.disabled.collectAsState()
    val removed by AppRepository.removed.collectAsState()
    val categories by AppRepository.categories.collectAsState()
    val loading by AppRepository.loading.collectAsState()
    val ready by ShizukuState.ready.collectAsState()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var sortBySize by rememberSaveable { mutableStateOf(true) }
    val listState = rememberLazyListState()
    val freezerState = rememberLazyListState()
    var showCreateCategory by remember { mutableStateOf(false) }
    var addToCategoryPkg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(ready) { AppRepository.load(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Gestor de apps") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Volver") }
                },
                actions = {
                    if (loading) {
                        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    } else {
                        IconButton(onClick = {
                            scope.launch {
                                AppRepository.load(context, force = true)
                                toast(context, "Actualizado")
                            }
                        }) { Icon(Icons.Filled.Refresh, "Recargar") }
                    }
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
                            disabled = disabled,
                            removed = removed,
                            listState = listState,
                            query = query,
                            onQuery = { query = it },
                            filter = filter,
                            onFilter = { filter = it },
                            sortBySize = sortBySize,
                            onSort = { sortBySize = it },
                            onOpenDetail = onOpenDetail,
                            onAddToCategory = { addToCategoryPkg = it }
                        )
                    }
                } else {
                    FreezerTab(
                        categories = categories,
                        apps = apps,
                        frozen = frozen,
                        disabled = disabled,
                        listState = freezerState
                    )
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
                    val trimmed = name.trim()
                    if (trimmed.isNotEmpty()) {
                        scope.launch { AppRepository.createCategory(context, trimmed) }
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
                            val included = categories[name]?.contains(addPkg) == true
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        scope.launch {
                                            AppRepository.addToCategory(context, name, addPkg)
                                            toast(context, "Añadido a $name")
                                        }
                                        addToCategoryPkg = null
                                    }
                                    .padding(vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = name, modifier = Modifier.weight(1f))
                                if (included) {
                                    Icon(Icons.Filled.Check, "Ya incluida", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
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
    disabled: Set<String>,
    removed: List<RemovedEntry>,
    listState: LazyListState,
    query: String,
    onQuery: (String) -> Unit,
    filter: Int,
    onFilter: (Int) -> Unit,
    sortBySize: Boolean,
    onSort: (Boolean) -> Unit,
    onOpenDetail: (String) -> Unit,
    onAddToCategory: (String) -> Unit
) {
    var showFilters by remember { mutableStateOf(false) }

    val filtered = remember(apps, query, filter, sortBySize, frozen, disabled) {
        val q = query.trim()
        apps.asSequence()
            .filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
            .filter {
                when (filter) {
                    1 -> !it.isSystem
                    2 -> it.isSystem
                    3 -> it.packageName in frozen
                    4 -> it.packageName in disabled
                    else -> true
                }
            }
            .let { seq ->
                if (sortBySize) seq.sortedByDescending { it.totalBytes }
                else seq.sortedBy { it.label.lowercase() }
            }
            .toList()
    }

    val filteredRemoved = remember(removed, query, filter) {
        if (filter != 5) emptyList()
        else {
            val q = query.trim()
            removed.filter { it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQuery,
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
                    DropdownMenuItem(text = { Text(if (filter == 0) "✓ Todas" else "Todas") }, onClick = { onFilter(0); showFilters = false })
                    DropdownMenuItem(text = { Text(if (filter == 1) "✓ Solo usuario" else "Solo usuario") }, onClick = { onFilter(1); showFilters = false })
                    DropdownMenuItem(text = { Text(if (filter == 2) "✓ Solo sistema" else "Solo sistema") }, onClick = { onFilter(2); showFilters = false })
                    DropdownMenuItem(text = { Text(if (filter == 3) "✓ Congeladas" else "Congeladas") }, onClick = { onFilter(3); showFilters = false })
                    DropdownMenuItem(text = { Text(if (filter == 4) "✓ Deshabilitadas" else "Deshabilitadas") }, onClick = { onFilter(4); showFilters = false })
                    DropdownMenuItem(text = { Text(if (filter == 5) "✓ Desinstaladas" else "Desinstaladas") }, onClick = { onFilter(5); showFilters = false })
                    HorizontalDivider()
                    DropdownMenuItem(text = { Text(if (sortBySize) "✓ Por tamaño" else "Por tamaño") }, onClick = { onSort(true); showFilters = false })
                    DropdownMenuItem(text = { Text(if (!sortBySize) "✓ Por nombre" else "Por nombre") }, onClick = { onSort(false); showFilters = false })
                }
            }
        }
        Text(
            text = if (filter == 5) "${filteredRemoved.size} apps desinstaladas"
            else "${filtered.size} apps · ${Fmt.size(filtered.sumOf { it.totalBytes })}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (filter == 5) {
                if (filteredRemoved.isEmpty()) {
                    item(key = "removed-empty") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "Sin apps desinstaladas",
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                items(filteredRemoved, key = { "removed-${it.packageName}" }) { entry ->
                    RemovedRow(entry)
                }
            } else {
                items(filtered, key = { it.packageName }) { app ->
                    AppRow(
                        app = app,
                        isFrozen = app.packageName in frozen,
                        isDisabled = app.packageName in disabled,
                        onOpenDetail = onOpenDetail,
                        onAddToCategory = onAddToCategory
                    )
                }
            }
            item(key = "spacer") { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun RemovedRow(entry: RemovedEntry) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    ToolboxCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIcon(entry.packageName, 42.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.label,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    entry.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    if (entry.isSystem) "Desinstalada · usuario 0" else "Desinstalada",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
            }
            TextButton(
                onClick = {
                    if (busy) return@TextButton
                    busy = true
                    scope.launch {
                        val res = AppRepository.restoreApp(context, entry.packageName)
                        toast(context, if (res.ok) "Reinstalada" else res.out.take(80))
                        busy = false
                    }
                },
                enabled = !busy
            ) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reinstalar")
                }
            }
        }
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    isFrozen: Boolean,
    isDisabled: Boolean,
    onOpenDetail: (String) -> Unit,
    onAddToCategory: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<String?>(null) }

    val freezeAction: () -> Unit = {
        when {
            isFrozen -> scope.launch {
                val res = AppRepository.setFrozen(context, app.packageName, false)
                toast(context, if (res.ok) "Descongelada" else res.out.take(80))
            }
            isDisabled -> toast(context, "Deshabilitada fuera de Toolbox")
            app.critical -> toast(context, "App crítica: no se puede congelar")
            else -> scope.launch {
                val res = AppRepository.setFrozen(context, app.packageName, true)
                toast(context, if (res.ok) "Congelada" else res.out.take(80))
            }
        }
    }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        app.sizeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isFrozen) {
                        Text(
                            " · Congelada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else if (isDisabled) {
                        Text(
                            " · Deshabilitada",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }
            IconButton(onClick = freezeAction) {
                Icon(
                    if (isDisabled && !isFrozen) Icons.Filled.Lock else Icons.Filled.AcUnit,
                    contentDescription = "Congelar",
                    tint = when {
                        isFrozen -> MaterialTheme.colorScheme.primary
                        isDisabled -> MaterialTheme.colorScheme.tertiary
                        app.critical -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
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
                    if (isDisabled && !isFrozen) {
                        DropdownMenuItem(
                            text = { Text("Habilitar app") },
                            leadingIcon = { Icon(Icons.Filled.Lock, null) },
                            onClick = { menu = false; confirm = "enable" }
                        )
                    } else {
                        DropdownMenuItem(
                            text = { Text(if (isFrozen) "Descongelar" else if (app.critical) "Congelar (app crítica)" else "Congelar") },
                            leadingIcon = { Icon(Icons.Filled.AcUnit, null) },
                            enabled = isFrozen || !app.critical,
                            onClick = { menu = false; freezeAction() }
                        )
                    }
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
                        onClick = { menu = false; confirm = "clear" }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(if (app.isSystem) "Desinstalar (usuario 0)" else "Desinstalar") },
                        leadingIcon = { Icon(Icons.Filled.Delete, null) },
                        onClick = {
                            menu = false
                            if (app.critical) toast(context, "App crítica: no se puede desinstalar")
                            else confirm = "uninstall"
                        }
                    )
                }
            }
        }
    }

    when (confirm) {
        "clear" -> ConfirmDialog(
            title = "Limpiar datos",
            text = "Se borrarán todos los datos de ${app.label}. La app no se desinstala.",
            confirmLabel = "Limpiar",
            danger = true,
            onConfirm = {
                scope.launch {
                    val res = AppRepository.clearData(context, app.packageName)
                    toast(context, if (res.ok) "Datos limpios" else res.out.take(80))
                }
            },
            onDismiss = { confirm = null }
        )
        "uninstall" -> ConfirmDialog(
            title = "Desinstalar",
            text = if (app.isSystem) "Se desinstalará ${app.label} para el usuario 0. Podrás recuperarla desde el filtro Desinstaladas."
            else "Se desinstalará ${app.label} por completo, con sus datos.",
            confirmLabel = "Desinstalar",
            danger = true,
            onConfirm = {
                scope.launch {
                    val res = AppRepository.uninstall(context, app.packageName)
                    val msg = when {
                        !res.ok -> res.out.take(80)
                        app.isSystem -> "Desinstalada · recuperable en Desinstaladas"
                        else -> "Desinstalada"
                    }
                    toast(context, msg)
                }
            },
            onDismiss = { confirm = null }
        )
        "enable" -> ConfirmDialog(
            title = "Habilitar app",
            text = "${app.label} está deshabilitada fuera de Toolbox. ¿Habilitarla?",
            confirmLabel = "Habilitar",
            onConfirm = {
                scope.launch {
                    val res = AppRepository.setFrozen(context, app.packageName, false)
                    toast(context, if (res.ok) "Habilitada" else res.out.take(80))
                }
            },
            onDismiss = { confirm = null }
        )
    }
}

@Composable
private fun FreezerTab(
    categories: Map<String, List<String>>,
    apps: List<AppEntry>,
    frozen: Set<String>,
    disabled: Set<String>,
    listState: LazyListState
) {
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
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(names, key = { it }) { name ->
            val pkgs = categories[name] ?: emptyList()
            val skipped = pkgs.count { it !in frozen && it !in disabled && AppRepository.isCritical(context, it) }
            CategoryCard(
                name = name,
                pkgs = pkgs,
                byPkg = byPkg,
                frozen = frozen,
                disabled = disabled,
                onFreezeAll = {
                    val target = pkgs.filter {
                        it !in frozen && it !in disabled && !AppRepository.isCritical(context, it)
                    }
                    scope.launch {
                        val ok = AppRepository.setFrozenMany(context, target, true)
                        val extra = if (skipped > 0) " · $skipped críticas" else ""
                        toast(context, "Congeladas: $ok/${target.size}$extra")
                    }
                },
                onUnfreezeAll = {
                    val target = pkgs.filter { it in frozen }
                    scope.launch {
                        val ok = AppRepository.setFrozenMany(context, target, false)
                        toast(context, "Descongeladas: $ok/${target.size}")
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
    byPkg: Map<String, AppEntry>,
    frozen: Set<String>,
    disabled: Set<String>,
    onFreezeAll: () -> Unit,
    onUnfreezeAll: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    val sortedPkgs = remember(pkgs, byPkg) {
        pkgs.sortedBy { byPkg[it]?.label?.lowercase() ?: it.lowercase() }
    }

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

            if (pkgs.isEmpty()) {
                Text(
                    "Vacía. Añade apps desde la pestaña Apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                LazyHorizontalGrid(
                    rows = GridCells.Fixed(2),
                    modifier = Modifier.height(164.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(sortedPkgs, key = { it }) { pkg ->
                        val app = byPkg[pkg]
                        val isFrozen = pkg in frozen
                        val isDisabled = pkg in disabled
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
                                        when {
                                            isFrozen -> scope.launch {
                                                val res = AppRepository.setFrozen(context, pkg, false)
                                                if (!res.ok) toast(context, res.out.take(80))
                                            }
                                            isDisabled -> toast(context, "Deshabilitada fuera de Toolbox")
                                            app?.critical == true || AppRepository.isCritical(context, pkg) ->
                                                toast(context, "App crítica: no se puede congelar")
                                            else -> scope.launch {
                                                val res = AppRepository.setFrozen(context, pkg, true)
                                                if (!res.ok) toast(context, res.out.take(80))
                                            }
                                        }
                                    }
                                ) {
                                    Box(
                                        modifier = Modifier.size(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppIcon(pkg, 34.dp)
                                        if (isFrozen) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.55f))
                                            )
                                        } else if (isDisabled) {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f))
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surface)
                                        .clickable {
                                            scope.launch { AppRepository.removeFromCategory(context, name, pkg) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Quitar",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                app?.label ?: pkg.substringAfterLast('.'),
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
                    val trimmed = newName.trim()
                    if (trimmed.isNotEmpty()) {
                        scope.launch { AppRepository.renameCategory(context, name, trimmed) }
                    }
                    showRename = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancelar") }
            }
        )
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Eliminar categoría",
            text = "¿Eliminar '$name'? Las apps no se borran, solo se quitan de la lista.",
            confirmLabel = "Eliminar",
            danger = true,
            onConfirm = {
                scope.launch { AppRepository.deleteCategory(context, name) }
            },
            onDismiss = { showDelete = false }
        )
    }
}
