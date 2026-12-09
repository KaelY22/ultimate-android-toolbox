package com.kaely22.toolbox.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.storage.StorageManager
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kaely22.toolbox.utils.ConfigManager
import com.kaely22.toolbox.utils.GlobalConfig
import com.kaely22.toolbox.utils.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class AppModel(
    val packageName: String,
    val appName: String,
    val isSystem: Boolean,
    val totalSizeBytes: Long,
    val sizeText: String,
    val bitmapIcon: android.graphics.Bitmap?
)

class AppManagerViewModel : ViewModel() {
    var allApps = mutableStateListOf<AppModel>()
    var frozenApps = mutableStateListOf<String>()
    var config = mutableStateOf(GlobalConfig())
    var isLoading = mutableStateOf(true)

    // Estados persistentes para la UI
    var searchQuery = mutableStateOf("")
    var filterMode = mutableIntStateOf(0) // 0=Todas, 1=Usuario, 2=Sistema
    var sortMode = mutableIntStateOf(0) // 0=Nombre, 1=Tamaño

    // Función auxiliar para formatear Bytes a MB o GB
    private fun formatSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(Locale.US, "%.2f GB", gb)
            mb >= 1.0 -> String.format(Locale.US, "%.0f MB", mb)
            else -> String.format(Locale.US, "%.0f KB", kb)
        }
    }

    fun loadData(context: Context, forceRefresh: Boolean = false) {
        if (!forceRefresh && allApps.isNotEmpty()) return

        viewModelScope.launch {
            isLoading.value = true
            withContext(Dispatchers.IO) {
                // 1. Darnos el permiso mágico con Shizuku para leer tamaños reales
                if (ShizukuHelper.isReady()) {
                    ShizukuHelper.grantUsageStats(context.packageName)
                }

                val conf = ConfigManager.loadConfig(context)
                config.value = conf

                if (ShizukuHelper.isReady()) {
                    val disabled = ShizukuHelper.getDisabledApps()
                    conf.frozenApps.clear()
                    conf.frozenApps.addAll(disabled)
                    ConfigManager.saveConfig(context, conf)
                }
                frozenApps.clear()
                frozenApps.addAll(conf.frozenApps)

                val pm = context.packageManager
                val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as StorageManager
                val uuid = StorageManager.UUID_DEFAULT

                val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA).map {
                    var totalSize = 0L
                    try {
                        // Intentar obtener el tamaño completo (APK + Data + Cache)
                        val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as android.app.usage.StorageStatsManager
                        val stats = storageStatsManager.queryStatsForPackage(uuid, it.packageName, android.os.Process.myUserHandle())
                        totalSize = stats.appBytes + stats.dataBytes + stats.cacheBytes
                    } catch (e: Exception) {
                        // Si falla, calculamos al menos el APK
                        totalSize = File(it.sourceDir).length()
                    }

                    AppModel(
                        packageName = it.packageName,
                        appName = pm.getApplicationLabel(it).toString(),
                        isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        totalSizeBytes = totalSize,
                        sizeText = formatSize(totalSize), // Usamos el formateador
                        bitmapIcon = try { pm.getApplicationIcon(it).toBitmap(96, 96) } catch (e: Exception) { null }
                    )
                }
                allApps.clear()
                allApps.addAll(apps)
            }
            isLoading.value = false
        }
    }

    fun toggleFreeze(context: Context, pkg: String, freeze: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (freeze) ShizukuHelper.disableApp(pkg) else ShizukuHelper.enableApp(pkg)
                val conf = config.value
                if (freeze) conf.frozenApps.add(pkg) else conf.frozenApps.remove(pkg)
                ConfigManager.saveConfig(context, conf)
                frozenApps.clear()
                frozenApps.addAll(conf.frozenApps)
            }
        }
    }

    fun addToFreezerCategory(context: Context, category: String, pkg: String) {
        val conf = config.value
        val list = conf.freezerCategories.getOrPut(category) { mutableListOf() }
        if (!list.contains(pkg)) list.add(pkg)
        ConfigManager.saveConfig(context, conf)
        config.value = conf.copy()
    }

    fun createCategory(context: Context, name: String) {
        val conf = config.value
        if (!conf.freezerCategories.containsKey(name)) {
            conf.freezerCategories[name] = mutableListOf()
            ConfigManager.saveConfig(context, conf)
            config.value = conf.copy()
        }
    }
}
