package com.kaely22.toolbox.data

import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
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
    val apkPath: String,
    val critical: Boolean
) {
    val totalBytes: Long get() = apkBytes + dataBytes + cacheBytes + extBytes
    val sizeText: String get() = Fmt.size(totalBytes)
}

data class RemovedEntry(
    val packageName: String,
    val label: String,
    val isSystem: Boolean
)

private data class RawStats(val app: Long, val data: Long, val cache: Long, val ext: Long)

private val CRITICAL_PACKAGES = setOf(
    "android",
    "com.android.systemui",
    "com.android.settings",
    "com.android.phone",
    "com.android.server.telecom",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.android.bluetooth",
    "com.android.networkstack"
)

object AppRepository {
    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps

    private val _frozen = MutableStateFlow<Set<String>>(emptySet())
    val frozen: StateFlow<Set<String>> = _frozen

    private val _disabled = MutableStateFlow<Set<String>>(emptySet())
    val disabled: StateFlow<Set<String>> = _disabled

    private val _firewall = MutableStateFlow<Set<String>>(emptySet())
    val firewall: StateFlow<Set<String>> = _firewall

    private val _removed = MutableStateFlow<List<RemovedEntry>>(emptyList())
    val removed: StateFlow<List<RemovedEntry>> = _removed

    private val _categories = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val categories: StateFlow<Map<String, List<String>>> = _categories

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading

    private val mutex = Mutex()
    private var loaded = false
    private var loadedWithShizuku = false
    private var config = ToolboxConfig()

    fun entry(packageName: String): AppEntry? = _apps.value.find { it.packageName == packageName }

    private fun homePackage(context: Context): String? = try {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
    } catch (e: Exception) {
        null
    }

    private fun isCriticalPackage(self: String, pkg: String, home: String?): Boolean =
        pkg == self || pkg in CRITICAL_PACKAGES || pkg == home

    fun isCritical(context: Context, pkg: String): Boolean =
        isCriticalPackage(context.packageName, pkg, homePackage(context))

    private fun needsReload(force: Boolean): Boolean =
        force || (ShizukuState.ready.value && !loadedWithShizuku)

    suspend fun load(context: Context, force: Boolean = false) {
        if (loaded && !needsReload(force)) return
        mutex.withLock {
            if (loaded && !needsReload(force)) return
            _loading.value = true
            try {
                withContext(Dispatchers.IO) {
                    config = Config.load(context)
                    publishConfig()
                }
                withContext(Dispatchers.IO) {
                    _apps.value = readApps(context)
                    _removed.value = readRemoved(context, _apps.value)
                    refreshFrozen(context)
                    applyFirewall()
                }
                loadedWithShizuku = ShizukuState.ready.value
            } finally {
                _loading.value = false
                loaded = true
            }
        }
    }

    private fun publishConfig() {
        _categories.value = config.categories.mapValues { it.value.toList() }
        _frozen.value = config.frozen.toSet()
        _firewall.value = config.firewall.toSet()
    }

    private fun applyFirewall() {
        if (!ShizukuState.ready.value) return
        val blocked = config.firewall.toSet()
        if (blocked.isEmpty()) return
        val cmds = ArrayList<String>()
        cmds.add("cmd connectivity set-chain3-enabled true")
        blocked.forEach { cmds.add("cmd connectivity set-package-networking-enabled false $it") }
        Shell.run(cmds.joinToString(" ; "), timeoutSeconds = 10L + blocked.size * 2L)
    }

