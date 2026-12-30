package com.example.fittrackmobile.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrackmobile.FitApp
import com.example.fittrackmobile.R
import com.example.fittrackmobile.data.ApiError
import com.example.fittrackmobile.data.Snapshot
import com.example.fittrackmobile.data.messageId
import com.example.fittrackmobile.recycler.Exercise
import java.text.Collator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class ListState(
    val query: String = "",
    val ascending: Boolean = true,
    val favorites: Set<Int> = emptySet(),
    val favoritesTab: Boolean = false,
    val snapshot: Snapshot? = null,
    val saveRevision: Long = 0,
    val saved: Boolean = false,
    val loading: Boolean = false,
    val error: Int? = null,
    val signedOut: Boolean = false
) {
    val editable get() = snapshot?.role in setOf("admin", "entrenador")
    fun visible(onlyFavorites: Boolean, catalog: List<Exercise> = snapshot?.catalog.orEmpty()): List<Exercise> {
        val order = Collator.getInstance().apply { strength = Collator.PRIMARY }
        val matches = catalog.filter {
            (!onlyFavorites || it.id in favorites) && it.name.contains(query.trim(), ignoreCase = true)
        }.map { it.copy(favorite = it.id in favorites) }
            .sortedWith { a, b -> order.compare(a.name, b.name) }
        return if (ascending) matches else matches.reversed()
    }
}

class ListViewModel : ViewModel() {
    val restClock = MutableStateFlow<RestClock?>(null)
    private val mutableState = MutableStateFlow(ListState())
    val state = mutableState.asStateFlow()
    fun search(query: String) = mutableState.update { it.copy(query = query) }
    fun toggleOrder() = mutableState.update { it.copy(ascending = !it.ascending) }
    fun selectTab(favorites: Boolean) = mutableState.update { it.copy(favoritesTab = favorites) }
    fun toggleFavorite(id: Int) = update {
        FitApp.api.favorite(id, id !in state.value.favorites)
    }

    fun refresh() = update()
    fun write(resource: String, id: Int?, data: JSONObject?) = update {
        FitApp.api.write(resource, id, data)
    }

    fun acknowledgeSave() = mutableState.update { it.copy(saved = false) }
    fun dismissError() = mutableState.update { it.copy(error = null) }

    private fun update(action: (suspend () -> Unit)? = null) {
        if (state.value.loading || state.value.signedOut) return
        mutableState.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            var written = false
            try {
                action?.invoke()
                written = action != null
                val data = FitApp.api.snapshot()
                mutableState.update {
                    it.copy(snapshot = data, favorites = data.favorites, loading = false, saved = written,
                        saveRevision = if (written) it.saveRevision + 1 else it.saveRevision)
                }
            } catch (e: Exception) {
                if (e is ApiError && e.status == 401) {
                    logout(R.string.expired)
                } else {
                    val message = if (written) R.string.sync_failed else e.messageId()
                    mutableState.update {
                        // A confirmed write followed by a failed refresh must not be submitted twice.
                        it.copy(loading = false, error = message,
                            saveRevision = if (written || e is com.example.fittrackmobile.data.UnconfirmedSets)
                                it.saveRevision + 1 else it.saveRevision)
                    }
                }
            }
        }
    }

    fun logout(reason: Int? = null) {
        viewModelScope.launch {
            FitApp.api.logout()
            mutableState.value = ListState(signedOut = true, error = reason)
        }
    }
}
