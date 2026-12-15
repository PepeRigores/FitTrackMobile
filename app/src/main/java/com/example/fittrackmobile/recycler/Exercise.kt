package com.example.fittrackmobile.recycler

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.fittrackmobile.R

data class Exercise(
    @field:StringRes val name: Int,
    @field:StringRes val muscle: Int,
    @field:StringRes val description: Int,
    @field:DrawableRes val icon: Int = R.drawable.ic_exercises,
    val favorite: Boolean = false
)

val catalog = listOf(
    Exercise(R.string.squat, R.string.muscle_legs, R.string.squat_detail),
    Exercise(R.string.push_ups, R.string.muscle_chest, R.string.push_ups_detail),
    Exercise(R.string.row, R.string.muscle_back, R.string.row_detail),
    Exercise(R.string.plank, R.string.muscle_core, R.string.plank_detail),
    Exercise(R.string.lunges, R.string.muscle_legs, R.string.lunges_detail),
    Exercise(R.string.pull_ups, R.string.muscle_back, R.string.pull_ups_detail),
    Exercise(R.string.biceps_curl, R.string.muscle_biceps, R.string.biceps_curl_detail),
    Exercise(R.string.overhead_press, R.string.muscle_shoulders, R.string.overhead_press_detail),
    Exercise(R.string.bridge, R.string.muscle_glutes, R.string.bridge_detail),
    Exercise(R.string.dips, R.string.muscle_triceps, R.string.dips_detail),
    Exercise(R.string.crunches, R.string.muscle_core, R.string.crunches_detail),
    Exercise(R.string.calf_raises, R.string.muscle_calves, R.string.calf_raises_detail),
)
