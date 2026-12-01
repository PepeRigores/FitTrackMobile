package com.example.fittrackmobile.viewmodels

import com.example.fittrackmobile.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RegistroViewModelTest {

    private lateinit var viewModel: RegistroViewModel

    @Before
    fun setUp() {
        viewModel = RegistroViewModel()
    }

    @Test
    fun testEstadoInicialFormularioInvalido() {
        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertFalse(state.isLoading)
    }

    @Test
    fun testNombreVacioInvalidaFormulario() {
        viewModel.onNombreChanged("")
        viewModel.onEmailChanged("juan@ejemplo.com")
        viewModel.onPasswordChanged("secret123")
        viewModel.onConfirmarPasswordChanged("secret123")

        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
    }

    @Test
    fun testPasswordsNoCoincidenDeshabilitaFormulario() {
        viewModel.onNombreChanged("Juan Pérez")
        viewModel.onEmailChanged("juan@ejemplo.com")
        viewModel.onPasswordChanged("secret123")
        viewModel.onConfirmarPasswordChanged("diferente")

        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertEquals(R.string.error_passwords_no_coinciden, state.confirmarPasswordError)
    }

    @Test
    fun testTodosLosCamposValidosHabilitanFormulario() {
        viewModel.onNombreChanged("Juan Pérez")
        viewModel.onEmailChanged("juan@ejemplo.com")
        viewModel.onPasswordChanged("secret123")
        viewModel.onConfirmarPasswordChanged("secret123")

        val state = viewModel.uiState.value
        assertTrue(state.isFormValid)
        assertNull(state.nombreError)
        assertNull(state.emailError)
        assertNull(state.passwordError)
        assertNull(state.confirmarPasswordError)
    }
}
