package com.kaely22.toolbox.utils

import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

object ShizukuHelper {
    fun isReady(): Boolean = try {
        Shizuku.pingBinder() && Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED
    } catch (e: Exception) { false }

    fun executeCommand(command: String): String {
        if (!isReady()) return "Error: Shizuku no está listo o sin permisos."
        return try {
            // Usamos reflexión para acceder a newProcess que está oculto
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            )
            method.isAccessible = true
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process

            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val output = StringBuilder()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                output.append(line).append("\n")
            }
            process.waitFor()
            output.toString().ifEmpty { "Comando ejecutado sin salida (éxito)." }
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }
}
