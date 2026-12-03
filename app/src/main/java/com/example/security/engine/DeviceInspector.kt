package com.example.security.engine

import android.content.Context
import android.os.Build
import android.provider.Settings
import com.example.security.model.DeviceSecurityStatus

object DeviceInspector {

  fun inspect(context: Context): DeviceSecurityStatus {
    val patchLevel = Build.VERSION.SECURITY_PATCH.takeIf { it.isNotBlank() } ?: "UNKNOWN"

    val isDebugBuild =
      Build.TYPE.equals("userdebug", ignoreCase = true) ||
        Build.TYPE.equals("eng", ignoreCase = true) ||
        Build.TAGS.orEmpty().contains("test-keys", ignoreCase = true)

    val adbStatus = runCatching {
      val adb = Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0)
      if (adb == 1) "ENABLED" else "DISABLED"
    }.getOrDefault("UNKNOWN")

    // On Android 8+, install-unknown-apps is per-app and cannot be enumerated globally without privileged APIs.
    // Calling canRequestPackageInstalls() requires declaring REQUEST_INSTALL_PACKAGES, which this app intentionally omits.
    val unknownSourcesStatus =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        "PER_APP_RESTRICTED"
      } else {
        @Suppress("DEPRECATION")
        runCatching {
          val legacy =
            Settings.Secure.getInt(context.contentResolver, Settings.Secure.INSTALL_NON_MARKET_APPS, 0)
          if (legacy == 1) "ENABLED" else "DISABLED"
        }.getOrDefault("UNKNOWN")
      }

    val verifiedBoot =
      if (isDebugBuild) "UNVERIFIED_OR_TEST_KEYS" else "STANDARD_USER_BUILD"

    return DeviceSecurityStatus(
      manufacturer = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() },
      model = Build.MODEL.orEmpty(),
      androidVersion = Build.VERSION.RELEASE.orEmpty(),
      apiLevel = Build.VERSION.SDK_INT,
      securityPatch = patchLevel,
      isDebugBuild = isDebugBuild,
      adbEnabledStatus = adbStatus,
      unknownSourcesStatus = unknownSourcesStatus,
      // Play Protect status requires private Play Services APIs; report honestly as UNKNOWN
      playProtectStatus = "UNKNOWN",
      verifiedBootStatus = verifiedBoot
    )
  }
}
