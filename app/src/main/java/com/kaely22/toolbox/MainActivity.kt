package com.kaely22.toolbox

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kaely22.toolbox.ui.*
import com.kaely22.toolbox.utils.ShizukuHelper
import java.util.Locale

@Composable
fun ToolboxTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val colorScheme = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> darkColorScheme()
        else -> lightColorScheme()
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val systemTheme = isSystemInDarkTheme()
            var isDarkTheme by remember { mutableStateOf(systemTheme) }
            ToolboxTheme(darkTheme = isDarkTheme) {
                MainAppScreen(isDarkTheme = isDarkTheme, onToggleTheme = { isDarkTheme = !isDarkTheme })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(isDarkTheme: Boolean, onToggleTheme: () -> Unit) {
    val navController = rememberNavController()
    val appManagerViewModel: AppManagerViewModel = viewModel()

    val items = listOf(
        Triple("Inicio", Icons.Outlined.Home, "home"),
        Triple("Herramientas", Icons.Outlined.Build, "tools"),
        Triple("Ajustes", Icons.Outlined.Settings, "settings")
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { (title, icon, route) ->
                    NavigationBarItem(
                        icon = { Icon(icon, contentDescription = title) },
                        label = { Text(title) },
                        selected = currentDestination?.hierarchy?.any { it.route == route } == true,
                        onClick = {
                            navController.navigate(route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = false 
                            }
                        }
                    )
                }
            }
        }
    ) { padding ->
        NavHost(navController = navController, startDestination = "home", modifier = Modifier.padding(padding)) {
            composable("home") { HomeScreen(navController) }
            composable("tools") { ToolsScreen(navController) }
            composable("settings") { SettingsScreen(navController, isDarkTheme, onToggleTheme) }
            composable("permissions") { PermissionsScreen(onBack = { navController.popBackStack() }) } // NUEVA RUTA
            composable("terminal") { TerminalScreen(onBack = { navController.popBackStack() }) }
            composable("app_manager") { 
                AppManagerScreen(
                    viewModel = appManagerViewModel,
                    onBack = { navController.popBackStack() }, 
                    onNavigateToDetail = { pkg -> navController.navigate("app_detail/$pkg") }
                ) 
            }
            composable("app_detail/{pkg}") { backStackEntry ->
                val pkg = backStackEntry.arguments?.getString("pkg") ?: ""
                AppDetailScreen(packageName = pkg, onBack = { navController.popBackStack() })
            }
            composable("sys_actions") { SystemActionsScreen(onBack = { navController.popBackStack() }) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: androidx.navigation.NavController) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val isShizukuReady = remember { ShizukuHelper.isReady() }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("Toolbox", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(scrollState).padding(16.dp)) {
            if (!isShizukuReady) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Text("Shizuku no está activo. Los módulos avanzados fallarán.", modifier = Modifier.padding(16.dp))
                }
            }

            Text("Información Detallada", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            DetailedDeviceInfo(context)
            Spacer(modifier = Modifier.height(24.dp))
            Text("Accesos Rápidos", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CompactToolItem(ToolItem("Terminal", "Comandos shell con Shizuku", Icons.Filled.Terminal, false)) { navController.navigate("terminal") }
                CompactToolItem(ToolItem("Gestor de Apps", "Buscar, congelar, cerrar y desinstalar", Icons.Filled.Apps, false)) { navController.navigate("app_manager") }
                CompactToolItem(ToolItem("Acciones de Sistema", "Reiniciar, Apagar, Recovery", Icons.Filled.PowerSettingsNew, false)) { navController.navigate("sys_actions") }
            }
        }
    }
}

@Composable
fun DetailedDeviceInfo(context: Context) {
    val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val batteryPct = if (level != -1 && scale != -1) (level * 100 / scale.toFloat()).toInt() else 0
    val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memoryInfo = ActivityManager.MemoryInfo()
    activityManager.getMemoryInfo(memoryInfo)
    val totalRam = memoryInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
    val usedRam = totalRam - (memoryInfo.availMem / (1024.0 * 1024.0 * 1024.0))
    val stat = StatFs(Environment.getDataDirectory().path)
    val totalStorage = (stat.blockCountLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)
    val usedStorage = totalStorage - ((stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0))
    val metrics = context.resources.displayMetrics
    val screenRes = "${metrics.widthPixels} x ${metrics.heightPixels}"
    val cpuCores = Runtime.getRuntime().availableProcessors().toString()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniCard(Modifier.weight(1f), "Modelo", Build.MODEL, Icons.Outlined.Smartphone)
            InfoMiniCard(Modifier.weight(1f), "Android", Build.VERSION.RELEASE, Icons.Outlined.Android)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniCard(Modifier.weight(1f), "Batería", "$batteryPct%", Icons.Outlined.BatteryFull)
            InfoMiniCard(Modifier.weight(1f), "Pantalla", screenRes, Icons.Outlined.AspectRatio)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniCard(Modifier.weight(1f), "RAM", String.format(Locale.US, "%.1f / %.1f GB", usedRam, totalRam), Icons.Outlined.Memory)
            InfoMiniCard(Modifier.weight(1f), "Almacenamiento", String.format(Locale.US, "%.1f GB Libre", totalStorage - usedStorage), Icons.Outlined.Storage)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InfoMiniCard(Modifier.weight(1f), "Núcleos CPU", cpuCores, Icons.Outlined.DeveloperBoard)
            InfoMiniCard(Modifier.weight(1f), "Arquitectura", Build.SUPPORTED_ABIS[0], Icons.Outlined.Memory)
        }
    }
}

@Composable
fun InfoMiniCard(modifier: Modifier = Modifier, label: String, value: String, icon: ImageVector) {
    ElevatedCard(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
fun CompactToolItem(tool: ToolItem, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(tool.icon, contentDescription = tool.title, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = tool.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(text = tool.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Ir", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToolsScreen(navController: androidx.navigation.NavController) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Herramientas", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            CompactToolItem(ToolItem("Terminal", "Comandos shell", Icons.Filled.Terminal, false)) { navController.navigate("terminal") }
            Spacer(modifier = Modifier.height(8.dp))
            CompactToolItem(ToolItem("Gestor de Apps", "Congelar, cerrar, desinstalar", Icons.Filled.Apps, false)) { navController.navigate("app_manager") }
            Spacer(modifier = Modifier.height(8.dp))
            CompactToolItem(ToolItem("Acciones de Sistema", "Reboot & Power", Icons.Filled.PowerSettingsNew, false)) { navController.navigate("sys_actions") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(navController: androidx.navigation.NavController, isDarkTheme: Boolean, onToggleTheme: () -> Unit) {
    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Ajustes", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            
            // BOTÓN DE PERMISOS AÑADIDO AQUÍ
            ElevatedCard(onClick = { navController.navigate("permissions") }, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Permisos de la App", fontWeight = FontWeight.Bold)
                }
            }

            ElevatedCard(onClick = onToggleTheme, modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode, contentDescription = null)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Cambiar a Tema ${if (isDarkTheme) "Claro" else "Oscuro"}")
                }
            }
        }
    }
}

data class ToolItem(val title: String, val description: String, val icon: ImageVector, val isComingSoon: Boolean, val onClick: () -> Unit = {})
