package com.example.fittrackmobile

import android.app.Application
import com.example.fittrackmobile.data.FitApi
import com.example.fittrackmobile.data.SecureSession

class FitApp : Application() {
    override fun onCreate() {
        super.onCreate()
        api = FitApi(BuildConfig.API_URL, SecureSession(this))
    }

    companion object {
        lateinit var api: FitApi
            private set
    }
}
