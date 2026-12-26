package com.example.fittrackmobile.fragments

import android.app.Dialog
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
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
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
                val sets = input(R.string.sets, row?.sets?.toString() ?: if (exercise.unit == "reps") "3" else "1", true)
                val unit = when (exercise.unit) {
                    "reps" -> R.string.rep_unit
                    "minutos" -> R.string.minute_unit
                    else -> R.string.distance_km
                }
                val amount = input(unit, row?.amount?.toString() ?: "10", true)
                val weight = input(R.string.kg, row?.weight?.toString() ?: "0", true)
                val rest = input(R.string.rest_seconds, if (row == null) "60" else row.rest?.toString().orEmpty(), true)
                payload = {
                    val reps = amount.value().replace(',', '.').toDouble()
                    val kg = weight.value().replace(',', '.').toDouble()
                    val pause = rest.value().takeIf { it.isNotEmpty() }?.toInt()
                    require(sets.value().toInt() > 0 && reps.isFinite() && kg.isFinite() && kg >= 0 && (pause ?: 0) >= 0)
                    require(if (exercise.unit == "km") reps >= 0.1 else reps >= 1 && reps % 1 == 0.0)
                    JSONObject().put("ejercicio", exercise.id)
                        .put("entrenamiento", workoutId).put("series", sets.value().toInt())
                        .put("cantidad", reps).put("peso", kg).put("descanso", pause ?: JSONObject.NULL)
                }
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
            .setView(ScrollView(ctx).apply { addView(fields) })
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
            dialog.setOnShowListener {
                dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                    try {
                        if (home.model.state.value.loading) return@setOnClickListener
                        home.model.write(resource, id, payload())
                        dismiss()
                    } catch (_: Exception) {
                        Toast.makeText(ctx, R.string.invalid_input, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
}
