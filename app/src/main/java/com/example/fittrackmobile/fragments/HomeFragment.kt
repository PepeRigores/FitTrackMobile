package com.example.fittrackmobile.fragments

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.view.MenuProvider
import androidx.appcompat.graphics.drawable.DrawerArrowDrawable
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SearchView
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.ui.onNavDestinationSelected
import androidx.navigation.ui.setupWithNavController
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentHomeBinding
import com.example.fittrackmobile.viewmodels.ListViewModel
import kotlinx.coroutines.launch

class HomeFragment : Fragment(R.layout.fragment_home) {
    private val model: ListViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentHomeBinding.bind(view)
        val host = childFragmentManager.findFragmentById(R.id.innerHost) as NavHostFragment
        val nav = host.navController
        binding.bottom.setupWithNavController(nav)
        val activity = requireActivity() as AppCompatActivity
        activity.setSupportActionBar(binding.toolbar)
        activity.supportActionBar?.setDisplayShowTitleEnabled(false)
        binding.toolbar.findViewById<View>(R.id.websiteTitle).linkToWebsite()
        binding.navigation.getHeaderView(0).findViewById<View>(R.id.websiteTitle).linkToWebsite()
        val drawerIcon = DrawerArrowDrawable(binding.toolbar.context).apply {
            color = activity.getColor(R.color.white)
            direction = DrawerArrowDrawable.ARROW_DIRECTION_END
        }
        val closeDrawer = requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, false) {
            binding.drawer.closeDrawers()
        }
        binding.drawer.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerSlide(drawerView: View, slideOffset: Float) {
                drawerIcon.progress = slideOffset
            }

            override fun onDrawerOpened(drawerView: View) { closeDrawer.isEnabled = true }
            override fun onDrawerClosed(drawerView: View) { closeDrawer.isEnabled = false }
        })
        binding.navigation.setNavigationItemSelectedListener { item ->
            binding.drawer.closeDrawers()
            item.onNavDestinationSelected(nav)
        }
        binding.logout.setOnClickListener {
            binding.drawer.closeDrawers()
            findNavController().navigate(R.id.logoutToLogin)
        }

        activity.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.toolbar, menu)
                menu.findItem(R.id.openDrawer).icon = drawerIcon
                val exercises = nav.currentDestination?.id == R.id.exercises
                menu.findItem(R.id.search).isVisible = exercises
                menu.findItem(R.id.sort).isVisible = exercises
                if (!exercises) return
                val item = menu.findItem(R.id.search)
                val search = item.actionView as SearchView
                search.queryHint = getString(R.string.search)
                val query = model.state.value.query
                if (query.isNotEmpty()) {
                    item.expandActionView()
                    search.setQuery(query, false)
                    search.clearFocus()
                }
                search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(query: String): Boolean {
                        search.clearFocus()
                        return true
                    }

                    override fun onQueryTextChange(newText: String): Boolean {
                        model.search(newText)
                        return true
                    }
                })
                menu.findItem(R.id.sort).setTitle(sortTitle())
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId == R.id.openDrawer) {
                    binding.drawer.openDrawer(binding.drawerPanel)
                    return true
                }
                if (menuItem.itemId != R.id.sort) return false
                model.toggleOrder()
                menuItem.setTitle(sortTitle())
                return true
            }
        }, viewLifecycleOwner)

        nav.addOnDestinationChangedListener { _, destination, _ ->
            val exercises = destination.id == R.id.exercises
            binding.navigation.setCheckedItem(destination.id)
            if (!exercises) {
                binding.toolbar.collapseActionView()
                model.search("")
            }
            activity.invalidateMenu()
            binding.fab.isVisible = exercises && !model.state.value.favoritesTab
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.state.collect {
                    binding.fab.isVisible = nav.currentDestination?.id == R.id.exercises && !it.favoritesTab
                }
            }
        }
    }

    private fun sortTitle() =
        if (model.state.value.ascending) R.string.descending else R.string.ascending

    override fun onDestroyView() {
        (requireActivity() as AppCompatActivity).setSupportActionBar(null)
        super.onDestroyView()
    }
}
