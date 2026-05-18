package com.example.iotexpress

import android.app.Application
import com.google.firebase.FirebaseApp

class IoTExpressApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
    }
}