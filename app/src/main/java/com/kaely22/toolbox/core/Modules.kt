package com.kaely22.toolbox.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.ui.graphics.vector.ImageVector

enum class ModuleGroup(val label: String) {
    APPS("Apps"),
    SISTEMA("Sistema"),
    HERRAMIENTAS("Herramientas")
}

data class Module(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val group: ModuleGroup,
    val needsShizuku: Boolean = false
)

object Modules {
    val all: List<Module> = listOf(
        Module("apps", "Gestor de apps", "Congelar, tamaños, desinstalar, exportar APK", Icons.Filled.Apps, ModuleGroup.APPS, true),
        Module("permissions", "Permisos y AppOps", "Permisos y AppOps por app, y Shizuku", Icons.Filled.Security, ModuleGroup.APPS),
        Module("sys_actions", "Acciones de sistema", "Reiniciar, apagar, recovery", Icons.Filled.PowerSettingsNew, ModuleGroup.SISTEMA, true),
        Module("terminal", "Terminal", "Comandos shell con Shizuku", Icons.Filled.Terminal, ModuleGroup.HERRAMIENTAS, true)
    )

    fun byId(id: String): Module? = all.find { it.id == id }
}
