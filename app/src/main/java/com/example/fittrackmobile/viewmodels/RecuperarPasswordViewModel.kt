package com.example.fittrackmobile.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.fittrackmobile.R
import com.example.fittrackmobile.util.isValidEmail
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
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
        if (!uiState.value.isFormValid || uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000)
            _uiState.update { it.copy(isLoading = false) }
            _events.send(RecuperarPasswordEvent.EnvioExitoso)
        }
    }
}
