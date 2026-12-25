package com.kaely22.toolbox.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class ToolboxConfig(
    val categories: MutableMap<String, MutableList<String>> = mutableMapOf(),
    val frozen: MutableSet<String> = mutableSetOf(),
    val firewall: MutableSet<String> = mutableSetOf()
)

object Config {
    private const val FILE_NAME = "config.json"

    fun load(context: Context): ToolboxConfig {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return ToolboxConfig()
        return try {
            val root = JSONObject(file.readText())
            val categories = mutableMapOf<String, MutableList<String>>()
            val cats = root.optJSONObject("categories")
            if (cats != null) {
                for (key in cats.keys()) {
                    val list = mutableListOf<String>()
                    val arr = cats.optJSONArray(key)
                    if (arr != null) {
                        for (i in 0 until arr.length()) list.add(arr.optString(i))
                    }
                    categories[key] = list
                }
            }
            val frozen = mutableSetOf<String>()
            val frozenArr = root.optJSONArray("frozen")
            if (frozenArr != null) {
                for (i in 0 until frozenArr.length()) frozen.add(frozenArr.optString(i))
            }
            val firewall = mutableSetOf<String>()
            val firewallArr = root.optJSONArray("firewall")
            if (firewallArr != null) {
                for (i in 0 until firewallArr.length()) firewall.add(firewallArr.optString(i))
            }
            ToolboxConfig(categories, frozen, firewall)
        } catch (e: Exception) {
            ToolboxConfig()
        }
    }

    fun save(context: Context, config: ToolboxConfig) {
        try {
            val root = JSONObject()
            val cats = JSONObject()
            for ((name, apps) in config.categories) cats.put(name, JSONArray(apps))
            root.put("categories", cats)
            root.put("frozen", JSONArray(config.frozen.toList()))
            root.put("firewall", JSONArray(config.firewall.toList()))
            val file = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(file)) {
                file.writeText(root.toString())
                tmp.delete()
            }
        } catch (e: Exception) {
        }
    }
}
