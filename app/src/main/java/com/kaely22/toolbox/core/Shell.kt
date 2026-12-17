package com.kaely22.toolbox.core

import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit

data class ShellResult(val ok: Boolean, val out: String) {
    val lines: List<String> get() = out.split('\n').filter { it.isNotBlank() }
}

object Shell {
    private const val DEFAULT_TIMEOUT = 20L

    private val newProcess by lazy {
        Shizuku::class.java
            .getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            .apply { isAccessible = true }
    }

    fun run(command: String, timeoutSeconds: Long = DEFAULT_TIMEOUT): ShellResult {
        if (!ShizukuState.ready.value) return ShellResult(false, "Shizuku no está activo")
        return try {
            val process = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val out = process.inputStream.bufferedReader().use { it.readText() }
            val err = process.errorStream.bufferedReader().use { it.readText() }
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroy()
                return ShellResult(false, "Tiempo agotado")
            }
            val text = (out + err).trim()
            ShellResult(process.exitValue() == 0, text)
        } catch (e: Exception) {
            ShellResult(false, e.message ?: "Error")
        }
    }

    fun isPackage(pkg: String): Boolean = pkg.matches(Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$"))
}
