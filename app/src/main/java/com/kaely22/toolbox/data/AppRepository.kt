package com.kaely22.toolbox.data

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Process
import android.os.storage.StorageManager
import com.kaely22.toolbox.core.Fmt
import com.kaely22.toolbox.core.Shell
import com.kaely22.toolbox.core.ShellResult
import com.kaely22.toolbox.core.ShizukuState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class AppEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean,
    val uid: Int,
    val versionName: String,
    val apkBytes: Long,
    val dataBytes: Long,
    val cacheBytes: Long,
    val extBytes: Long,
    val installedAt: Long,
    val updatedAt: Long,
    val targetSdk: Int,
    val apkPath: String
) {
    val totalBytes: Long get() = apkBytes + dataBytes + cacheBytes + extBytes
    val sizeText: String get() = Fmt.size(totalBytes)
}

private data class RawStats(val app: Long, val data: Long, val cache: Long, val ext: Long)

object AppRepository {
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val _frozen = MutableStateFlow<Set<String>>(emptySet())
    val frozen: StateFlow<Set<String>> = _frozen

    private val _categories = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val categories: StateFlow<Map<String, List<String>>> = _categories

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading

    private val mutex = Mutex()
    private var loaded = false
    private var config = ToolboxConfig()

    fun entry(packageName: String): AppEntry? = _apps.value.find { it.packageName == packageName }

    suspend fun load(context: Context, force: Boolean = false) {
        if (loaded && !force) return
        mutex.withLock {
            if (loaded && !force) return
            _loading.value = true
            try {
                withContext(Dispatchers.IO) {
                    config = Config.load(context)
                    publishConfig()
                    _apps.value = readApps(context)
                    refreshFrozen()
                }
            } finally {
                _loading.value = false
                loaded = true
            }
        }
    }

    private fun publishConfig() {
        _categories.value = config.categories.mapValues { it.value.toList() }
        _frozen.value = config.frozen.toSet()
    }

    private fun refreshFrozen() {
        if (!ShizukuState.ready.value) {
            _frozen.value = config.frozen.toSet()
            return
        }
        val res = Shell.run("pm list packages -d")
        if (!res.ok) {
            _frozen.value = config.frozen.toSet()
            return
        }
        val disabled = res.lines
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()
        config.frozen.clear()
        config.frozen.addAll(disabled)
        _frozen.value = disabled
    }

    private fun readApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(0)
        val stats = readStats(context, packages.map { it.packageName })
        val result = ArrayList<AppEntry>(packages.size)
        for (pi in packages) {
            val info = pi.applicationInfo ?: continue
            val pkg = pi.packageName
            val st = stats[pkg]
            val apkSize = st?.app?.takeIf { it > 0 } ?: File(info.sourceDir).length()
            val label = try {
                pm.getApplicationLabel(info).toString()
            } catch (e: Exception) {
                pkg
            }
            result.add(
                AppEntry(
                    packageName = pkg,
                    label = label,
                    isSystem = (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    uid = info.uid,
                    versionName = pi.versionName ?: "",
                    apkBytes = apkSize,
                    dataBytes = st?.data ?: 0L,
                    cacheBytes = st?.cache ?: 0L,
                    extBytes = st?.ext ?: 0L,
                    installedAt = pi.firstInstallTime,
                    updatedAt = pi.lastUpdateTime,
                    targetSdk = info.targetSdkVersion,
                    apkPath = info.sourceDir
                )
            )
        }
        return result
    }

    private fun readStats(context: Context, names: List<String>): Map<String, RawStats> {
        val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as? StorageStatsManager
            ?: return dumpsysStats()
        var map = queryAll(ssm, names)
        if (map.isEmpty() && ShizukuState.ready.value) {
            Shell.run("appops set ${context.packageName} GET_USAGE_STATS allow")
            map = queryAll(ssm, names)
        }
        if (map.isEmpty()) map = dumpsysStats()
        return map
    }

    private fun queryAll(ssm: StorageStatsManager, names: List<String>): Map<String, RawStats> {
        val out = HashMap<String, RawStats>()
        for (pkg in names) {
            try {
                val st = ssm.queryStatsForPackage(StorageManager.UUID_DEFAULT, pkg, Process.myUserHandle())
                out[pkg] = RawStats(
                    st.appBytes,
                    st.dataBytes,
                    st.cacheBytes,
                    st.externalDataBytes + st.externalCacheBytes
                )
            } catch (e: SecurityException) {
                break
            } catch (e: Throwable) {
            }
        }
        return out
    }

