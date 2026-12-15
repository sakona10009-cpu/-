package com.example

import android.app.Application
import com.example.notifications.EncouragementNotifier
import com.google.firebase.FirebaseApp

class RifqatApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseApp.initializeApp(this)
        EncouragementNotifier(this).ensureChannels()
    }
}
