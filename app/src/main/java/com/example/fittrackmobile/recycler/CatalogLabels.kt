package com.example.fittrackmobile.recycler

import android.content.Context
import com.example.fittrackmobile.R

// API choices stay in Spanish on the wire. Names are user-authored content.
internal val categories = listOf("Pecho", "Espalda", "Piernas", "Hombros", "Brazos", "Cardio", "Core", "Otro")
internal val types = listOf("Fuerza", "Cardio", "Calistenia", "Yoga", "Flexibilidad")
internal val units = listOf("reps", "minutos", "km")

internal fun Context.catalogLabel(value: String): String = when (value) {
    "Pecho" -> getString(R.string.muscle_chest)
    "Espalda" -> getString(R.string.muscle_back)
    "Piernas" -> getString(R.string.muscle_legs)
    "Hombros" -> getString(R.string.muscle_shoulders)
    "Brazos" -> getString(R.string.arms)
    "Core" -> getString(R.string.muscle_core)
    "Otro" -> getString(R.string.other_category)
    "Fuerza" -> getString(R.string.strength)
    "Calistenia" -> getString(R.string.calisthenics)
    "Flexibilidad" -> getString(R.string.flexibility)
    "minutos" -> getString(R.string.minute_unit)
    "reps" -> getString(R.string.rep_unit)
    else -> value
}
