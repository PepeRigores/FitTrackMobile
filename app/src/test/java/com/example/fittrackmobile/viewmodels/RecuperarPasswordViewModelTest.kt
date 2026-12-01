package com.example.fittrackmobile.viewmodels

import com.example.fittrackmobile.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class RecuperarPasswordViewModelTest {

    private lateinit var viewModel: RecuperarPasswordViewModel

    @Before
    fun setUp() {
        viewModel = RecuperarPasswordViewModel()
    }

    @Test
    fun testEstadoInicialFormularioInvalido() {
        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertFalse(state.isLoading)
    }

    @Test
    fun testEmailInvalidoDeshabilitaFormulario() {
        viewModel.onEmailChanged("correo-invalido")

        val state = viewModel.uiState.value
        assertFalse(state.isFormValid)
        assertEquals(R.string.error_email_requerido, state.emailError)
    }

    @Test
    fun testEmailValidoHabilitaFormulario() {
        viewModel.onEmailChanged("recuperar@ejemplo.com")

        val state = viewModel.uiState.value
        assertTrue(state.isFormValid)
        assertNull(state.emailError)
    }
}
