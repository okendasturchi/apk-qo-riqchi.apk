package com.example.security.engine

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.example.security.model.ConfidenceLevel
import com.example.security.model.InstalledAppInfo
import com.example.security.model.RiskAssessment
import com.example.security.model.RiskEvidence
import com.example.security.model.RiskLevel
import com.example.security.model.ScanVerdict

class AppInventory(private val context: Context) {

  fun loadAllApps(): List<InstalledAppInfo> {
    val pm = context.packageManager

    val allInstalledApps =
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
        } else {
          @Suppress("DEPRECATION")
          pm.getInstalledApplications(0)
        }
      }.getOrDefault(emptyList())

    val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val launcherPackages =
      runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(
            launcherIntent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
          )
        } else {
          @Suppress("DEPRECATION")
          pm.queryIntentActivities(launcherIntent, PackageManager.MATCH_ALL)
        }.mapNotNull { it.activityInfo?.packageName }
      }.getOrDefault(emptySet()).toSet()

    val candidatePackages = linkedSetOf(context.packageName)
    allInstalledApps.forEach { appInfo ->
      val pkgName = appInfo.packageName
      val isSelf = pkgName == context.packageName
      val isSystem =
        !isSelf &&
          ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
            (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
      val hasCode = (appInfo.flags and ApplicationInfo.FLAG_HAS_CODE) != 0
      val appLabel =
        if (isSystem) {
          runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgName)
        } else {
          ""
        }
      if (
        shouldIncludePackage(
          packageName = pkgName,
          isSelfApp = isSelf,
          isSystemApp = isSystem,
          hasLauncherActivity = pkgName in launcherPackages,
          hasCode = hasCode,
          isEnabled = appInfo.enabled,
          appName = appLabel
        )
      ) {
        candidatePackages.add(pkgName)
      }
    }

    // Fallback when getInstalledApplications is restricted: still inspect launchable non-OS apps
    if (candidatePackages.size <= 1) {
      launcherPackages.forEach { pkgName ->
        val appInfo =
          runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              pm.getApplicationInfo(pkgName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
              @Suppress("DEPRECATION")
              pm.getApplicationInfo(pkgName, 0)
            }
          }.getOrNull()
        if (appInfo != null) {
          val isSelf = pkgName == context.packageName
          val isSystem =
            !isSelf &&
              ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
          val label =
            if (isSystem) {
              runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(pkgName)
            } else {
              ""
            }
          if (
            shouldIncludePackage(
              packageName = pkgName,
              isSelfApp = isSelf,
              isSystemApp = isSystem,
              hasLauncherActivity = true,
              hasCode = (appInfo.flags and ApplicationInfo.FLAG_HAS_CODE) != 0,
              isEnabled = appInfo.enabled,
              appName = label
            )
          ) {
            candidatePackages.add(pkgName)
          }
        }
      }
    }

    return candidatePackages
      .mapNotNull { pkgName -> inspectInstalledPackage(pkgName) }
      .sortedWith(
        compareByDescending<InstalledAppInfo> { it.isSelfApp }
          .thenByDescending { it.riskAssessment.score }
          .thenBy { it.appName.lowercase() }
      )
  }

  fun inspectInstalledPackage(packageName: String): InstalledAppInfo? {
    val pm = context.packageManager
    val pkgInfo = getPackageInfoCompat(pm, packageName) ?: return null
    val appInfo = pkgInfo.applicationInfo ?: return null

    val isSelf = packageName == context.packageName
    val appName =
      runCatching { pm.getApplicationLabel(appInfo).toString() }.getOrDefault(packageName)
    val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()

    val isSystemApp =
      !isSelf &&
        ((appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
          (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0)
    val isDebuggable = (appInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    val versionName = pkgInfo.versionName ?: "1.0"
    val versionCode =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        pkgInfo.longVersionCode
      } else {
        @Suppress("DEPRECATION")
        pkgInfo.versionCode.toLong()
      }

    val installerPackage = getInstallerPackageCompat(pm, packageName)
    val isUnknownOrigin =
      !isSelf &&
        !isSystemApp &&
        installerPackage != null &&
        installerPackage != "com.android.vending" &&
        installerPackage != "com.google.android.feedback"

    val permissions = pkgInfo.requestedPermissions?.toList().orEmpty().distinct()
    val dangerousPermissions = PermissionAnalyzer.filterDangerous(permissions)
    val signatureInfo = SignatureAnalyzer.analyze(pkgInfo)

    val riskAssessment =
      if (isSelf) {
        RiskAssessment(
          score = 0,
          riskLevel = RiskLevel.LOW,
          verdict = ScanVerdict.SAFE,
          confidence = ConfidenceLevel.HIGH,
          evidence =
            listOf(
              RiskEvidence(
                ruleId = "RULE_SELF_VERIFIED",
                titleKey = "ev_self_verified_title",
                explanationKey = "ev_self_verified_desc",
                severity = RiskLevel.LOW,
                weight = 0
              )
            )
        )
      } else {
        RiskEngine.evaluate(
          RiskEvaluationInput(
            knownThreatFamily = null,
            signatureInfo = signatureInfo,
            permissions = permissions,
            targetSdk = appInfo.targetSdkVersion,
            isDebuggable = isDebuggable,
            isUnknownOrigin = isUnknownOrigin,
            isSystemApp = isSystemApp,
            isParseIncomplete = false
          )
        )
      }

    return InstalledAppInfo(
      packageName = packageName,
      appName = appName,
      versionName = versionName,
      versionCode = versionCode,
      isSystemApp = isSystemApp,
      firstInstallTime = pkgInfo.firstInstallTime,
      lastUpdateTime = pkgInfo.lastUpdateTime,
      installerPackageName = installerPackage,
      targetSdk = appInfo.targetSdkVersion,
      minSdk = appInfo.minSdkVersion,
      isDebuggable = isDebuggable,
      permissions = permissions,
      dangerousPermissions = dangerousPermissions,
      signatureInfo = signatureInfo,
      riskAssessment = riskAssessment,
      icon = icon,
      isSelfApp = isSelf
    )
  }

  @Suppress("DEPRECATION")
  private fun getPackageInfoCompat(pm: PackageManager, packageName: String): PackageInfo? {
    val flags =
      PackageManager.GET_PERMISSIONS or
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
          PackageManager.GET_SIGNING_CERTIFICATES
        } else {
          PackageManager.GET_SIGNATURES
        }

    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(flags.toLong()))
      } else {
        pm.getPackageInfo(packageName, flags)
      }
    }.getOrNull()
  }

  @Suppress("DEPRECATION")
  private fun getInstallerPackageCompat(pm: PackageManager, packageName: String): String? {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        pm.getInstallSourceInfo(packageName).installingPackageName
      } else {
        pm.getInstallerPackageName(packageName)
      }
    }.getOrNull()
  }

  companion object {
    private val SYSTEM_SERVICE_PREFIXES = listOf(
      "com.google.android.gms",
      "com.google.android.gsf",
      "com.google.android.safetycore",
      "com.google.android.contactkeys",
      "com.google.android.verifier",
      "com.google.android.developerverifier",
      "com.google.android.webview",
      "com.google.android.permissioncontroller",
      "com.google.android.packageinstaller",
      "com.google.android.ext.",
      "com.google.android.adservices.",
      "com.google.android.as",
      "com.google.android.aicore",
      "com.google.android.tts",
      "com.google.android.marvin.",
      "com.google.android.setupwizard",
      "com.google.android.inputmethod.",
      "com.google.android.projection.",
      "com.google.android.overlay.",
      "com.google.android.dialer",
      "com.google.android.contacts",
      "com.google.android.settings.",
      "com.qualcomm.",
      "com.mediatek.",
      "org.codeaurora.",
      "com.sec.android.",
      "com.samsung.android.",
      "com.miui.",
      "com.xiaomi.",
      "com.coloros.",
      "com.oplus.",
      "com.vivo.",
      "com.huawei."
    )

    fun shouldIncludePackage(
      packageName: String,
      isSelfApp: Boolean,
      isSystemApp: Boolean,
      hasLauncherActivity: Boolean,
      hasCode: Boolean,
      isEnabled: Boolean,
      appName: String = ""
    ): Boolean {
      if (isSelfApp) return true
      if (!hasCode) return false
      if (!isSystemApp) return true
      if (!isEnabled || !hasLauncherActivity) return false
      return !isAndroidSystemService(packageName, appName)
    }

    fun isAndroidSystemService(packageName: String, appName: String = ""): Boolean {
      val pkg = packageName.lowercase()
      if (pkg == "android") return true
      if (pkg.startsWith("com.android.") && pkg != "com.android.chrome") return true
      if (SYSTEM_SERVICE_PREFIXES.any { pkg.startsWith(it) }) return true

      val label = appName.trim().lowercase()
      if (
        label.startsWith("android ") ||
          label.contains("safetycore") ||
          label.contains("key verifier") ||
          label.contains("developer verifier") ||
          label == "system ui" ||
          label.contains("package installer")
      ) {
        return true
      }
      return false
    }
  }
}
