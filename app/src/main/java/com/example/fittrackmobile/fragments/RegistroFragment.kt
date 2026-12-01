package com.example.fittrackmobile.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentRegistroBinding
import com.example.fittrackmobile.viewmodels.RegistroEvent
import com.example.fittrackmobile.viewmodels.RegistroUiState
import com.example.fittrackmobile.viewmodels.RegistroViewModel
import kotlinx.coroutines.launch

class RegistroFragment : Fragment() {

    private var _binding: FragmentRegistroBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RegistroViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRegistroBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.etNombre.doAfterTextChanged {
            viewModel.onNombreChanged(it?.toString().orEmpty())
        }

        binding.etEmail.doAfterTextChanged {
            viewModel.onEmailChanged(it?.toString().orEmpty())
        }

        binding.etPassword.doAfterTextChanged {
            viewModel.onPasswordChanged(it?.toString().orEmpty())
        }

        binding.etConfirmarPassword.doAfterTextChanged {
            viewModel.onConfirmarPasswordChanged(it?.toString().orEmpty())
        }

        binding.btnRegistrar.setOnClickListener {
            viewModel.registrar()
        }

        binding.btnGoogleSignUp.setOnClickListener {
            viewModel.registrarGoogle()
        }

        binding.tvIrALogin.setOnClickListener {
            volverAlLogin()
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.uiState.collect { state ->
                        renderUi(state)
                    }
                }
                launch {
                    viewModel.events.collect { event ->
                        handleEvent(event)
                    }
                }
            }
        }
    }

    private fun renderUi(state: RegistroUiState) {
        if (binding.etNombre.text?.toString() != state.nombre) {
            binding.etNombre.setText(state.nombre)
        }
        if (binding.etEmail.text?.toString() != state.email) {
            binding.etEmail.setText(state.email)
        }
        if (binding.etPassword.text?.toString() != state.password) {
            binding.etPassword.setText(state.password)
        }
        if (binding.etConfirmarPassword.text?.toString() != state.confirmarPassword) {
            binding.etConfirmarPassword.setText(state.confirmarPassword)
        }

        binding.tilNombre.error = state.nombreError?.let { getString(it) }
        binding.tilEmail.error = state.emailError?.let { getString(it) }
        binding.tilPassword.error = state.passwordError?.let { getString(it) }
        binding.tilConfirmarPassword.error = state.confirmarPasswordError?.let { getString(it) }

        binding.btnRegistrar.isEnabled = state.isFormValid && !state.isLoading
        binding.btnGoogleSignUp.isEnabled = !state.isLoading
        binding.tvIrALogin.isEnabled = !state.isLoading

        binding.btnRegistrar.text = if (state.isLoading) {
            getString(R.string.envio_en_curso)
        } else {
            getString(R.string.btn_registrarse)
        }
    }

    private fun handleEvent(event: RegistroEvent) {
        when (event) {
            is RegistroEvent.RegistroExitoso -> {
                Toast.makeText(requireContext(), R.string.registro_simulado, Toast.LENGTH_SHORT).show()
                volverAlLogin()
            }
            is RegistroEvent.GoogleExitoso -> {
                Toast.makeText(requireContext(), R.string.google_simulado, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun volverAlLogin() {
        val navController = findNavController()
        if (!navController.popBackStack(R.id.loginFragment, false)) {
            navController.navigate(R.id.action_registroFragment_to_loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
