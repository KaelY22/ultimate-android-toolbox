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

    // NUEVO: Otorgar permiso de lectura de almacenamiento para calcular el tamaño real
    fun grantUsageStats(pkg: String) {
        executeCommand("appops set $pkg GET_USAGE_STATS allow")
    }
}
