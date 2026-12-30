package com.example.fittrackmobile.data

import com.example.fittrackmobile.viewmodels.RestClock
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ExerciseSetsTest {
    private val first = ExerciseSet(12.0, 20.5, 60)
    private val last = ExerciseSet(8.0, 25.0, null)

    @Test fun legacyExpandsWithOrWithoutEmptyList() {
        val legacy = first.json().put("series", 3)
        assertEquals(List(3) { first }, readSets(legacy))
        assertEquals(List(3) { first }, readSets(legacy.put("detalle_series", org.json.JSONArray())))
    }

    @Test fun detailsWinOverSummaryAndRespectOrder() {
        val record = JSONObject("""{"series":1,"cantidad":99,"peso":0,"detalle_series":[
            {"numero":2,"cantidad":8,"peso":25,"descanso":null},
            {"numero":1,"cantidad":12,"peso":20.5,"descanso":60}]}""")
        assertEquals(listOf(first, last), readSets(record))
    }

    @Test fun createAndPatchHaveDifferentFields() {
        for (edit in listOf(false, true)) {
            val payload = setPayload(listOf(first, last), "reps", 4, 9, edit)
            assertEquals(!edit, payload.has("ejercicio"))
            assertEquals(!edit, payload.has("entrenamiento"))
            assertFalse(payload.has("series"))
            assertEquals(listOf(first, last), readSets(payload))
            assertTrue(payload.getJSONArray("detalle_series").getJSONObject(1).isNull("descanso"))
        }
    }

    @Test fun invalidSetsNeverSerialize() {
        for (row in listOf(first.copy(amount = 0.0), first.copy(amount = 1.5),
            first.copy(amount = Double.NaN), first.copy(weight = -1.0),
            first.copy(weight = Double.POSITIVE_INFINITY), first.copy(rest = -1))) {
            assertThrows(IllegalArgumentException::class.java) {
                setPayload(listOf(first, row), "reps", 4, 9, false)
            }
        }
        assertThrows(IllegalArgumentException::class.java) { setPayload(emptyList(), "km", 4, 9, true) }
        first.copy(amount = 2.5).checkUnit("km")
        first.copy(amount = 1.5).checkUnit("minutos")
    }

    @Test fun identicalSetsCanUseOldApi() {
        val rows = List(3) { last }
        val payload = compatiblePayload(setPayload(rows, "reps", 4, 9, false), false)
        assertFalse(payload.has("detalle_series"))
        assertEquals(4, payload.getInt("entrenamiento"))
        assertEquals(rows, readSets(payload))
    }

    @Test fun timerSurvivesSleepAndPauseWithoutDrift() {
        val running = RestClock(60000, 1000)
        assertEquals(60L, running.seconds(1001))
        val paused = running.toggle(2550)
        assertEquals(58450L, paused.remaining(90000))
        val resumed = paused.toggle(90000)
        assertEquals(1L, resumed.seconds(148449))
        assertEquals(0L, resumed.seconds(148450))
        assertEquals(0L, resumed.seconds(300000))
    }
}
