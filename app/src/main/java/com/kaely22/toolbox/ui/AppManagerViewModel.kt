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

    var searchQuery = mutableStateOf("")
    var filterMode = mutableIntStateOf(0)
    var sortMode = mutableIntStateOf(0)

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
                // Aseguramos el permiso vía Shizuku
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
                val uuid = StorageManager.UUID_DEFAULT
                val storageStatsManager = context.getSystemService(Context.STORAGE_STATS_SERVICE) as android.app.usage.StorageStatsManager

                val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA).map {
                    var totalSize = 0L
                    try {
                        val stats = storageStatsManager.queryStatsForPackage(uuid, it.packageName, android.os.Process.myUserHandle())
                        totalSize = stats.appBytes + stats.dataBytes + stats.cacheBytes
                    } catch (e: Exception) {
                        // Si falla (algunos dispositivos bloquean la API), usamos Shizuku para sacar el tamaño real
                        val apkSize = File(it.sourceDir).length()
                        val dataDir = "/data/user/0/${it.packageName}"
                        val duResult = ShizukuHelper.executeCommand("du -sb $dataDir 2>/dev/null")
                        val dataSize = duResult.split("\t").firstOrNull()?.trim()?.toLongOrNull() ?: 0L
                        totalSize = apkSize + dataSize
                    }

                    AppModel(
                        packageName = it.packageName,
                        appName = pm.getApplicationLabel(it).toString(),
                        isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        totalSizeBytes = totalSize,
                        sizeText = formatSize(totalSize),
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
