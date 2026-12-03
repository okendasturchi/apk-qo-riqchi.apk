package com.example

import android.app.Application
import com.example.data.local.PreferencesStore
import com.example.data.local.SecurityDatabase
import com.example.security.engine.SecurityModule
import com.example.security.monitor.SecurityNotificationHelper

class ApkQoriqchiApp : Application() {
  val database: SecurityDatabase by lazy { SecurityDatabase.getInstance(this) }
  val preferencesStore: PreferencesStore by lazy { PreferencesStore(this) }
  val securityModule: SecurityModule by lazy {
    SecurityModule(this, database, preferencesStore)
  }

  override fun onCreate() {
    super.onCreate()
    SecurityNotificationHelper.ensureChannel(this)
  }
}
