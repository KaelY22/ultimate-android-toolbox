package com.kaely22.toolbox.utils

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

data class GlobalConfig(
    val freezerCategories: MutableMap<String, MutableList<String>> = mutableMapOf(),
    val frozenApps: MutableSet<String> = mutableSetOf()
)

object ConfigManager {
    private const val FILE_NAME = "config.json"
    private val gson = Gson()

    fun loadConfig(context: Context): GlobalConfig {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return GlobalConfig()
        return try {
            val json = file.readText()
            val type = object : TypeToken<GlobalConfig>() {}.type
            gson.fromJson(json, type) ?: GlobalConfig()
        } catch (e: Exception) {
            GlobalConfig()
        }
    }

    fun saveConfig(context: Context, config: GlobalConfig) {
        val file = File(context.filesDir, FILE_NAME)
        try {
            file.writeText(gson.toJson(config))
        } catch (e: Exception) { e.printStackTrace() }
    }
}
