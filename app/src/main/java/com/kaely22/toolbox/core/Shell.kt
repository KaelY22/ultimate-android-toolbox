package com.kaely22.toolbox.core

import rikka.shizuku.Shizuku
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

data class ShellResult(val ok: Boolean, val out: String) {
    val lines: List<String> get() = out.split('\n').filter { it.isNotBlank() }
}

object Shell {
    private const val DEFAULT_TIMEOUT = 20L
    private const val JOIN_TIMEOUT_MS = 1000L

    private val newProcess by lazy {
        Shizuku::class.java
            .getDeclaredMethod("newProcess", Array<String>::class.java, Array<String>::class.java, String::class.java)
            .apply { isAccessible = true }
    }

    fun run(command: String, timeoutSeconds: Long = DEFAULT_TIMEOUT): ShellResult {
        if (!ShizukuState.ready.value) return ShellResult(false, "Shizuku no está activo")
        return try {
            val process = newProcess.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val out = StringBuilder()
            val err = StringBuilder()
            val readerOut = Thread {
                try {
                    process.inputStream.bufferedReader().use { out.append(it.readText()) }
                } catch (_: Exception) {
                }
            }.apply { isDaemon = true; start() }
            val readerErr = Thread {
                try {
                    process.errorStream.bufferedReader().use { err.append(it.readText()) }
                } catch (_: Exception) {
                }
            }.apply { isDaemon = true; start() }
            val exitCode = AtomicInteger(Int.MIN_VALUE)
            val waiter = Thread {
                try {
                    exitCode.set(process.waitFor())
                } catch (_: Exception) {
                }
            }.apply { isDaemon = true; start() }
            waiter.join(TimeUnit.SECONDS.toMillis(timeoutSeconds))
            if (waiter.isAlive) {
                try {
                    process.destroy()
                } catch (_: Exception) {
                }
                return ShellResult(false, "Tiempo agotado")
            }
            readerOut.join(JOIN_TIMEOUT_MS)
            readerErr.join(JOIN_TIMEOUT_MS)
            val text = (out.toString() + err.toString()).trim()
            val code = exitCode.get()
            if (code == Int.MIN_VALUE) return ShellResult(false, text.ifBlank { "Error" })
            ShellResult(code == 0, text)
        } catch (e: Exception) {
            ShellResult(false, e.message ?: "Error")
        }
    }

    fun isPackage(pkg: String): Boolean = pkg.matches(Regex("^[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)*$"))
}
