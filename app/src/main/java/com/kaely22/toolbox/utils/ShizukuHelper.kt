package com.kaely22.toolbox.utils

import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuHelper {
    fun isReady(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    } catch (e: Exception) { false }

    // Validación de seguridad para evitar inyección de comandos
    private fun isValidPackage(pkg: String): Boolean {
        return pkg.matches(Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$"))
    }

    fun executeCommand(command: String): String {
        if (!isReady()) return "Error: Shizuku no está listo o sin permisos."
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) { output.append(line).append("\n") }
            process.waitFor()
            output.toString().ifEmpty { "OK" }
        } catch (e: Exception) { "Error: ${e.message}" }
    }

    // Funciones específicas extraídas de OmniShizuku
    fun forceStop(pkg: String) = if (isValidPackage(pkg)) executeCommand("am force-stop $pkg") else "Paquete inválido"
    fun disableApp(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm disable-user --user 0 $pkg") else "Paquete inválido"
    fun enableApp(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm enable $pkg") else "Paquete inválido"
    fun uninstallUser(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm uninstall --user 0 $pkg") else "Paquete inválido"
    fun clearData(pkg: String) = if (isValidPackage(pkg)) executeCommand("pm clear $pkg") else "Paquete inválido"
}
