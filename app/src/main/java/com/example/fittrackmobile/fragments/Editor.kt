package com.example.fittrackmobile.fragments

import android.app.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import com.example.fittrackmobile.data.ExerciseSet
import com.example.fittrackmobile.data.setPayload
import android.os.Bundle
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Toast
import android.widget.TextView
import com.example.fittrackmobile.recycler.categories
import com.example.fittrackmobile.recycler.types
import com.example.fittrackmobile.recycler.units
import com.example.fittrackmobile.recycler.catalogLabel
import androidx.fragment.app.DialogFragment
import com.example.fittrackmobile.R
import com.example.fittrackmobile.recycler.Exercise
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

internal fun HomeFragment.edit(resource: String, id: Int = 0, workout: Int = 0, exercise: Int = 0) {
    if (model.state.value.loading || childFragmentManager.findFragmentByTag("editor") != null) return
    Editor().apply {
        arguments = Bundle().apply {
            putString("resource", resource)
            putInt("id", id)
            putInt("workout", workout)
            putInt("exercise", exercise)
        }
    }.show(childFragmentManager, "editor")
}

internal fun HomeFragment.pickWorkout(exercise: Exercise) {
    val sessions = model.state.value.snapshot?.workouts.orEmpty().filter { w -> w.records.none { it.exercise == exercise.id } }
    if (sessions.isEmpty()) {
        val message = if (model.state.value.snapshot?.workouts.isNullOrEmpty()) R.string.no_workouts
            else R.string.already_added
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        return
    }
    MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.routines)
        .setItems(sessions.map { it.localDate() + " · " + it.place }.toTypedArray()) { _, index ->
            edit("registros", workout = sessions[index].id, exercise = exercise.id)
        }.show()
}

