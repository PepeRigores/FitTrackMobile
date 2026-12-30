package com.example.fittrackmobile.fragments

import android.os.Bundle
import com.example.fittrackmobile.recycler.catalogLabel
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.fittrackmobile.R
import com.example.fittrackmobile.data.Workout
import com.example.fittrackmobile.databinding.FragmentRutinasBinding
import com.example.fittrackmobile.databinding.WorkoutCardBinding
import com.example.fittrackmobile.viewmodels.ListState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

internal fun Fragment.home() = requireParentFragment().requireParentFragment() as HomeFragment

internal fun Fragment.observeData(render: (ListState) -> Unit) {
    val model = home().model
    viewLifecycleOwner.lifecycleScope.launch {
        viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            model.state.map { ListState(snapshot = it.snapshot, loading = it.loading) }
                .distinctUntilChanged().collect { render(it) }
        }
    }
}

internal fun Workout.localDate(): String {
    val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
    utc.timeZone = TimeZone.getTimeZone("UTC")
    return utc.parse(date.take(19))?.let {
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(it)
    } ?: date
}

class RutinasFragment : Fragment(R.layout.fragment_rutinas) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentRutinasBinding.bind(view)
        val home = home()
        binding.restClock.attachClock(viewLifecycleOwner, home.model)
        binding.createWorkout.setOnClickListener { home.edit("entrenamientos") }
        binding.status.setOnClickListener { home.model.refresh() }
        observeData { state ->
            val sessions = state.snapshot?.workouts.orEmpty()
            binding.createWorkout.isEnabled = !state.loading && state.snapshot != null
            binding.status.setText(when {
                state.loading -> R.string.loading_data
                state.snapshot == null -> R.string.refresh_data
                sessions.isEmpty() -> R.string.no_workouts
                else -> R.string.edit_hint
            })
            binding.listWorkouts.removeAllViews()
            sessions.forEach { session ->
                val card = WorkoutCardBinding.inflate(layoutInflater, binding.listWorkouts, true)
                card.title.text = session.localDate()
                card.detail.text = listOf(session.place, session.notes).filter(String::isNotEmpty).joinToString(" · ")
                card.root.setOnClickListener { home.edit("entrenamientos", session.id) }
                card.addRecord.isEnabled = !state.loading && state.snapshot?.catalog?.isNotEmpty() == true
                card.addRecord.setOnClickListener { home.chooseExercise(session.id) }
                session.records.forEach { row ->
                    val unit = requireContext().catalogLabel(row.unit)
                    val lines = row.details.mapIndexed { index, set ->
                        val values = listOfNotNull(set.amount.display() + " " + unit, set.weight.display() + " kg",
                            set.rest?.let { "$it s" })
                        getString(R.string.set_number, index + 1) + " · " + values.joinToString(" · ")
                    }
                    card.records.addView(TextView(requireContext()).apply {
                        text = (listOf(row.name) + lines).joinToString("\n")
                        setTextColor(context.getColor(R.color.text_light_secondary))
                        val padding = (resources.displayMetrics.density * 12).toInt()
                        setPadding(0, padding, 0, padding)
                        setOnClickListener { home.edit("registros", row.id, session.id) }
                    })
                }
            }
        }
    }
}
