package com.androidharness.app.ui.haucung

import android.content.Context
import org.json.JSONArray
import java.io.File

class HauCungStore(context: Context) {
    private val prefs = context.getSharedPreferences("haucung_game_studio", Context.MODE_PRIVATE)
    val defaultWorkspace = File(context.filesDir, "haucung_games").apply { mkdirs() }.absolutePath

    var workspacePath: String
        get() = prefs.getString("workspace_path", defaultWorkspace)?.takeIf(String::isNotBlank) ?: defaultWorkspace
        set(value) {
            val clean = value.trim().ifBlank { defaultWorkspace }
            runCatching { File(clean).mkdirs() }
            prefs.edit().putString("workspace_path", clean).apply()
        }

    var maxReviewRounds: Int
        get() = prefs.getInt("max_review_rounds", 1).coerceIn(0, 3)
        set(value) { prefs.edit().putInt("max_review_rounds", value.coerceIn(0, 3)).apply() }

    var maxToolRounds: Int
        get() = prefs.getInt("max_tool_rounds", 4).coerceIn(1, 10)
        set(value) { prefs.edit().putInt("max_tool_rounds", value.coerceIn(1, 10)).apply() }

    var autoBackup: Boolean
        get() = prefs.getBoolean("auto_backup", true)
        set(value) { prefs.edit().putBoolean("auto_backup", value).apply() }

    fun loadProviders(): List<HauCungProvider> {
        val raw = prefs.getString("providers_json", null) ?: return defaultHauCungProviders()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(HauCungProvider::fromJson) }
            if (list.isEmpty()) defaultHauCungProviders() else list
        }.getOrDefault(defaultHauCungProviders())
    }

    fun saveProviders(providers: List<HauCungProvider>) {
        val arr = JSONArray()
        providers.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("providers_json", arr.toString()).apply()
    }

    fun loadRoles(): List<HauCungRole> {
        val raw = prefs.getString("roles_json", null) ?: return defaultHauCungGameRoles()
        return runCatching {
            val arr = JSONArray(raw)
            val list = (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(HauCungRole::fromJson) }
            if (list.isEmpty()) defaultHauCungGameRoles()
            else list.sortedWith(compareBy<HauCungRole> { it.rank }.thenBy { it.name })
        }.getOrDefault(defaultHauCungGameRoles())
    }

    fun saveRoles(roles: List<HauCungRole>) {
        val sorted = roles.sortedWith(compareBy<HauCungRole> { it.rank }.thenBy { it.name })
        val arr = JSONArray()
        sorted.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("roles_json", arr.toString()).apply()
    }

    fun loadTasks(): List<HauCungTask> {
        val raw = prefs.getString("tasks_json", null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.let(HauCungTask::fromJson) }
        }.getOrDefault(emptyList())
    }

    fun saveTasks(tasks: List<HauCungTask>) {
        val arr = JSONArray()
        tasks.take(40).forEach { arr.put(it.toJson()) }
        prefs.edit().putString("tasks_json", arr.toString()).apply()
    }
}
