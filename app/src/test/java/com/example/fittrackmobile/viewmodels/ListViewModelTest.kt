package com.example.fittrackmobile.viewmodels

import com.example.fittrackmobile.recycler.Exercise
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ListViewModelTest {
    private val model = ListViewModel()
    private val catalog = List(12) { Exercise(it, ('L' - it).toString(), "Core", "Yoga", "reps") }
    private fun rows(favorites: Boolean = false) = model.state.value.visible(favorites, catalog)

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
        var ids = setOf(exercise.id)
        fun rows(only: Boolean = false) = model.state.value.copy(favorites = ids).visible(only, catalog)
        assertTrue(rows().last().favorite)
        model.selectTab(true)
        assertEquals(listOf(exercise.copy(favorite = true)), rows(true))
        model.search("A")
        assertTrue(rows(true).isEmpty())
        model.search("")
        assertEquals(1, rows(true).size)
        ids = emptySet()
        assertTrue(rows(true).isEmpty())
        assertEquals(exercise, rows().last())
    }
}