class Editor : DialogFragment() {
    private var sets: SetEditor? = null
    private var pendingRevision: Long? = null

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        sets?.save(outState)
        pendingRevision?.let { outState.putLong("pendingRevision", it) }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        pendingRevision = savedInstanceState?.getLong("pendingRevision", -1)?.takeIf { it >= 0 }
        val home = requireParentFragment() as HomeFragment
        val ctx = requireContext()
        val state = home.model.state.value
        val snapshot = state.snapshot ?: return MaterialAlertDialogBuilder(ctx)
            .setMessage(R.string.refresh_data).setPositiveButton(android.R.string.ok, null).create()
        val args = requireArguments()
        val resource = args.getString("resource")!!
        val id = args.getInt("id").takeIf { it > 0 }
        val workoutId = args.getInt("workout")
        val fields = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (20 * resources.displayMetrics.density).toInt()
            setPadding(pad, 0, pad, 0)
        }
        fun input(label: Int, initial: String, number: Boolean = false) = EditText(ctx).apply {
            fields.addView(TextView(ctx).apply {
                setText(label)
                setTextColor(ctx.getColor(R.color.light_blue))
            })
            setTextColor(ctx.getColor(R.color.text_light_primary))
            setHintTextColor(ctx.getColor(R.color.text_muted))
            setHint(label)
            contentDescription = getString(label)
            if (number) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText(initial)
            this.id = 100 + fields.childCount
            fields.addView(this)
        }
        fun choice(options: List<String>, initial: String?) = Spinner(ctx).apply {
            adapter = ArrayAdapter(ctx, R.layout.choice_item, options)
            setSelection(options.indexOf(initial).coerceAtLeast(0))
            this.id = 100 + fields.childCount
            fields.addView(this)
        }
        fun EditText.value() = text.toString().trim()
        val payload: () -> JSONObject
        when (resource) {
            "entrenamientos" -> {
                val session = snapshot.workouts.find { it.id == id }
                val local = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).apply { isLenient = false }
                val date = input(R.string.date_time, session?.localDate() ?: local.format(Date()))
                val place = input(R.string.place, session?.place.orEmpty())
                val notes = input(R.string.notes, session?.notes.orEmpty())
                payload = {
                    val instant = requireNotNull(local.parse(date.value()))
                    require(local.format(instant) == date.value() && place.value().length in 1..100)
                    val utc = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
                    utc.timeZone = TimeZone.getTimeZone("UTC")
                    JSONObject().put("lugar", place.value()).put("notas", notes.value()).apply {
                        if (date.value() != session?.localDate()) put("fecha", utc.format(instant))
                    }
                }
            }
            "registros" -> {
                val row = snapshot.workouts.find { it.id == workoutId }?.records?.find { it.id == id }
                val selected = row?.exercise ?: args.getInt("exercise")
                val exercise = snapshot.catalog.find { it.id == selected }
                    ?: return MaterialAlertDialogBuilder(ctx).setMessage(R.string.refresh_data).create()
                fields.addView(TextView(ctx).apply {
                    text = exercise.name
                    textSize = 20f
                })
                val unit = when (exercise.unit) {
                    "reps" -> R.string.rep_unit
                    "minutos" -> R.string.minute_unit
                    else -> R.string.distance_km
                }
                val initial = row?.details ?: List(if (exercise.unit == "reps") 3 else 1) {
                    ExerciseSet(10.0, 0.0, 60)
                }
                val editor = SetEditor(fields, home.model, unit)
                sets = editor
                editor.initialize(savedInstanceState, initial)
                payload = { setPayload(editor.values(), exercise.unit, workoutId, selected, id != null) }
            }
            else -> {
                val item = snapshot.catalog.find { it.id == id }
                val name = input(R.string.exercise_name, item?.name.orEmpty())
                val category = choice(categories.map(ctx::catalogLabel), item?.muscle?.let(ctx::catalogLabel))
                val type = choice(types.map(ctx::catalogLabel), item?.type?.let(ctx::catalogLabel))
                val unit = choice(units.map(ctx::catalogLabel), item?.unit?.let(ctx::catalogLabel))
                payload = {
                    require(name.value().length in 1..100)
                    JSONObject().put("nombre", name.value()).put("categoria", categories[category.selectedItemPosition])
                        .put("tipo", types[type.selectedItemPosition]).put("unidad", units[unit.selectedItemPosition])
                }
            }
        }
        val builder = MaterialAlertDialogBuilder(ctx)
            .setTitle(if (id != null) R.string.edit_item else if (resource == "entrenamientos")
                R.string.create_workout else if (resource == "ejercicios") R.string.create_global else R.string.add)
            .setView(LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                if (sets != null) addView(LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    attachClock(this@Editor, home.model)
                })
                addView(ScrollView(ctx).apply { addView(fields) }, LinearLayout.LayoutParams(-1, -2, 1f))
            })
            .setNegativeButton(android.R.string.cancel, null)
            .setPositiveButton(R.string.save_item, null)
        if (id != null && (resource != "ejercicios" || snapshot.role == "admin")) {
            builder.setNeutralButton(R.string.remove_item) { _, _ ->
                MaterialAlertDialogBuilder(ctx).setMessage(R.string.confirm_remove)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.remove_item) { _, _ -> home.model.write(resource, id, null) }.show()
            }
        }
        return builder.create().also { dialog ->
            if (sets != null) lifecycleScope.launch {
                repeatOnLifecycle(Lifecycle.State.STARTED) {
                    home.model.state.collect { current ->
                        val pending = pendingRevision ?: return@collect
                        if (!current.loading) {
                            pendingRevision = null
                            if (current.saveRevision != pending || current.signedOut) dismiss()
                        }
                    }
                }
            }
            dialog.setOnShowListener {
                dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    try {
                        if (home.model.state.value.loading) return@setOnClickListener
                        val data = payload()
                        if (sets != null) pendingRevision = home.model.state.value.saveRevision
                        home.model.write(resource, id, data)
                        if (sets == null) dismiss()
                    } catch (_: Exception) {
                        Toast.makeText(ctx, if (sets == null) R.string.invalid_input else R.string.invalid_set, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
