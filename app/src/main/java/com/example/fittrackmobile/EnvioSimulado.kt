package com.example.fittrackmobile

import android.view.View
import android.widget.Button
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun Fragment.simularEnvio(
    boton: Button,
    vararg acciones: View,
    alCompletar: () -> Unit
) {
    if (!boton.isEnabled) return

    val textoOriginal = boton.text
    boton.isEnabled = false
    acciones.forEach { it.isEnabled = false }
    boton.setText(R.string.envio_en_curso)

    // La espera se cancela si el usuario sale de la pantalla.
    viewLifecycleOwner.lifecycleScope.launch {
        delay(1_000)
        boton.text = textoOriginal
        boton.isEnabled = true
        acciones.forEach { it.isEnabled = true }
        alCompletar()
    }
}
