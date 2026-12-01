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

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: Int? = null,
    val passwordError: Int? = null,
    val isFormValid: Boolean = false,
    val isLoading: Boolean = false
)

sealed class LoginEvent {
    object LoginSuccess : LoginEvent()
    object GoogleSuccess : LoginEvent()
}

class LoginViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        val emailValido = email.isValidEmail()
        val error = if (email.isNotEmpty() && !emailValido) R.string.error_email_requerido else null
        _uiState.update { state ->
            val passwordValida = state.password.length >= 6
            state.copy(
                email = email,
                emailError = error,
                isFormValid = emailValido && passwordValida
            )
        }
    }

    fun onPasswordChanged(password: String) {
        val passwordValida = password.length >= 6
        val error = if (password.isNotEmpty() && !passwordValida) R.string.error_password_requerida else null
        _uiState.update { state ->
            val emailValido = state.email.isValidEmail()
            state.copy(
                password = password,
                passwordError = error,
                isFormValid = emailValido && passwordValida
            )
        }
    }

    fun iniciarSesion() {
        if (!uiState.value.isFormValid || uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000)
            _uiState.update { it.copy(isLoading = false) }
            _events.send(LoginEvent.LoginSuccess)
        }
    }

    fun iniciarSesionGoogle() {
        if (uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000)
            _uiState.update { it.copy(isLoading = false) }
            _events.send(LoginEvent.GoogleSuccess)
        }
    }
}
