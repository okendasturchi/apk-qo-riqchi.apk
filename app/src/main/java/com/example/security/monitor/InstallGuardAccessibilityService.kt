package com.example.security.monitor

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.example.data.local.AppLanguage
import com.example.data.local.PreferencesStore
import com.example.data.local.SecurityDatabase
import com.example.data.local.SecurityNotificationEntity
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class InstallGuardAccessibilityService : AccessibilityService() {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val lastAlertTimestamp = AtomicLong(0L)

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    val pkg = event.packageName?.toString().orEmpty()
    if (pkg !in INSTALLER_PACKAGES) return

    val root = rootInActiveWindow ?: return
    val visibleTexts = mutableListOf<String>()
    collectTexts(root, visibleTexts)
    val joined = visibleTexts.joinToString(" ").lowercase()
    if (joined.isBlank()) return

    val now = System.currentTimeMillis()
    val prev = lastAlertTimestamp.get()
    if (now - prev < 3500L) return

    scope.launch {
      val prefsStore = PreferencesStore(applicationContext)
      val prefs = prefsStore.preferencesFlow.first()
      if (!prefs.installGuardEnabled) return@launch

      val db = SecurityDatabase.getInstance(applicationContext)
      val flaggedReports = db.apkReportDao().getFlaggedReports()

      val matchedMalicious =
        flaggedReports.firstOrNull { report ->
          val appLabel = report.appName.lowercase()
          val fileName = report.fileName.removeSuffix(".apk").lowercase()
          (appLabel.length >= 3 && joined.contains(appLabel)) ||
            (fileName.length >= 3 && joined.contains(fileName)) ||
            (report.packageName.length >= 5 && joined.contains(report.packageName.lowercase()))
        } ?: return@launch

      if (!lastAlertTimestamp.compareAndSet(prev, now)) return@launch

      val isMalicious = matchedMalicious.verdict == "MALICIOUS" || matchedMalicious.riskScore >= 75
      val appTitle = matchedMalicious.appName.ifBlank { matchedMalicious.fileName }
      val (alertTitle, alertBody) =
        when (prefs.language) {
          AppLanguage.UZ ->
            if (isMalicious) {
              "APK Qo‘riqchi • $appTitle" to "Xavfli APK o‘rnatish to‘xtatildi!"
            } else {
              "APK Qo‘riqchi • $appTitle" to "Shubhali APK o‘rnatilmoqda — ehtiyot bo‘ling!"
            }
          AppLanguage.RU ->
            if (isMalicious) {
              "APK Qo‘riqchi • $appTitle" to "Установка опасного APK остановлена!"
            } else {
              "APK Qo‘riqchi • $appTitle" to "Устанавливается подозрительный APK!"
            }
          AppLanguage.EN ->
            if (isMalicious) {
              "APK Qo‘riqchi • $appTitle" to "Unsafe APK installation was stopped!"
            } else {
              "APK Qo‘riqchi • $appTitle" to "Suspicious APK installation detected!"
            }
        }

      db.notificationDao().insertNotification(
        SecurityNotificationEntity(
          title = alertTitle,
          message = alertBody,
          packageName = matchedMalicious.packageName,
          severity = matchedMalicious.riskLevel
        )
      )
      SecurityNotificationHelper.postAlert(
        context = applicationContext,
        title = alertTitle,
        body = alertBody,
        notificationId = matchedMalicious.packageName.ifBlank { matchedMalicious.fileName }.hashCode()
      )
      if (isMalicious) {
        prefsStore.incrementBlockedApks()
        val clickedCancel = tryClickCancelButton(root)
        if (!clickedCancel) {
          performGlobalAction(GLOBAL_ACTION_BACK)
        }
      }
    }
  }

  override fun onInterrupt() = Unit

  private fun collectTexts(node: AccessibilityNodeInfo, out: MutableList<String>) {
    node.text?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
    node.contentDescription?.toString()?.takeIf { it.isNotBlank() }?.let { out.add(it) }
    for (i in 0 until node.childCount) {
      val child = node.getChild(i) ?: continue
      collectTexts(child, out)
    }
  }

  private fun tryClickCancelButton(node: AccessibilityNodeInfo): Boolean {
    val label =
      (node.text?.toString() ?: node.contentDescription?.toString()).orEmpty().trim().lowercase()
    if (node.isClickable && label.isNotEmpty() && CANCEL_LABELS.any { label == it || label.contains(it) }) {
      return node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }
    for (i in 0 until node.childCount) {
      val child = node.getChild(i) ?: continue
      if (tryClickCancelButton(child)) return true
    }
    return false
  }

  companion object {
    private val INSTALLER_PACKAGES = setOf(
      "com.android.packageinstaller",
      "com.google.android.packageinstaller",
      "com.samsung.android.packageinstaller",
      "com.miui.packageinstaller",
      "com.miui.global.packageinstaller",
      "com.oplus.packageinstaller",
      "com.coloros.packageinstaller",
      "com.vivo.packageinstaller",
      "com.huawei.packageinstaller",
      "org.lineageos.packageinstaller"
    )

    private val CANCEL_LABELS =
      setOf("cancel", "bekor qilish", "отмена", "close", "rad etish", "yopish", "закрыть", "отклонить")

    fun isServiceEnabled(context: Context): Boolean {
      val expectedComponent =
        ComponentName(context, InstallGuardAccessibilityService::class.java).flattenToString()
      val enabledServices =
        Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
      val splitter = TextUtils.SimpleStringSplitter(':')
      splitter.setString(enabledServices)
      while (splitter.hasNext()) {
        if (splitter.next().equals(expectedComponent, ignoreCase = true)) {
          return true
        }
      }
      return false
    }
  }
}
