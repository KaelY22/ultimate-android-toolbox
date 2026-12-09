package com.kaely22.toolbox.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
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

data class AppModel(
    val packageName: String,
    val appName: String,
    val isSystem: Boolean,
    val apkSizeMb: Long,
    val bitmapIcon: android.graphics.Bitmap?
)

class AppManagerViewModel : ViewModel() {
    var allApps = mutableStateListOf<AppModel>()
    var frozenApps = mutableStateListOf<String>()
    var config = mutableStateOf(GlobalConfig())
    var isLoading = mutableStateOf(true)

    fun loadData(context: Context) {
        viewModelScope.launch {
            isLoading.value = true
            withContext(Dispatchers.IO) {
                val conf = ConfigManager.loadConfig(context)
                config.value = conf

                // Sincronizar congelados reales con Shizuku
                if (ShizukuHelper.isReady()) {
                    val disabled = ShizukuHelper.getDisabledApps()
                    conf.frozenApps.clear()
                    conf.frozenApps.addAll(disabled)
                    ConfigManager.saveConfig(context, conf)
                }
                frozenApps.clear()
                frozenApps.addAll(conf.frozenApps)

                val pm = context.packageManager
                val apps = pm.getInstalledApplications(PackageManager.GET_META_DATA).map {
                    val apkPath = it.sourceDir
                    val size = File(apkPath).length() / (1024 * 1024)
                    AppModel(
                        packageName = it.packageName,
                        appName = pm.getApplicationLabel(it).toString(),
                        isSystem = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                        apkSizeMb = size,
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
        config.value = conf.copy() // Trigger recomposition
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