    suspend fun setFirewall(context: Context, pkg: String, blocked: Boolean): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val cmd = if (blocked) {
            "cmd connectivity set-chain3-enabled true ; cmd connectivity set-package-networking-enabled false $pkg"
        } else {
            "cmd connectivity set-package-networking-enabled true $pkg"
        }
        val res = withContext(Dispatchers.IO) { Shell.run(cmd) }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        if (!ok) return ShellResult(false, res.out.ifBlank { "Error" })
        if (blocked) {
            config.firewall.add(pkg)
        } else {
            config.firewall.remove(pkg)
        }
        if (config.firewall.isEmpty()) {
            withContext(Dispatchers.IO) { Shell.run("cmd connectivity set-chain3-enabled false") }
        }
        withContext(Dispatchers.IO) { Config.save(context, config) }
        _firewall.value = config.firewall.toSet()
        return ShellResult(true, res.out)
    }

    private fun queryDisabled(): Set<String>? {
        val res = Shell.run("pm list packages -d")
        if (!res.ok) return null
        return res.lines
            .filter { it.startsWith("package:") }
            .map { it.removePrefix("package:").trim() }
            .toSet()
    }

    private fun refreshFrozen(context: Context) {
        val own = config.frozen.toSet()
        if (!ShizukuState.ready.value) {
            _frozen.value = own
            _disabled.value = emptySet()
            return
        }
        val disabledNow = queryDisabled()
        if (disabledNow == null) {
            _frozen.value = own
            _disabled.value = emptySet()
            return
        }
        val frozenNow = own.intersect(disabledNow)
        val other = disabledNow - frozenNow
        if (frozenNow != own) {
            config.frozen.clear()
            config.frozen.addAll(frozenNow)
            Config.save(context, config)
        }
        _frozen.value = frozenNow
        _disabled.value = other
    }

    private fun readApps(context: Context): List<AppEntry> {
        val pm = context.packageManager
        val packages = pm.getInstalledPackages(0)
        val stats = readStats(context, packages.map { it.packageName })
        val home = homePackage(context)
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
                    apkPath = info.sourceDir,
                    critical = isCriticalPackage(context.packageName, pkg, home)
                )
            )
        }
        return result
    }

    private fun readRemoved(context: Context, apps: List<AppEntry>): List<RemovedEntry> {
        val installed = apps.mapTo(HashSet()) { it.packageName }
        val pm = context.packageManager
        val packages = try {
            pm.getInstalledPackages(PackageManager.MATCH_UNINSTALLED_PACKAGES)
        } catch (e: Exception) {
            return emptyList()
        }
        val result = ArrayList<RemovedEntry>()
        for (pi in packages) {
            val pkg = pi.packageName
            if (pkg in installed) continue
            val info = pi.applicationInfo
            val label = try {
                if (info != null) pm.getApplicationLabel(info).toString() else pkg
            } catch (e: Exception) {
                pkg
            }
            result.add(
                RemovedEntry(
                    packageName = pkg,
                    label = label,
                    isSystem = info == null || (info.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                )
            )
        }
        return result.sortedBy { it.label.lowercase() }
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
                    st.externalCacheBytes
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
        if (freeze && isCritical(context, pkg)) return ShellResult(false, "App crítica: no se puede congelar")
        val cmd = if (freeze) "pm disable-user --user 0 $pkg" else "pm enable --user 0 $pkg"
        val res = withContext(Dispatchers.IO) { Shell.run(cmd) }
        val success = res.ok && !res.out.contains("Exception") && !res.out.contains("Error")
        if (success) {
            if (freeze) config.frozen.add(pkg) else config.frozen.remove(pkg)
            withContext(Dispatchers.IO) { Config.save(context, config) }
            _frozen.value = config.frozen.toSet()
            _disabled.value = _disabled.value - pkg
        }
        return ShellResult(success, res.out)
    }

    suspend fun setFrozenMany(context: Context, pkgs: List<String>, freeze: Boolean): Int {
        val candidates = pkgs
            .filter { Shell.isPackage(it) }
            .filter { !freeze || !isCritical(context, it) }
            .distinct()
        if (candidates.isEmpty()) return 0
        val command = candidates.joinToString(" ; ") {
            if (freeze) "pm disable-user --user 0 $it" else "pm enable --user 0 $it"
        }
        val timeout = 20L + candidates.size * 2L
        withContext(Dispatchers.IO) { Shell.run(command, timeoutSeconds = timeout) }
        val disabledNow = withContext(Dispatchers.IO) { queryDisabled() } ?: return 0
        var ok = 0
        if (freeze) {
            for (p in candidates) {
                if (p in disabledNow) {
                    config.frozen.add(p)
                    ok++
                }
            }
        } else {
            for (p in candidates) {
                if (p !in disabledNow && config.frozen.remove(p)) ok++
            }
        }
        withContext(Dispatchers.IO) { Config.save(context, config) }
        _frozen.value = config.frozen.toSet()
        _disabled.value = disabledNow - config.frozen
        return ok
    }

    suspend fun forceStop(pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        return withContext(Dispatchers.IO) { Shell.run("am force-stop $pkg") }
    }

    suspend fun clearData(context: Context, pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val res = withContext(Dispatchers.IO) { Shell.run("pm clear $pkg") }
        val success = res.ok && res.out.contains("Success")
        if (success) load(context, force = true)
        return ShellResult(success, res.out)
    }

    suspend fun uninstall(context: Context, pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        if (isCritical(context, pkg)) return ShellResult(false, "App crítica: no se puede desinstalar")
        val existing = entry(pkg)
        val isSystem = existing?.isSystem ?: try {
            (context.packageManager.getApplicationInfo(pkg, 0).flags and ApplicationInfo.FLAG_SYSTEM) != 0
        } catch (e: Exception) {
            false
        }
        val cmd = if (isSystem) "pm uninstall --user 0 $pkg" else "pm uninstall $pkg"
        val res = withContext(Dispatchers.IO) { Shell.run(cmd) }
        val success = res.ok && res.out.contains("Success")
        if (success) {
            config.frozen.remove(pkg)
            config.categories.values.forEach { it.remove(pkg) }
            withContext(Dispatchers.IO) { Config.save(context, config) }
            _apps.value = _apps.value.filter { it.packageName != pkg }
            _disabled.value = _disabled.value - pkg
            publishConfig()
            if (isSystem) {
                val label = existing?.label ?: pkg
                _removed.value = (_removed.value.filter { it.packageName != pkg } + RemovedEntry(pkg, label, true))
                    .sortedBy { it.label.lowercase() }
            }
        }
        return ShellResult(success, res.out)
    }

    suspend fun restoreApp(context: Context, pkg: String): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val res = withContext(Dispatchers.IO) { Shell.run("pm install-existing --user 0 $pkg") }
        val success = res.ok && !res.out.contains("Failure") && !res.out.contains("Exception")
        if (success) load(context, force = true)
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

    private suspend fun saveAndPublish(context: Context) {
        withContext(Dispatchers.IO) { Config.save(context, config) }
        publishConfig()
    }

    suspend fun createCategory(context: Context, name: String) {
        if (name.isBlank() || config.categories.containsKey(name)) return
        config.categories[name] = mutableListOf()
        saveAndPublish(context)
    }

    suspend fun renameCategory(context: Context, oldName: String, newName: String) {
        if (newName.isBlank() || oldName == newName) return
        val apps = config.categories.remove(oldName) ?: return
        config.categories[newName] = apps
        saveAndPublish(context)
    }

    suspend fun deleteCategory(context: Context, name: String) {
        config.categories.remove(name)
        saveAndPublish(context)
    }

    suspend fun addToCategory(context: Context, category: String, pkg: String) {
        val list = config.categories.getOrPut(category) { mutableListOf() }
        if (!list.contains(pkg)) list.add(pkg)
        saveAndPublish(context)
    }

    suspend fun removeFromCategory(context: Context, category: String, pkg: String) {
        config.categories[category]?.remove(pkg)
        saveAndPublish(context)
    }
}
