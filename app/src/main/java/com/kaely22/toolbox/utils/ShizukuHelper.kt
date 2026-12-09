package com.kaely22.toolbox.utils

import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuHelper {
    fun isReady(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    } catch (e: Exception) { false }

    private fun isValidPackage(pkg: String): Boolean {
        return pkg.matches(Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$"))
    }

    fun executeCommand(command: String): String {
        if (!isReady()) return "Error: Shizuku no está listo."
        return try {
            val method = Shizuku::class.java.getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            method.isAccessible = true
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) { output.append(line).append("\n") }
            process.waitFor()
            output.toString().trim().ifEmpty { "OK" }
        } catch (e: Exception) { "Error: ${e.message}" }
    }

    fun forceStop(pkg: String) = if (isValidPackage(pkg)) executeCommand("am force-stop $pkg") else "Error pkg"
    fun disableApp(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm disable-user --user 0 $pkg") else "Error pkg"
    fun enableApp(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm enable $pkg") else "Error pkg"
    fun uninstallUser(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm uninstall --user 0 $pkg") else "Error pkg"
    fun clearData(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm clear $pkg") else "Error pkg"
    fun clearCache(pkg: String) = if (isValidPackage(pkg)) executeCommand("rm -rf /data/data/$pkg/cache/* 2>/dev/null; echo OK") else "Error pkg"
    
    fun getDisabledApps(): Set<String> {
        val out = executeCommand("pm list packages -d")
        return out.split("\n").filter { it.startsWith("package:") }.map { it.replace("package:", "").trim() }.toSet()
    }

    fun grantUsageStats(pkg: String) {
        executeCommand("appops set $pkg GET_USAGE_STATS allow")
    }

    // MAGIA NEGRA: Extraer los tamaños usando dumpsys
    fun getAppStatsFromDumpsys(pkg: String): Map<String, Long> {
        val result = mutableMapOf("app" to 0L, "data" to 0L, "cache" to 0L, "total" to 0L)
        if (!isReady()) return result

        val output = executeCommand("dumpsys diskstats")
        // El formato es: Package:com.pkg, AppSize, DataSize, CacheSize, ExtData, ExtCache
        val line = output.split("\n").find { it.startsWith("Package:$pkg,") }
        
        if (line != null) {
            val parts = line.substringAfter("Package:$pkg,").split(",")
            if (parts.size >= 3) {
                val appSize = parts[0].toLongOrNull() ?: 0L
                val dataSize = parts[1].toLongOrNull() ?: 0L
                val cacheSize = parts[2].toLongOrNull() ?: 0L
                val extData = if (parts.size > 3) parts[3].toLongOrNull() ?: 0L else 0L
                val extCache = if (parts.size > 4) parts[4].toLongOrNull() ?: 0L else 0L
                
                result["app"] = appSize
                result["data"] = dataSize
                result["cache"] = cacheSize
                result["total"] = appSize + dataSize + cacheSize + extData + extCache
            }
        }
        return result
    }
}