    private fun dumpsysStats(): Map<String, RawStats> {
        val out = HashMap<String, RawStats>()
        val res = Shell.run("dumpsys diskstats")
        if (!res.ok) return out
        for (line in res.lines) {
            if (!line.startsWith("Package:")) continue
            val parts = line.removePrefix("Package:").split(",")
            if (parts.size < 4) continue
            val pkg = parts[0].trim()
            val app = parts[1].trim().toLongOrNull() ?: continue
            val data = parts[2].trim().toLongOrNull() ?: 0L
            val cache = parts[3].trim().toLongOrNull() ?: 0L
            val extData = parts.getOrNull(4)?.trim()?.toLongOrNull() ?: 0L
            val extCache = parts.getOrNull(5)?.trim()?.toLongOrNull() ?: 0L
            out[pkg] = RawStats(app, data, cache, extData + extCache)
        }
        return out
    }

    suspend fun setFrozen(context: Context, pkg: String, freeze: Boolean): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val cmd = if (freeze) "pm disable-user --user 0 $pkg" else "pm enable $pkg"
        val res = withContext(Dispatchers.IO) { Shell.run(cmd) }
        val success = res.ok && !res.out.contains("Exception") && !res.out.contains("Error")
        if (success) {
            if (freeze) config.frozen.add(pkg) else config.frozen.remove(pkg)
            Config.save(context, config)
            _frozen.value = config.frozen.toSet()
        }
        return ShellResult(success, res.out)
    }

    suspend fun forceStop(pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        return withContext(Dispatchers.IO) { Shell.run("am force-stop $pkg") }
    }

    suspend fun uninstallUser(context: Context, pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val res = withContext(Dispatchers.IO) { Shell.run("pm uninstall --user 0 $pkg") }
        val success = res.ok && res.out.contains("Success")
        if (success) {
            config.frozen.remove(pkg)
            config.categories.values.forEach { it.remove(pkg) }
            Config.save(context, config)
            _apps.value = _apps.value.filter { it.packageName != pkg }
            publishConfig()
        }
        return ShellResult(success, res.out)
    }

    suspend fun exportApk(context: Context, pkg: String): String {
        val pm = context.packageManager
        val info = try {
            pm.getApplicationInfo(pkg, 0)
        } catch (e: Exception) {
            return "App no encontrada"
        }
        val label = try {
            pm.getApplicationLabel(info).toString()
        } catch (e: Exception) {
            pkg
        }
        val safe = label.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val dir = "/sdcard/Download/Toolbox/${safe}_$pkg"
        val paths = listOf(info.sourceDir) + (info.splitSourceDirs?.filterNotNull() ?: emptyList())
        val files = paths.joinToString(" ") { "\"$it\"" }
        val res = withContext(Dispatchers.IO) {
            Shell.run("mkdir -p \"$dir\" && cp $files \"$dir/\"")
        }
        return if (res.ok) "Exportado a Descargas/Toolbox/${safe}_$pkg" else res.out
    }

    fun createCategory(context: Context, name: String) {
        if (name.isBlank() || config.categories.containsKey(name)) return
        config.categories[name] = mutableListOf()
        Config.save(context, config)
        publishConfig()
    }

    fun renameCategory(context: Context, oldName: String, newName: String) {
        if (newName.isBlank() || oldName == newName) return
        val apps = config.categories.remove(oldName) ?: return
        config.categories[newName] = apps
        Config.save(context, config)
        publishConfig()
    }

    fun deleteCategory(context: Context, name: String) {
        config.categories.remove(name)
        Config.save(context, config)
        publishConfig()
    }

    fun addToCategory(context: Context, category: String, pkg: String) {
        val list = config.categories.getOrPut(category) { mutableListOf() }
        if (!list.contains(pkg)) list.add(pkg)
        Config.save(context, config)
        publishConfig()
    }

    fun removeFromCategory(context: Context, category: String, pkg: String) {
        config.categories[category]?.remove(pkg)
        Config.save(context, config)
        publishConfig()
    }
}
