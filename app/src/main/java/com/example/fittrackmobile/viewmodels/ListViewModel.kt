package com.example.fittrackmobile.viewmodels

import androidx.lifecycle.ViewModel
import com.example.fittrackmobile.recycler.Exercise
import com.example.fittrackmobile.recycler.catalog
import java.text.Collator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ListState(
    val query: String = "",
    val ascending: Boolean = true,
    val favorites: Set<Int> = emptySet(),
    val favoritesTab: Boolean = false
) {
    fun visible(nameOf: (Int) -> String, onlyFavorites: Boolean): List<Exercise> {
        val order = Collator.getInstance().apply { strength = Collator.PRIMARY }
        val matches = catalog.filter {
            (!onlyFavorites || it.name in favorites) &&
                nameOf(it.name).contains(query.trim(), ignoreCase = true)
        }.map { it.copy(favorite = it.name in favorites) }
            .sortedWith { a, b -> order.compare(nameOf(a.name), nameOf(b.name)) }
        return if (ascending) matches else matches.reversed()
    }
}

class ListViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(ListState())
    val state = mutableState.asStateFlow()

    fun search(query: String) = mutableState.update { it.copy(query = query) }
    fun toggleOrder() = mutableState.update { it.copy(ascending = !it.ascending) }
    fun selectTab(favorites: Boolean) = mutableState.update { it.copy(favoritesTab = favorites) }

    fun toggleFavorite(id: Int) = mutableState.update {
        val ids = it.favorites
        it.copy(favorites = if (id in ids) ids - id else ids + id)
    }
}
