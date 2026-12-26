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

data class RegistroUiState(
    val email: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val emailError: Int? = null,
    val passwordError: Int? = null,
    val confirmarPasswordError: Int? = null,
    val isFormValid: Boolean = false,
    val isLoading: Boolean = false
)

sealed class RegistroEvent {
    data class Failure(val message: Int) : RegistroEvent()
    object RegistroExitoso : RegistroEvent()
    object GoogleExitoso : RegistroEvent()
}

class RegistroViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegistroEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onEmailChanged(email: String) {
        val current = _uiState.value
        reevaluarEstado(email, current.password, current.confirmarPassword)
    }

    fun onPasswordChanged(password: String) {
        val current = _uiState.value
        reevaluarEstado(current.email, password, current.confirmarPassword)
    }

    fun onConfirmarPasswordChanged(confirmarPassword: String) {
        val current = _uiState.value
        reevaluarEstado(current.email, current.password, confirmarPassword)
    }

    private fun reevaluarEstado(
        email: String,
        password: String,
        confirmarPassword: String
    ) {
        val emailValido = email.isValidEmail()
        val passwordValida = password.length >= 8
        val confirmarValida = confirmarPassword.isNotEmpty() && confirmarPassword == password

        val emailErr = if (email.isNotEmpty() && !emailValido) R.string.error_email_requerido else null
        val passwordErr = if (password.isNotEmpty() && !passwordValida) R.string.new_password_rule else null
        val confirmarErr = if (confirmarPassword.isNotEmpty() && !confirmarValida) R.string.error_passwords_no_coinciden else null

        val formValido = emailValido && passwordValida && confirmarValida

        _uiState.update {
            it.copy(
                email = email,
                password = password,
                confirmarPassword = confirmarPassword,
                emailError = emailErr,
                passwordError = passwordErr,
                confirmarPasswordError = confirmarErr,
                isFormValid = formValido
            )
        }
    }

    fun registrar() {
        val state = uiState.value
        if (!state.isFormValid) return
        submit(RegistroEvent.RegistroExitoso) { FitApp.api.mail("register", state.email, state.password) }
    }

    fun google(token: String) = submit(RegistroEvent.GoogleExitoso) {
        FitApp.api.authenticate(google = token)
    }

    private fun submit(success: RegistroEvent, action: suspend () -> Unit) {
        if (uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            try {
                action()
                _events.send(success)
            } catch (e: Exception) {
                _events.send(RegistroEvent.Failure(e.messageId()))
            } finally {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }
}
