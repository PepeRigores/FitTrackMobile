package com.example.fittrackmobile.viewmodels

import com.example.fittrackmobile.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LoginViewModelTest {

    private lateinit var viewModel: LoginViewModel

    @Before
    fun setUp() {
        viewModel = LoginViewModel()
    }

    @Test
    fun testEstadoInicialFormularioInvalido() {
        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertFalse(state.isLoading)
        assertNull(state.emailError)
        assertNull(state.passwordError)
    }

    @Test
    fun testEmailInvalidoDeshabilitaFormulario() {
        viewModel.onEmailChanged("email-invalido")
        viewModel.onPasswordChanged("123456")

        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertEquals(R.string.error_email_requerido, state.emailError)
    }

    @Test
    fun testPasswordDemasiadoLargaDeshabilitaFormulario() {
        viewModel.onEmailChanged("usuario@ejemplo.com")
        viewModel.onPasswordChanged("a".repeat(257))

        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertEquals(R.string.error_password_requerida, state.passwordError)
    }

    @Test
    fun testCamposValidosHabilitanFormulario() {
        viewModel.onEmailChanged("usuario@ejemplo.com")
        viewModel.onPasswordChanged("123456")

        val state = viewModel.uiState.value
        assertTrue(state.isFormValid)
        assertNull(state.emailError)
        assertNull(state.passwordError)
    }
}
