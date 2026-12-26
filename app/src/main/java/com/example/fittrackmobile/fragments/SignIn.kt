package com.example.fittrackmobile.fragments

import android.widget.Toast
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.example.fittrackmobile.BuildConfig
import com.example.fittrackmobile.R
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

internal fun Fragment.openHome() {
    findNavController().navigate(R.id.homeFragment, null, navOptions {
        popUpTo(R.id.nav_graph) { inclusive = true }
    })
}

internal fun Fragment.googleSignIn(exchange: (String) -> Unit) {
    if (BuildConfig.GOOGLE_ID.isBlank()) return
    viewLifecycleOwner.lifecycleScope.launch {
        try {
            val option = GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_ID).build()
            val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
            val credential = CredentialManager.create(requireContext())
                .getCredential(requireActivity(), request).credential
            require(credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL)
            exchange(GoogleIdTokenCredential.createFrom(credential.data).idToken)
        } catch (_: GetCredentialCancellationException) {
            // The user dismissed the account selector.
        } catch (_: NoCredentialException) {
            context?.let { Toast.makeText(it, R.string.google_failed, Toast.LENGTH_LONG).show() }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            context?.let { Toast.makeText(it, R.string.google_failed, Toast.LENGTH_LONG).show() }
        }
    }
}
