package com.example.fittrackmobile.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import com.example.fittrackmobile.R
import com.example.fittrackmobile.databinding.FragmentContactBinding

class ContactFragment : Fragment(R.layout.fragment_contact) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentContactBinding.bind(view)
        val phone = getString(R.string.phone)
        val email = getString(R.string.address)
        binding.details.text = getString(R.string.details, phone, email)
        binding.call.setOnClickListener { open(Intent.ACTION_DIAL, "tel:$phone") }
        binding.chat.setOnClickListener { open(Intent.ACTION_VIEW, "https://wa.me/${phone.drop(1)}") }
        binding.emailAction.setOnClickListener { open(Intent.ACTION_SENDTO, "mailto:$email") }
    }

    private fun open(action: String, uri: String) {
        try {
            val intent = Intent(action, uri.toUri())
            if (action == Intent.ACTION_SENDTO) {
                intent.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.email_subject))
            }
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(requireContext(), R.string.missing, Toast.LENGTH_SHORT).show()
        }
    }
}
