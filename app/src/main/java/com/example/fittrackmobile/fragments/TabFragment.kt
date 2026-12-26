package com.example.fittrackmobile.fragments

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager2.widget.ViewPager2
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentListBinding
import com.example.fittrackmobile.databinding.FragmentTabBinding
import com.example.fittrackmobile.recycler.ItemAdapter
import com.example.fittrackmobile.viewmodels.ListViewModel
import com.example.fittrackmobile.viewpager.ExercisePager
import com.google.android.material.tabs.TabLayoutMediator
import kotlinx.coroutines.launch

class TabFragment : Fragment(R.layout.fragment_tab) {
    // HomeFragment owns the inner NavHost and the state for this session.
    val model: ListViewModel by viewModels({ requireParentFragment().requireParentFragment() })
    private var mediator: TabLayoutMediator? = null
    private val selection = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            model.selectTab(position == 1)
            if (position == 1) model.refresh()
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentTabBinding.bind(view)
        binding.pager.adapter = ExercisePager(this)
        binding.pager.setCurrentItem(if (model.state.value.favoritesTab) 1 else 0, false)
        binding.pager.registerOnPageChangeCallback(selection)
        mediator = TabLayoutMediator(binding.tabs, binding.pager) { tab, index ->
            tab.setText(if (index == 0) R.string.all_items else R.string.favorites)
        }.also { it.attach() }
    }

    override fun onDestroyView() {
        mediator?.detach()
        mediator = null
        FragmentTabBinding.bind(requireView()).pager.apply {
            unregisterOnPageChangeCallback(selection)
            adapter = null
        }
        super.onDestroyView()
    }
}

class ListFragment : ExercisePage(false)
class FavFragment : ExercisePage(true)

abstract class ExercisePage(private val onlyFavorites: Boolean) : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentListBinding.bind(view)
        val model = (requireParentFragment() as TabFragment).model
        val adapter = ItemAdapter(model::toggleFavorite) { exercise ->
            val home = requireParentFragment().requireParentFragment().requireParentFragment() as HomeFragment
            if (model.state.value.editable) {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(requireContext())
                    .setTitle(exercise.name)
                    .setItems(arrayOf(getString(R.string.routines), getString(R.string.edit_item))) { _, choice ->
                        if (choice == 0) home.pickWorkout(exercise) else home.edit("ejercicios", exercise.id)
                    }.show()
            } else home.pickWorkout(exercise)
        }
        binding.items.adapter = adapter
        var previousOrder = model.state.value.ascending
        var previousQuery = model.state.value.query
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect { state ->
                    val rows = state.visible(onlyFavorites)
                    binding.empty.setText(if (state.loading) R.string.loading_data
                        else if (state.snapshot == null) R.string.refresh_data else R.string.empty)
                    binding.empty.setOnClickListener { model.refresh() }
                    binding.empty.isVisible = rows.isEmpty()
                    val resetScroll = state.ascending != previousOrder || state.query != previousQuery
                    previousOrder = state.ascending
                    previousQuery = state.query
                    adapter.submitList(rows) {
                        if (resetScroll && rows.isNotEmpty()) binding.items.scrollToPosition(0)
                    }
                }
            }
        }
    }
}
