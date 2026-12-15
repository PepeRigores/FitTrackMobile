package com.example.fittrackmobile.viewpager

import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import com.example.fittrackmobile.fragments.FavFragment
import com.example.fittrackmobile.fragments.ListFragment

class ExercisePager(fragment: Fragment) : FragmentStateAdapter(fragment) {
    override fun getItemCount() = 2
    override fun createFragment(position: Int) = if (position == 0) ListFragment() else FavFragment()
}
