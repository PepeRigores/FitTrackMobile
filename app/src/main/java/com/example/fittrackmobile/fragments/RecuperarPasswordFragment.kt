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
import com.example.fittrackmobile.databinding.FragmentRecuperarPasswordBinding
import com.example.fittrackmobile.viewmodels.RecuperarPasswordEvent
import com.example.fittrackmobile.viewmodels.RecuperarPasswordUiState
import com.example.fittrackmobile.viewmodels.RecuperarPasswordViewModel
import kotlinx.coroutines.launch

class RecuperarPasswordFragment : Fragment() {

    private var _binding: FragmentRecuperarPasswordBinding? = null
    private val binding get() = _binding!!

    private val viewModel: RecuperarPasswordViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRecuperarPasswordBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val state = viewModel.uiState.value
        if (binding.etEmail.text?.toString() != state.email) {
            binding.etEmail.setText(state.email)
        }

        setupListeners()
        observeViewModel()
    }

    private fun setupListeners() {
        binding.etEmail.doAfterTextChanged {
            viewModel.onEmailChanged(it?.toString().orEmpty())
        }

        binding.btnEnviar.setOnClickListener {
            viewModel.enviarInstrucciones()
        }

        binding.btnVolverLogin.setOnClickListener {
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

    private fun renderUi(state: RecuperarPasswordUiState) {
        binding.tilEmail.error = state.emailError?.let { getString(it) }

        binding.btnEnviar.isEnabled = state.isFormValid && !state.isLoading
        binding.btnVolverLogin.isEnabled = !state.isLoading

        binding.btnEnviar.text = if (state.isLoading) {
            getString(R.string.envio_en_curso)
        } else {
            getString(R.string.btn_enviar_instrucciones)
        }
    }

    private fun handleEvent(event: RecuperarPasswordEvent) {
        when (event) {
            is RecuperarPasswordEvent.Failure -> Toast.makeText(requireContext(), event.message, Toast.LENGTH_LONG).show()
            is RecuperarPasswordEvent.EnvioExitoso -> {
                Toast.makeText(requireContext(), R.string.reset_sent, Toast.LENGTH_LONG).show()
                volverAlLogin()
            }
        }
    }

    private fun volverAlLogin() {
        val navController = findNavController()
        if (!navController.popBackStack(R.id.loginFragment, false)) {
            navController.navigate(R.id.action_recuperarPasswordFragment_to_loginFragment)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
