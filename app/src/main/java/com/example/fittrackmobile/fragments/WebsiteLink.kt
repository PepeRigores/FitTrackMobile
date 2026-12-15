package com.example.fittrackmobile.fragments

import android.content.ActivityNotFoundException
import android.content.Intent
import android.view.View
import android.widget.Toast
import androidx.core.net.toUri
import com.example.fittrackmobile.R

private const val WEBSITE = "https://fitness-tracker-khaki-eight.vercel.app/"

internal fun View.linkToWebsite() {
    contentDescription = context.getString(R.string.open_website)
    setOnClickListener {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, WEBSITE.toUri()))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, R.string.missing, Toast.LENGTH_SHORT).show()
        }
    }
}
