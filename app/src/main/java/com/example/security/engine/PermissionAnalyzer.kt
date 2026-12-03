package com.example.security.engine

import android.Manifest
import com.example.security.model.InstalledAppInfo
import com.example.security.model.PermissionCategory
import com.example.security.model.PermissionCategorySummary

object PermissionAnalyzer {

  private val dangerousPermissionsSet = setOf(
    Manifest.permission.CAMERA,
    Manifest.permission.RECORD_AUDIO,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
    Manifest.permission.ACCESS_BACKGROUND_LOCATION,
    Manifest.permission.READ_CONTACTS,
    Manifest.permission.WRITE_CONTACTS,
    Manifest.permission.READ_SMS,
    Manifest.permission.RECEIVE_SMS,
    Manifest.permission.SEND_SMS,
    Manifest.permission.READ_CALL_LOG,
    Manifest.permission.WRITE_CALL_LOG,
    Manifest.permission.PROCESS_OUTGOING_CALLS,
    Manifest.permission.CALL_PHONE,
    Manifest.permission.READ_EXTERNAL_STORAGE,
    Manifest.permission.WRITE_EXTERNAL_STORAGE,
    Manifest.permission.READ_MEDIA_IMAGES,
    Manifest.permission.READ_MEDIA_VIDEO,
    Manifest.permission.READ_MEDIA_AUDIO,
    Manifest.permission.READ_PHONE_STATE,
    Manifest.permission.READ_PHONE_NUMBERS,
    Manifest.permission.POST_NOTIFICATIONS,
    Manifest.permission.SYSTEM_ALERT_WINDOW,
    Manifest.permission.REQUEST_INSTALL_PACKAGES,
    Manifest.permission.BIND_ACCESSIBILITY_SERVICE,
    "android.permission.MANAGE_EXTERNAL_STORAGE",
    "android.permission.QUERY_ALL_PACKAGES"
  )

  fun filterDangerous(permissions: List<String>): List<String> =
    permissions.filter { it in dangerousPermissionsSet || it.contains("ACCESSIBILITY") }

  fun categorize(permission: String): PermissionCategory? =
    when (permission) {
      Manifest.permission.CAMERA -> PermissionCategory.CAMERA
      Manifest.permission.RECORD_AUDIO -> PermissionCategory.MICROPHONE
      Manifest.permission.ACCESS_FINE_LOCATION,
      Manifest.permission.ACCESS_COARSE_LOCATION,
      Manifest.permission.ACCESS_BACKGROUND_LOCATION -> PermissionCategory.LOCATION
      Manifest.permission.READ_CONTACTS,
      Manifest.permission.WRITE_CONTACTS,
      Manifest.permission.GET_ACCOUNTS -> PermissionCategory.CONTACTS
      Manifest.permission.READ_SMS,
      Manifest.permission.RECEIVE_SMS,
      Manifest.permission.SEND_SMS,
      "android.permission.RECEIVE_MMS" -> PermissionCategory.SMS
      Manifest.permission.READ_CALL_LOG,
      Manifest.permission.WRITE_CALL_LOG,
      Manifest.permission.PROCESS_OUTGOING_CALLS -> PermissionCategory.CALL_LOG
      Manifest.permission.READ_EXTERNAL_STORAGE,
      Manifest.permission.WRITE_EXTERNAL_STORAGE,
      Manifest.permission.READ_MEDIA_IMAGES,
      Manifest.permission.READ_MEDIA_VIDEO,
      Manifest.permission.READ_MEDIA_AUDIO,
      "android.permission.MANAGE_EXTERNAL_STORAGE" -> PermissionCategory.STORAGE
      Manifest.permission.BIND_ACCESSIBILITY_SERVICE -> PermissionCategory.ACCESSIBILITY
      Manifest.permission.POST_NOTIFICATIONS,
      "android.permission.BIND_NOTIFICATION_LISTENER_SERVICE" -> PermissionCategory.NOTIFICATIONS
      Manifest.permission.SYSTEM_ALERT_WINDOW -> PermissionCategory.OVERLAY
      Manifest.permission.READ_PHONE_STATE,
      Manifest.permission.READ_PHONE_NUMBERS,
      "android.permission.QUERY_ALL_PACKAGES" -> PermissionCategory.DEVICE_INFO
      else -> null
    }

  fun summarizeByCategory(apps: List<InstalledAppInfo>): List<PermissionCategorySummary> {
    return PermissionCategory.entries.map { category ->
      val matchingApps = apps.filter { app ->
        app.permissions.any { categorize(it) == category }
      }
      PermissionCategorySummary(
        category = category,
        matchingPackages = matchingApps.map { it.packageName },
        matchingAppNames = matchingApps.map { it.appName }
      )
    }
  }

  fun hasHighRiskCombination(permissions: List<String>): Boolean {
    val permSet = permissions.toSet()
    val hasSms =
      Manifest.permission.READ_SMS in permSet || Manifest.permission.RECEIVE_SMS in permSet
    val hasOverlayOrInstaller =
      Manifest.permission.SYSTEM_ALERT_WINDOW in permSet ||
        Manifest.permission.REQUEST_INSTALL_PACKAGES in permSet
    val hasAccessibility =
      Manifest.permission.BIND_ACCESSIBILITY_SERVICE in permSet
    val hasCallLogOrContacts =
      Manifest.permission.READ_CALL_LOG in permSet || Manifest.permission.READ_CONTACTS in permSet
    val hasBootOrBackgroundLocation =
      Manifest.permission.ACCESS_BACKGROUND_LOCATION in permSet

    return (hasSms && hasOverlayOrInstaller) ||
      (hasAccessibility && (hasSms || hasOverlayOrInstaller)) ||
      (hasSms && hasCallLogOrContacts && hasOverlayOrInstaller) ||
      (hasOverlayOrInstaller && hasBootOrBackgroundLocation && hasCallLogOrContacts)
  }

  fun shortName(permission: String): String =
    permission.substringAfterLast('.')
}
