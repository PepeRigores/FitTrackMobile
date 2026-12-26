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

        binding.status.setOnClickListener { home().model.refresh() }
        observeData { state ->
            val progress = state.snapshot?.progress
            binding.status.setText(if (state.loading) R.string.loading_data else R.string.refresh_data)
            binding.stats.removeAllViews()
            binding.chart.removeAllViews()
            binding.ranking.removeAllViews()
            if (progress == null) return@observeData
            addMetric(R.string.total_workouts, progress.workouts, R.drawable.ic_activity, R.color.primary_electric)
            addMetric(R.string.logged_exercises, progress.records, R.drawable.dumbbell, R.color.brand_red)
            addMetric(R.string.day_period, progress.days.size, R.drawable.ic_routines, R.color.light_blue)

            fun label(value: String) = TextView(requireContext()).apply {
                text = value
                setTextColor(context.getColor(R.color.white))
            }
            val dp = resources.displayMetrics.density
            val max = progress.days.maxOfOrNull { it.second } ?: 1
            if (progress.days.isEmpty()) binding.chart.addView(label(getString(R.string.no_data)))
            for ((day, count) in progress.days) {
                binding.chart.addView(label("$day · $count"))
                val bar = View(requireContext()).apply { setBackgroundResource(R.color.primary_electric) }
                binding.chart.addView(bar, (180 * dp * count / max).toInt(), (8 * dp).toInt())
            }
            if (progress.ranking.isEmpty()) binding.ranking.addView(label(getString(R.string.no_data)))
            for ((exercise, count) in progress.ranking) {
                val row = StatRowBinding.inflate(layoutInflater, binding.ranking, true)
                row.exercise.text = exercise
                row.frequency.text = if (count == 1) getString(R.string.once) else getString(R.string.times_count, count)
            }
        }
    }
}
