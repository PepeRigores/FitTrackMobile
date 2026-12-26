package com.example.fittrackmobile.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrackmobile.R
import com.example.fittrackmobile.util.isValidEmail
import kotlinx.coroutines.channels.Channel
import com.example.fittrackmobile.FitApp
import com.example.fittrackmobile.data.messageId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecuperarPasswordUiState(
    val email: String = "",
    val emailError: Int? = null,
    val isFormValid: Boolean = false,
    val isLoading: Boolean = false
)

sealed class RecuperarPasswordEvent {
    data class Failure(val message: Int) : RecuperarPasswordEvent()
    object EnvioExitoso : RecuperarPasswordEvent()
}

class RecuperarPasswordViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RecuperarPasswordUiState())
    val uiState: StateFlow<RecuperarPasswordUiState> = _uiState.asStateFlow()

    private val _events = Channel<RecuperarPasswordEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        val emailValido = email.isValidEmail()
        val error = if (email.isNotEmpty() && !emailValido) R.string.error_email_requerido else null
        _uiState.update { state ->
            state.copy(
                email = email,
                emailError = error,
                isFormValid = emailValido
            )
        }
    }

    fun enviarInstrucciones() {
        val state = uiState.value
        if (!state.isFormValid) return
        submit(RecuperarPasswordEvent.EnvioExitoso) { FitApp.api.mail("reset", state.email) }
    }

    private fun submit(success: RecuperarPasswordEvent, action: suspend () -> Unit) {
        if (uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                action()
                _events.send(success)
            } catch (e: Exception) {
                _events.send(RecuperarPasswordEvent.Failure(e.messageId()))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
