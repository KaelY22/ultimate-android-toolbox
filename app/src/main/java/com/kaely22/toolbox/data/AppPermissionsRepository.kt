package com.kaely22.toolbox.data

import android.content.Context
import android.content.pm.PackageManager
import android.content.pm.PermissionInfo
import com.kaely22.toolbox.core.Shell
import com.kaely22.toolbox.core.ShellResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PermissionItem(
    val name: String,
    val label: String,
    val granted: Boolean,
    val runtime: Boolean
)

data class AppOpItem(
    val op: String,
    val mode: String
)

data class AppOpsLoad(
    val ops: List<AppOpItem>,
    val error: String?
)

object AppPermissionsRepository {
    private val OP_REGEX = Regex("^[A-Za-z0-9_:]+$")
    private val PERM_REGEX = Regex("^[A-Za-z0-9_.]+$")
    private val OP_MODES = setOf("allow", "ignore", "deny", "default", "foreground")

    private val OP_ALIASES = mapOf(
        "android.permission.ACCESS_COARSE_LOCATION" to "COARSE_LOCATION",
        "android.permission.ACCESS_FINE_LOCATION" to "FINE_LOCATION",
        "android.permission.POST_NOTIFICATIONS" to "POST_NOTIFICATION"
    )

    private fun opForPermission(perm: String): String =
        OP_ALIASES[perm] ?: perm.substringAfterLast('.')

    private fun humanize(value: String): String =
        value.substringAfterLast(':').split('_').joinToString(" ") { part ->
            part.lowercase().replaceFirstChar { it.uppercase() }
        }

    private fun isRuntime(pm: PackageManager, perm: String): Boolean {
        val info = try {
            pm.getPermissionInfo(perm, 0)
        } catch (e: Exception) {
            null
        } ?: return false
        return (info.protectionLevel and 0xf) == PermissionInfo.PROTECTION_DANGEROUS
    }

    private fun requestedPermissions(context: Context, pkg: String): Array<String>? {
        val pm = context.packageManager
        return try {
            pm.getPackageInfo(pkg, PackageManager.GET_PERMISSIONS).requestedPermissions
        } catch (e: Exception) {
            null
        }
    }

