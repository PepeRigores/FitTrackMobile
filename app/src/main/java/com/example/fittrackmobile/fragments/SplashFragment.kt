package com.example.fittrackmobile.fragments

import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import com.example.fittrackmobile.FitApp
import kotlinx.coroutines.launch
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentSplashBinding

class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewLifecycleOwner.lifecycleScope.launch {
            if (FitApp.api.hasSession() && findNavController().currentDestination?.id == R.id.splashFragment) {
                openHome()
            }
        }
        binding.tvAppTitle.linkToWebsite()
        binding.btnIniciarSesion.setOnClickListener {
            findNavController().navigate(R.id.action_splashFragment_to_loginFragment)
        }

        binding.btnCrearCuenta.setOnClickListener {
            findNavController().navigate(R.id.action_splashFragment_to_registroFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
