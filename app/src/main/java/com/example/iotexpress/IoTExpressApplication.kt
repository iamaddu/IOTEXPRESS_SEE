package com.example.iotexpress

import android.app.Application
import com.example.iotexpress.utils.DataSeeder
import com.google.firebase.FirebaseApp

class IoTExpressApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        DataSeeder.forceSeedData() // ← ADD THIS LINE, run app once, then delete this line
    }
}