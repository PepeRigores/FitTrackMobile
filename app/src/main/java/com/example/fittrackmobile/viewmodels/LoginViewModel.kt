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

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: Int? = null,
    val passwordError: Int? = null,
    val isFormValid: Boolean = false,
    val isLoading: Boolean = false
)

sealed class LoginEvent {
    data class Failure(val message: Int) : LoginEvent()
    object LoginSuccess : LoginEvent()
    object MailSent : LoginEvent()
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
            val passwordValida = state.password.length in 1..256
            state.copy(
                email = email,
                emailError = error,
                isFormValid = emailValido && passwordValida
            )
        }
    }

    fun onPasswordChanged(password: String) {
        val passwordValida = password.length in 1..256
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
        val state = uiState.value
        if (!state.isFormValid) return
        submit(LoginEvent.LoginSuccess) { FitApp.api.authenticate(state.email, state.password) }
    }
    fun resend() {
        val email = uiState.value.email
        if (email.isValidEmail()) submit(LoginEvent.MailSent) { FitApp.api.mail("verify/resend", email) }
        else _events.trySend(LoginEvent.Failure(R.string.error_email_requerido))
    }

    fun google(token: String) = submit(LoginEvent.LoginSuccess) {
        FitApp.api.authenticate(google = token)
    }

    private fun submit(success: LoginEvent, action: suspend () -> Unit) {
        if (uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                action()
                _events.send(success)
            } catch (e: Exception) {
                _events.send(LoginEvent.Failure(e.messageId()))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
