package com.example

import android.app.Application
import android.util.Log
import com.example.firebase.FirebaseInitializer

class PnpApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    when (val initResult = FirebaseInitializer.ensureInitialized(this)) {
      is FirebaseInitializer.InitResult.Ready -> {
        Log.d("PnpApplication", initResult.diagnosticMessage)
      }
      is FirebaseInitializer.InitResult.Failed -> {
        Log.e("PnpApplication", "Firebase startup initialization failed: ${initResult.reason}", initResult.error)
      }
    }
  }
}
