package com.example.security.monitor

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesStore
import com.example.data.local.SecurityDatabase
import com.example.data.local.SecurityNotificationEntity
import com.example.security.engine.AppInventory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PackageMonitorReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_PACKAGE_ADDED && action != Intent.ACTION_PACKAGE_REPLACED) return
    val packageName = intent.data?.schemeSpecificPart ?: return
    if (packageName == context.packageName) return

    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = PreferencesStore(context).preferencesFlow.first()
        if (!prefs.monitorNewAppsEnabled) return@launch

        val appInfo = AppInventory(context).inspectInstalledPackage(packageName) ?: return@launch
        if (appInfo.isSystemApp && AppInventory.isAndroidSystemService(packageName, appInfo.appName)) {
          return@launch
        }

        val isRisky = appInfo.riskAssessment.score >= 20
        val isFromPlay = appInfo.installerPackageName == "com.android.vending"
        // Do not spam the user with notifications for ordinary safe Google Play updates
        if (!isRisky && isFromPlay) return@launch

        val db = SecurityDatabase.getInstance(context)
        val appName = appInfo.appName.ifBlank { packageName }
        val (alertTitle, alertBody) =
          when (prefs.language) {
            AppLanguage.UZ ->
              if (appInfo.riskAssessment.score >= 50) {
                "Xavfli ilova aniqlandi: $appName" to "Bu ilova sezgir ruxsatlar so‘ramoqda. Tekshirib ko‘ring."
              } else {
                "Yangi ilova o‘rnatildi: $appName" to "Tashqi manbadan o‘rnatilgan. APK Qo‘riqchida tekshiring."
              }
            AppLanguage.RU ->
              if (appInfo.riskAssessment.score >= 50) {
                "Обнаружено опасное приложение: $appName" to "Запрашивает важные разрешения. Рекомендуем проверить."
              } else {
                "Новое приложение: $appName" to "Установлено не из Google Play. Проверьте в APK Qo‘riqchi."
              }
            AppLanguage.EN ->
              if (appInfo.riskAssessment.score >= 50) {
                "Unsafe app detected: $appName" to "Requests sensitive access. Please check it."
              } else {
                "New app installed: $appName" to "Installed outside Google Play. Check it in APK Qo‘riqchi."
              }
          }

        db.notificationDao().insertNotification(
          SecurityNotificationEntity(
            title = alertTitle,
            message = alertBody,
            packageName = packageName,
            severity = appInfo.riskAssessment.riskLevel.name
          )
        )

        if (prefs.notificationsEnabled) {
          SecurityNotificationHelper.postAlert(
            context = context,
            title = alertTitle,
            body = alertBody,
            notificationId = packageName.hashCode()
          )
        }
      } finally {
        pendingResult.finish()
      }
    }
  }
}
