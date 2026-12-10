package com.akkaari.swimtimer

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.akkaari.swimtimer.data.NewEntry
import com.akkaari.swimtimer.data.Stroke
import com.akkaari.swimtimer.data.SupabaseApi
import com.akkaari.swimtimer.data.SwimEntry
import com.akkaari.swimtimer.data.Swimmer
import kotlinx.coroutines.launch

class SwimViewModel : ViewModel() {
    var entries by mutableStateOf<List<SwimEntry>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    init { refresh() }

    fun refresh() {
        if (loading) return
        loading = true
        viewModelScope.launch {
            runCatching { SupabaseApi.fetchAll() }
                .onSuccess { entries = it; loadError = null }
                .onFailure { loadError = friendly(it) }
            loading = false
        }
    }

    fun personalBest(swimmer: Swimmer, stroke: Stroke): Double? =
        entries.filter { it.swimmer == swimmer }.mapNotNull { it.time(stroke) }.minOrNull()

    /** Saves an entry; result carries the strokes that set a new personal best. */
    fun save(entry: NewEntry, onResult: (Result<List<Stroke>>) -> Unit) {
        if (saving) return
        saving = true
        val previousBests = Stroke.entries.associateWith { personalBest(entry.swimmer, it) }
        viewModelScope.launch {
            val result = runCatching { SupabaseApi.insert(entry) }.map { saved ->
                entries = (entries + saved).sortedBy { it.datetime }
                saved.times.filter { (s, t) -> previousBests[s]?.let { t < it } ?: false }.keys.toList()
            }
            saving = false
            onResult(result.recoverCatching { throw Exception(friendly(it)) })
        }
    }

    fun delete(entry: SwimEntry, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val r = runCatching { SupabaseApi.delete(entry.id) }
            if (r.isSuccess) entries = entries.filterNot { it.id == entry.id }
            onResult(r.recoverCatching { throw Exception(friendly(it)) })
        }
    }

    private fun friendly(t: Throwable): String = when (t) {
        is java.net.UnknownHostException -> "No internet connection"
        is java.net.SocketTimeoutException -> "Connection timed out"
        else -> t.message ?: "Something went wrong"
    }
}