    suspend fun loadPermissions(context: Context, pkg: String): List<PermissionItem> =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val requested = requestedPermissions(context, pkg) ?: return@withContext emptyList()
            val result = ArrayList<PermissionItem>(requested.size)
            for (perm in requested) {
                val info = try {
                    pm.getPermissionInfo(perm, 0)
                } catch (e: Exception) {
                    null
                }
                val runtime = isRuntime(pm, perm)
                val granted = try {
                    pm.checkPermission(perm, pkg) == PackageManager.PERMISSION_GRANTED
                } catch (e: Exception) {
                    false
                }
                val short = perm.substringAfterLast('.')
                val label = try {
                    val raw = info?.loadLabel(pm)?.toString().orEmpty()
                    if (raw.isBlank() || raw == perm || raw == short) humanize(short) else raw
                } catch (e: Exception) {
                    humanize(short)
                }
                result.add(PermissionItem(perm, label, granted, runtime))
            }
            result.sortedWith(
                compareByDescending<PermissionItem> { it.runtime && it.granted }
                    .thenByDescending { it.runtime }
                    .thenBy { it.label.lowercase() }
            )
        }

    suspend fun loadOps(context: Context, pkg: String): AppOpsLoad =
        withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val requested = requestedPermissions(context, pkg) ?: emptyArray()
            val excluded = requested.filter { isRuntime(pm, it) }.map { opForPermission(it) }.toSet()
            val res = Shell.run("cmd appops get $pkg")
            if (!res.ok) return@withContext AppOpsLoad(emptyList(), res.out.ifBlank { "Error" })
            val list = ArrayList<AppOpItem>()
            for (line in res.lines) {
                val text = line.trim().removePrefix("Uid mode:").trim()
                if (text.isEmpty()) continue
                val idx = text.indexOf(':')
                if (idx <= 0) continue
                val op = text.substring(0, idx).trim()
                if (!OP_REGEX.matches(op) || op in excluded) continue
                val mode = text.substring(idx + 1).trim().substringBefore(';').trim().lowercase()
                if (mode.isEmpty()) continue
                list.add(AppOpItem(op, mode))
            }
            val ops = list.distinctBy { it.op }
                .sortedWith(compareBy<AppOpItem> { it.mode == "default" }.thenBy { it.op })
            AppOpsLoad(ops, null)
        }

    suspend fun setPermission(pkg: String, perm: String, grant: Boolean): ShellResult {
        if (!Shell.isPackage(pkg) || !PERM_REGEX.matches(perm)) {
            return ShellResult(false, "Permiso inválido")
        }
        val cmd = if (grant) "pm grant $pkg $perm" else "pm revoke $pkg $perm"
        val res = withContext(Dispatchers.IO) { Shell.run(cmd) }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }

    suspend fun isBackgroundRestricted(uid: Int): Boolean = withContext(Dispatchers.IO) {
        if (uid <= 0) return@withContext false
        val res = Shell.run("cmd netpolicy list restrict-background-blacklist")
        if (!res.ok) return@withContext false
        val idx = res.out.indexOf(':')
        if (idx < 0) return@withContext false
        res.out.substring(idx + 1).split(Regex("\\s+")).any { it.trim() == uid.toString() }
    }

    suspend fun setBackgroundRestricted(uid: Int, restricted: Boolean): ShellResult {
        if (uid <= 0) return ShellResult(false, "UID inválido")
        val action = if (restricted) "add" else "remove"
        val res = withContext(Dispatchers.IO) {
            Shell.run("cmd netpolicy $action restrict-background-blacklist $uid")
        }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }

    suspend fun isBackgroundActivityRestricted(pkg: String): Boolean = withContext(Dispatchers.IO) {
        if (!Shell.isPackage(pkg)) return@withContext false
        val res = Shell.run("cmd appops get $pkg RUN_ANY_IN_BACKGROUND")
        if (!res.ok) return@withContext false
        val line = res.lines.firstOrNull { it.trim().startsWith("RUN_ANY_IN_BACKGROUND:") }
        val mode = line?.substringAfter(':')?.trim()?.lowercase()
        mode == "ignore" || mode == "deny"
    }

    suspend fun setBackgroundActivityRestricted(pkg: String, restricted: Boolean): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val mode = if (restricted) "ignore" else "allow"
        val res = withContext(Dispatchers.IO) {
            Shell.run("cmd appops set $pkg RUN_ANY_IN_BACKGROUND $mode")
        }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }

    suspend fun isBatteryWhitelisted(pkg: String): Boolean = withContext(Dispatchers.IO) {
        if (!Shell.isPackage(pkg)) return@withContext false
        val res = Shell.run("cmd deviceidle whitelist")
        if (!res.ok) return@withContext false
        res.lines.any { line -> line.split(',').any { it.trim() == pkg } }
    }

    suspend fun setBatteryWhitelisted(pkg: String, whitelisted: Boolean): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val prefix = if (whitelisted) "+" else "-"
        val res = withContext(Dispatchers.IO) { Shell.run("cmd deviceidle whitelist $prefix$pkg") }
        val failed = res.out.contains("Unknown package") || res.out.contains("Exception") ||
            res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }

    private const val HIOS_POWER_PKG = "com.transsion.batterylab"
    private const val HIOS_WHITELIST_KEY = "os_whitelist_provider"
    private val PKG_REGEX = Regex("^[A-Za-z0-9_.]+$")

    fun isHios(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(HIOS_POWER_PKG, 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    private suspend fun readHiosWhitelist(): List<String> = withContext(Dispatchers.IO) {
        val res = Shell.run("settings get secure $HIOS_WHITELIST_KEY")
        if (!res.ok) return@withContext emptyList()
        val raw = res.out.trim()
        if (raw.isEmpty() || raw == "null") emptyList()
        else raw.split(',').map { it.trim() }.filter { it.isNotEmpty() && PKG_REGEX.matches(it) }
    }

    suspend fun isHiosWhitelisted(pkg: String): Boolean = pkg in readHiosWhitelist()

    suspend fun setHiosWhitelisted(pkg: String, allowed: Boolean): ShellResult {
        if (!Shell.isPackage(pkg)) return ShellResult(false, "Paquete inválido")
        val list = readHiosWhitelist().toMutableList()
        if (allowed) {
            if (pkg !in list) list.add(pkg)
        } else {
            list.removeAll { it == pkg }
        }
        val value = list.joinToString(",")
        val res = withContext(Dispatchers.IO) {
            Shell.run("settings put secure $HIOS_WHITELIST_KEY '$value'")
        }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure") ||
            res.out.contains("Permission Denial")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }

    suspend fun setOp(pkg: String, op: String, mode: String): ShellResult {
        if (!Shell.isPackage(pkg) || !OP_REGEX.matches(op) || mode !in OP_MODES) {
            return ShellResult(false, "Parámetro inválido")
        }
        val res = withContext(Dispatchers.IO) { Shell.run("cmd appops set $pkg $op $mode") }
        val failed = res.out.contains("Exception") || res.out.contains("Error") || res.out.contains("Failure")
        val ok = res.ok && !failed
        return ShellResult(ok, res.out.ifBlank { if (ok) "OK" else "Error" })
    }
}
