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

data class RegistroUiState(
    val nombre: String = "",
    val email: String = "",
    val password: String = "",
    val confirmarPassword: String = "",
    val nombreError: Int? = null,
    val emailError: Int? = null,
    val passwordError: Int? = null,
    val confirmarPasswordError: Int? = null,
    val isFormValid: Boolean = false,
    val isLoading: Boolean = false
)

sealed class RegistroEvent {
    object RegistroExitoso : RegistroEvent()
    object GoogleExitoso : RegistroEvent()
}

class RegistroViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RegistroUiState())
    val uiState: StateFlow<RegistroUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegistroEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onNombreChanged(nombre: String) {
        val current = _uiState.value
        reevaluarEstado(nombre, current.email, current.password, current.confirmarPassword)
    }

    fun onEmailChanged(email: String) {
        val current = _uiState.value
        reevaluarEstado(current.nombre, email, current.password, current.confirmarPassword)
    }

    fun onPasswordChanged(password: String) {
        val current = _uiState.value
        reevaluarEstado(current.nombre, current.email, password, current.confirmarPassword)
    }

    fun onConfirmarPasswordChanged(confirmarPassword: String) {
        val current = _uiState.value
        reevaluarEstado(current.nombre, current.email, current.password, confirmarPassword)
    }

    private fun reevaluarEstado(
        nombre: String,
        email: String,
        password: String,
        confirmarPassword: String
    ) {
        val nombreValido = nombre.trim().isNotEmpty()
        val emailValido = email.isValidEmail()
        val passwordValida = password.length >= 6
        val confirmarValida = confirmarPassword.isNotEmpty() && confirmarPassword == password

        val nombreErr = if (nombre.isNotEmpty() && !nombreValido) R.string.error_nombre_requerido else null
        val emailErr = if (email.isNotEmpty() && !emailValido) R.string.error_email_requerido else null
        val passwordErr = if (password.isNotEmpty() && !passwordValida) R.string.error_password_requerida else null
        val confirmarErr = if (confirmarPassword.isNotEmpty() && !confirmarValida) R.string.error_passwords_no_coinciden else null

        val formValido = nombreValido && emailValido && passwordValida && confirmarValida

        _uiState.update {
            it.copy(
                nombre = nombre,
                email = email,
                password = password,
                confirmarPassword = confirmarPassword,
                nombreError = nombreErr,
                emailError = emailErr,
                passwordError = passwordErr,
                confirmarPasswordError = confirmarErr,
                isFormValid = formValido
            )
        }
    }

    fun registrar() {
        if (!uiState.value.isFormValid || uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000)
            _uiState.update { it.copy(isLoading = false) }
            _events.send(RegistroEvent.RegistroExitoso)
        }
    }

    fun registrarGoogle() {
        if (uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            delay(1000)
            _uiState.update { it.copy(isLoading = false) }
            _events.send(RegistroEvent.GoogleExitoso)
        }
    }
}
