package com.example.fittrackmobile.viewmodels

import com.example.fittrackmobile.recycler.catalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListViewModelTest {
    private val model = ListViewModel()
    private val names = catalog.mapIndexed { index, exercise ->
        exercise.name to ('L' - index).toString()
    }.toMap()

    private fun rows(favorites: Boolean = false) =
        model.state.value.visible(names::getValue, favorites)

    @Test
    fun searchIgnoresCaseAndOuterSpaces() {
        model.search("  l ")
        assertEquals(listOf(catalog.first()), rows())
        model.search("unknown")
        assertTrue(rows().isEmpty())
        model.search("")
        assertEquals(12, rows().size)
    }

    @Test
    fun orderAlternatesOnEveryTap() {
        assertEquals(catalog.reversed(), rows())
        model.toggleOrder()
        assertEquals(catalog, rows())
        model.toggleOrder()
        assertEquals(catalog.reversed(), rows())
    }

    @Test
    fun favoritesStayInSyncAcrossFiltersAndTabs() {
        val exercise = catalog.first()
        model.toggleFavorite(exercise.name)
        assertTrue(rows().last().favorite)
        model.selectTab(true)
        assertEquals(listOf(exercise.copy(favorite = true)), rows(true))
        model.search("A")
        assertTrue(rows(true).isEmpty())
        model.search("")
        assertEquals(1, rows(true).size)
        model.toggleFavorite(exercise.name)
        assertTrue(rows(true).isEmpty())
        assertEquals(exercise, rows().last())
    }
}
