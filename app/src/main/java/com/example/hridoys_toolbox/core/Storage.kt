package com.example.hridoys_toolbox.core

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray

object Prefs {
    fun get(context: Context): SharedPreferences =
        context.getSharedPreferences("toolbox_prefs", Context.MODE_PRIVATE)
}

class UsageStore(context: Context) {
    private val prefs = Prefs.get(context)

    private val _favorites = MutableStateFlow(loadList("favorites"))
    val favorites: StateFlow<List<String>> = _favorites

    private val _recents = MutableStateFlow(loadList("recents"))
    val recents: StateFlow<List<String>> = _recents

    private fun loadList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveList(key: String, list: List<String>) {
        prefs.edit().putString(key, JSONArray(list).toString()).apply()
    }

    fun isFavorite(id: String): Boolean = _favorites.value.contains(id)

    fun toggleFavorite(id: String) {
        val next = _favorites.value.toMutableList()
        if (next.contains(id)) next.remove(id) else next.add(id)
        _favorites.value = next
        saveList("favorites", next)
    }

    fun recordUsage(id: String) {
        val next = _recents.value.toMutableList()
        next.remove(id)
        next.add(0, id)
        val trimmed = next.take(8)
        _recents.value = trimmed
        saveList("recents", trimmed)
    }

    fun clearRecents() {
        _recents.value = emptyList()
        saveList("recents", emptyList())
    }
}
