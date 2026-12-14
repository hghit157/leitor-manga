package com.multifontes.leitor.data.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Buscas recentes da tela Buscar (1.3.5): as últimas 10, sem duplicados,
 * a mais recente primeiro. SharedPreferences simples — sem Room, sem
 * dependência de Compose. Uma instância por tela (criada no SearchScreen).
 */
class SearchHistoryStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _history = MutableStateFlow(read())
    val history: StateFlow<List<String>> = _history.asStateFlow()

    private fun read(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(SEPARATOR).filter { it.isNotBlank() }.take(MAX_SIZE)
    }

    private fun persist(list: List<String>) {
        prefs.edit().putString(KEY_HISTORY, list.joinToString(SEPARATOR)).apply()
        _history.value = list
    }

    /** Guarda a busca no topo; ignora vazias e repete sem duplicar. */
    fun add(query: String) {
        val clean = query.trim()
        if (clean.isBlank()) return
        persist((listOf(clean) + _history.value.filter { it != clean }).take(MAX_SIZE))
    }

    /** Remove uma busca do histórico. */
    fun remove(query: String) {
        persist(_history.value.filter { it != query })
    }

    /** Limpa todo o histórico. */
    fun clear() {
        prefs.edit().remove(KEY_HISTORY).apply()
        _history.value = emptyList()
    }

    companion object {
        const val PREFS_NAME = "leitor_search_history"
        const val KEY_HISTORY = "recent_searches"
        const val MAX_SIZE = 10
        const val SEPARATOR = "\u001F"
    }
}
