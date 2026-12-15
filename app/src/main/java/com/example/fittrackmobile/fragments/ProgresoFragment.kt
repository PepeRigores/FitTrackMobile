package com.example.fittrackmobile.fragments

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.View
import android.widget.TextView
import com.example.fittrackmobile.databinding.StatRowBinding
import androidx.core.graphics.ColorUtils
import androidx.fragment.app.Fragment
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentProgresoBinding
import com.example.fittrackmobile.databinding.StatCardBinding

class ProgresoFragment : Fragment(R.layout.fragment_progreso) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentProgresoBinding.bind(view)

        fun addMetric(title: Int, value: Int, drawable: Int, colorRes: Int) {
            val card = StatCardBinding.inflate(layoutInflater, binding.stats, true)
            val color = requireContext().getColor(colorRes)
            card.label.setText(title)
            card.count.text = java.text.NumberFormat.getIntegerInstance().format(value)
            card.icon.setImageResource(drawable)
            card.icon.imageTintList = ColorStateList.valueOf(color)
            card.icon.backgroundTintList = ColorStateList.valueOf(ColorUtils.setAlphaComponent(color, 28))
        }

        // Datos de la vista previa local.
        val workouts = 2
        val exercises = listOf(R.string.squat to 2, R.string.row to 2, R.string.plank to 1)
        addMetric(R.string.total_workouts, workouts, R.drawable.ic_activity, R.color.primary_electric)
        addMetric(R.string.logged_exercises, exercises.sumOf { it.second }, R.drawable.dumbbell, R.color.brand_red)
        addMetric(R.string.active_days, 1, R.drawable.ic_routines, R.color.light_blue)

        fun chartLabel(label: String) = TextView(requireContext()).apply {
            text = label
            gravity = android.view.Gravity.CENTER
            setTextColor(context.getColor(R.color.white))
        }
        val dp = resources.displayMetrics.density
        binding.chart.addView(chartLabel(workouts.toString()))
        val bar = View(requireContext()).apply { setBackgroundResource(R.color.primary_electric) }
        binding.chart.addView(bar, (120 * dp).toInt(), (workouts * 36 * dp).toInt())
        binding.chart.addView(chartLabel(getString(R.string.demo_date)))

        for ((exercise, count) in exercises) {
            val row = StatRowBinding.inflate(layoutInflater, binding.ranking, true)
            row.exercise.setText(exercise)
            row.frequency.text = if (count == 1) getString(R.string.once) else getString(R.string.times_count, count)
        }
    }
}
