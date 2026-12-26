package com.example.fittrackmobile.fragments

import android.app.Dialog
import android.os.Bundle
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.fittrackmobile.R
import com.example.fittrackmobile.recycler.ItemAdapter
import com.example.fittrackmobile.recycler.catalogLabel
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

internal fun HomeFragment.chooseExercise(workout: Int) {
    if (childFragmentManager.findFragmentByTag("picker") != null) return
    ExercisePicker().apply {
        arguments = Bundle().apply { putInt("workout", workout) }
    }.show(childFragmentManager, "picker")
}

class ExercisePicker : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val home = requireParentFragment() as HomeFragment
        val workout = requireArguments().getInt("workout")
        val ctx = requireContext()
        val search = EditText(ctx).apply {
            id = R.id.picker_search
            setHint(R.string.catalog_search)
            setSingleLine()
        }
        val favorites = CheckBox(ctx).apply {
            id = R.id.picker_favorites
            setText(R.string.favorites)
        }
        val empty = TextView(ctx).apply { setText(R.string.no_matches) }
        val cards = ItemAdapter(home.model::toggleFavorite, choosing = true) { item ->
            if (!home.model.state.value.loading) {
                home.edit("registros", workout = workout, exercise = item.id)
                dismiss()
            }
        }
        val list = RecyclerView(ctx).apply {
            id = R.id.picker_list
            layoutManager = LinearLayoutManager(ctx)
            adapter = cards
        }
        val panel = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            val pad = (16 * resources.displayMetrics.density).toInt()
            setPadding(pad, 0, pad, pad)
            addView(search)
            addView(favorites)
            addView(empty)
            addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        fun render() {
            val state = home.model.state.value
            val session = state.snapshot?.workouts?.find { it.id == workout }
            val used = session?.records.orEmpty().map { it.exercise }.toSet()
            val term = search.text.toString().trim()
            val items = state.copy(query = "").visible(favorites.isChecked).filter {
                it.name.contains(term, true) || ctx.catalogLabel(it.muscle).contains(term, true)
            }.map { it.copy(added = it.id in used) }
            cards.submitList(items)
            empty.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }
        search.doAfterTextChanged { render() }
        favorites.setOnCheckedChangeListener { _, _ -> render() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                home.model.state.collect { render() }
            }
        }
        return MaterialAlertDialogBuilder(ctx).setTitle(R.string.pick_existing)
            .setView(panel).setNegativeButton(android.R.string.cancel, null).create()
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(-1, (resources.displayMetrics.heightPixels * .9).toInt())
    }
}
