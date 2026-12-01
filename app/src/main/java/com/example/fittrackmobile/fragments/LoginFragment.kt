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
import com.example.fittrackmobile.databinding.FragmentLoginBinding
import com.example.fittrackmobile.viewmodels.LoginEvent
import com.example.fittrackmobile.viewmodels.LoginUiState
import com.example.fittrackmobile.viewmodels.LoginViewModel
import kotlinx.coroutines.launch

class LoginFragment : Fragment() {

    private var _binding: FragmentLoginBinding? = null
    private val binding get() = _binding!!

    private val viewModel: LoginViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLoginBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.etEmail.doAfterTextChanged {
            viewModel.onEmailChanged(it?.toString().orEmpty())
        }

        binding.etPassword.doAfterTextChanged {
            viewModel.onPasswordChanged(it?.toString().orEmpty())
        }

        binding.btnIniciarSesion.setOnClickListener {
            viewModel.iniciarSesion()
        }

        binding.btnGoogleSignIn.setOnClickListener {
            viewModel.iniciarSesionGoogle()
        }

        binding.tvRecuperarPassword.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_recuperarPasswordFragment)
        }

        binding.tvIrARegistro.setOnClickListener {
            findNavController().navigate(R.id.action_loginFragment_to_registroFragment)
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

    private fun renderUi(state: LoginUiState) {
        if (binding.etEmail.text?.toString() != state.email) {
            binding.etEmail.setText(state.email)
        }
        if (binding.etPassword.text?.toString() != state.password) {
            binding.etPassword.setText(state.password)
        }

        binding.tilEmail.error = state.emailError?.let { getString(it) }
        binding.tilPassword.error = state.passwordError?.let { getString(it) }

        binding.btnIniciarSesion.isEnabled = state.isFormValid && !state.isLoading
        binding.btnGoogleSignIn.isEnabled = !state.isLoading
        binding.tvRecuperarPassword.isEnabled = !state.isLoading
        binding.tvIrARegistro.isEnabled = !state.isLoading

        binding.btnIniciarSesion.text = if (state.isLoading) {
            getString(R.string.envio_en_curso)
        } else {
            getString(R.string.btn_iniciar_sesion)
        }
    }

    private fun handleEvent(event: LoginEvent) {
        when (event) {
            is LoginEvent.LoginSuccess -> {
                Toast.makeText(requireContext(), R.string.login_simulado, Toast.LENGTH_SHORT).show()
                findNavController().navigate(R.id.action_loginFragment_to_homeFragment)
            }
            is LoginEvent.GoogleSuccess -> {
                Toast.makeText(requireContext(), R.string.google_simulado, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
