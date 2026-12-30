package com.example.fittrackmobile.data

import org.json.JSONArray
import org.json.JSONObject

data class ExerciseSet(val amount: Double, val weight: Double, val rest: Int?) {
    fun checkUnit(unit: String) {
        require(amount.isFinite() && amount > 0 && weight.isFinite() && weight >= 0)
        require(unit != "reps" || amount % 1.0 == 0.0)
        require((rest ?: 0) >= 0)
    }

    fun json() = JSONObject().put("cantidad", amount).put("peso", weight)
        .put("descanso", rest ?: JSONObject.NULL)
}

internal fun readSets(record: JSONObject): List<ExerciseSet> {
    fun parse(row: JSONObject) = ExerciseSet(row.getDouble("cantidad"), row.getDouble("peso"),
        if (row.isNull("descanso")) null else row.getInt("descanso"))
    val details = record.optJSONArray("detalle_series")
    if (details == null || details.length() == 0) {
        val first = parse(record)
        return List(record.getInt("series").coerceAtLeast(1)) { first }
    }
    return List(details.length()) { details.getJSONObject(it) }
        .sortedBy { it.optInt("numero") }.map(::parse)
}

internal fun setPayload(sets: List<ExerciseSet>, unit: String, workout: Int, exercise: Int,
                        editing: Boolean): JSONObject {
    require(sets.isNotEmpty())
    val details = JSONArray()
    sets.forEach { it.checkUnit(unit); details.put(it.json()) }
    return JSONObject().put("detalle_series", details).apply {
        if (!editing) put("entrenamiento", workout).put("ejercicio", exercise)
    }
}

class UnsupportedSets : Exception()
class UnconfirmedSets : Exception()

internal fun compatiblePayload(data: JSONObject, supportsDetails: Boolean): JSONObject {
    if (supportsDetails) return data
    val sets = readSets(data)
    if (sets.any { it != sets.first() }) throw UnsupportedSets()
    return sets.first().json().put("series", sets.size).apply {
        for (key in listOf("entrenamiento", "ejercicio")) if (data.has(key)) put(key, data.getInt(key))
    }
}
