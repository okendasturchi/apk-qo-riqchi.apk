package com.example.security.engine

import android.content.Context
import android.net.Uri
import com.example.data.local.ApkReportEntity
import com.example.data.local.AppPermissionEntity
import com.example.data.local.InstalledAppEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.SecurityDatabase
import com.example.data.local.SecurityNotificationEntity
import com.example.security.model.ApkAnalysisResult
import com.example.security.model.ConfidenceLevel
import com.example.security.model.DeviceSecurityStatus
import com.example.security.model.FolderApkEntry
import com.example.security.model.FullScanProgress
import com.example.security.model.FullScanStage
import com.example.security.model.FullScanStageId
import com.example.security.model.InstalledAppInfo
import com.example.security.model.RecommendationPriority
import com.example.security.model.RiskAssessment
import com.example.security.model.RiskEvidence
import com.example.security.model.RiskLevel
import com.example.security.model.ScanType
import com.example.security.model.ScanVerdict
import com.example.security.model.SecurityRecommendation
import com.example.security.model.SignatureInfoResult
import com.example.security.model.StageStatus
import com.example.security.monitor.SecurityNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class SecurityModule(
  private val context: Context,
  val database: SecurityDatabase,
  val preferencesStore: PreferencesStore
) {
  private val apkAnalyzer = ApkAnalyzer(context, database.threatDatabaseDao())
  private val appInventory = AppInventory(context)
  private val fileScanner = FileScanner(context)

  fun hasAllFilesAccess(): Boolean = fileScanner.hasAllFilesAccess()

  suspend fun loadInstalledApps(): List<InstalledAppInfo> =
    withContext(Dispatchers.IO) {
      val apps = appInventory.loadAllApps()
      val now = System.currentTimeMillis()
      val appEntities =
        apps.map { app ->
          InstalledAppEntity(
            packageName = app.packageName,
            appName = app.appName,
            versionName = app.versionName,
            isSystemApp = app.isSystemApp,
            installerPackage = app.installerPackageName,
            riskScore = app.riskAssessment.score,
            riskLevel = app.riskAssessment.riskLevel.name,
            dangerousPermissionCount = app.dangerousPermissions.size,
            lastScannedAt = now
          )
        }
      val permEntities =
        apps.flatMap { app ->
          app.permissions.mapNotNull { perm ->
            val category = PermissionAnalyzer.categorize(perm)
            val isDangerous = perm in app.dangerousPermissions
            if (category != null || isDangerous) {
              AppPermissionEntity(
                packageName = app.packageName,
                permissionName = perm,
                category = category?.name ?: "OTHER",
                isDangerous = isDangerous
              )
            } else {
              null
            }
          }
        }
      database.replaceAppCache(appEntities, permEntities)
      apps
    }

  suspend fun inspectSingleApp(packageName: String): InstalledAppInfo? =
    withContext(Dispatchers.IO) {
      appInventory.inspectInstalledPackage(packageName)
    }

  suspend fun scanApkUri(uri: Uri, saveToHistory: Boolean = true): ApkAnalysisResult =
    withContext(Dispatchers.IO) {
      val result = apkAnalyzer.analyzeUri(uri)
      if (saveToHistory && result.errorMessage == null) {
        val reportId = persistApkReport(result)
        database.scanHistoryDao().insertHistory(
          ScanHistoryEntity(
            scanType = ScanType.APK_FILE.name,
            targetName = result.appName.ifBlank { result.fileName },
            packageName = result.packageName,
            sha256 = result.sha256,
            riskScore = result.riskAssessment.score,
            riskLevel = result.riskAssessment.riskLevel.name,
            verdict = result.riskAssessment.verdict.name,
            confidence = result.riskAssessment.confidence.name,
            summaryText = "${result.fileName} • ${result.permissions.size} permissions"
          )
        )
        return@withContext result.copy(id = reportId)
      }
      result
    }

  suspend fun listTelegramAndDownloadApks(): List<FolderApkEntry> =
    withContext(Dispatchers.IO) {
      fileScanner.scanTelegramAndDownloadApks()
    }

  suspend fun syncTelegramAndDownloadApks(): List<FolderApkEntry> =
    withContext(Dispatchers.IO) {
      val entries = fileScanner.scanTelegramAndDownloadApks()
      if (fileScanner.hasAllFilesAccess()) {
        val existingReports = database.apkReportDao().getAllReportsOnce()
        val liveUris = entries.mapTo(hashSetOf()) { it.uriString }
        existingReports.forEach { report ->
          if (report.uriString.startsWith("file://") && report.uriString !in liveUris) {
            database.apkReportDao().deleteByUri(report.uriString)
          }
        }
        val scannedByUri = existingReports.associateBy { it.uriString }
        for (entry in entries.take(25)) {
          val previous = scannedByUri[entry.uriString]
          if (previous == null || previous.fileSizeBytes != entry.sizeBytes) {
            scanApkUri(Uri.parse(entry.uriString), saveToHistory = true)
          }
        }
      }
      entries
    }

  suspend fun listFolderApks(treeUri: Uri): Pair<String, List<FolderApkEntry>> =
    withContext(Dispatchers.IO) {
      fileScanner.listApksInTree(treeUri)
    }

  suspend fun deleteApkDocument(uri: Uri): Boolean =
    withContext(Dispatchers.IO) {
      val deleted = fileScanner.deleteDocument(uri)
      if (deleted) {
        database.apkReportDao().deleteByUri(uri.toString())
        preferencesStore.incrementDeletedApks()
      }
      deleted
    }

  fun inspectDevice(): DeviceSecurityStatus = DeviceInspector.inspect(context)

  fun runFullDeviceScan(): Flow<FullScanProgress> =
    flow {
      val stages =
        FullScanStageId.entries
          .map { FullScanStage(id = it, status = StageStatus.WAITING) }
          .toMutableList()

      fun snapshot(
        running: Boolean,
        fraction: Float,
        completed: Boolean = false,
        score: Int = 100,
        appsCount: Int = 0,
        apksCount: Int = 0,
        suspiciousCount: Int = 0,
        highRiskCount: Int = 0
      ) =
        FullScanProgress(
          isRunning = running,
          isCompleted = completed,
          progressFraction = fraction,
          stages = stages.toList(),
          overallScore = score,
          scannedAppsCount = appsCount,
          scannedApksCount = apksCount,
          suspiciousCount = suspiciousCount,
          highRiskCount = highRiskCount,
          summaryTimestamp = if (completed) System.currentTimeMillis() else 0L
        )

      // Stage 1: Installed Apps
      stages[0] = stages[0].copy(status = StageStatus.RUNNING)
      emit(snapshot(running = true, fraction = 0.08f))
      currentCoroutineContext().ensureActive()
      val apps = loadInstalledApps()
      stages[0] = stages[0].copy(status = StageStatus.COMPLETED, detail = "${apps.size}")
      emit(snapshot(running = true, fraction = 0.22f, appsCount = apps.size))

      // Stage 2: App Permissions
      stages[1] = stages[1].copy(status = StageStatus.RUNNING)
      emit(snapshot(running = true, fraction = 0.34f, appsCount = apps.size))
      currentCoroutineContext().ensureActive()
      val highRiskApps = apps.filter { !it.isSelfApp && it.riskAssessment.score >= 50 }
      val suspiciousApps = apps.filter { !it.isSelfApp && it.riskAssessment.score in 20..49 }
      stages[1] =
        stages[1].copy(
          status = if (highRiskApps.isNotEmpty()) StageStatus.WARNING else StageStatus.COMPLETED,
          detail = "${highRiskApps.size}"
        )
      emit(
        snapshot(
          running = true,
          fraction = 0.48f,
          appsCount = apps.size,
          suspiciousCount = suspiciousApps.size,
          highRiskCount = highRiskApps.size
        )
      )

      // Stage 3: Telegram & Download APK Files
      stages[2] = stages[2].copy(status = StageStatus.RUNNING)
      emit(snapshot(running = true, fraction = 0.56f, appsCount = apps.size))
      currentCoroutineContext().ensureActive()
      val discoveredApks = fileScanner.scanTelegramAndDownloadApks()
      val scannedApks = mutableListOf<ApkAnalysisResult>()
      for (entry in discoveredApks.take(25)) {
        currentCoroutineContext().ensureActive()
        val apkResult = scanApkUri(Uri.parse(entry.uriString), saveToHistory = true)
        if (apkResult.errorMessage == null) {
          scannedApks += apkResult
        }
      }
      val riskyApks = scannedApks.filter { it.riskAssessment.score >= 50 }
      stages[2] =
        stages[2].copy(
          status =
            when {
              !fileScanner.hasAllFilesAccess() -> StageStatus.SKIPPED
              riskyApks.isNotEmpty() -> StageStatus.WARNING
              else -> StageStatus.COMPLETED
            },
          detail = "${scannedApks.size}"
        )
      emit(
        snapshot(
          running = true,
          fraction = 0.72f,
          appsCount = apps.size,
          apksCount = scannedApks.size,
          suspiciousCount = suspiciousApps.size,
          highRiskCount = highRiskApps.size + riskyApks.size
        )
      )

      // Stage 4: Signatures
      stages[3] = stages[3].copy(status = StageStatus.RUNNING)
      emit(snapshot(running = true, fraction = 0.80f, appsCount = apps.size, apksCount = scannedApks.size))
      currentCoroutineContext().ensureActive()
      val unsignedOrDebug =
        apps.count {
          !it.isSelfApp &&
            (!it.signatureInfo.isSigned || (it.signatureInfo.isDebugCertificate && !it.isSystemApp))
        }
      stages[3] =
        stages[3].copy(
          status = if (unsignedOrDebug > 0) StageStatus.WARNING else StageStatus.COMPLETED,
          detail = "$unsignedOrDebug"
        )

      // Stage 5: Risk Assessment
      stages[4] = stages[4].copy(status = StageStatus.RUNNING)
      emit(snapshot(running = true, fraction = 0.94f, appsCount = apps.size, apksCount = scannedApks.size))
      currentCoroutineContext().ensureActive()

      val totalRiskPenalty =
        (highRiskApps.size * 10) +
          (riskyApks.size * 15) +
          (suspiciousApps.size * 3)
      val securityScore = (100 - totalRiskPenalty).coerceIn(15, 100)
      val overallRisk = RiskEngine.scoreToRiskLevel(100 - securityScore)
      val overallVerdict =
        when {
          riskyApks.any { it.riskAssessment.verdict == ScanVerdict.MALICIOUS } -> ScanVerdict.MALICIOUS
          highRiskApps.isNotEmpty() || riskyApks.isNotEmpty() -> ScanVerdict.SUSPICIOUS
          else -> ScanVerdict.SAFE
        }

      val now = System.currentTimeMillis()
      val deviceStatus = DeviceInspector.inspect(context)
      database.scanHistoryDao().insertHistory(
        ScanHistoryEntity(
          scanType = ScanType.FULL_DEVICE.name,
          targetName = "${deviceStatus.manufacturer} ${deviceStatus.model}".trim(),
          packageName = "device.full.audit",
          sha256 = "",
          riskScore = 100 - securityScore,
          riskLevel = overallRisk.name,
          verdict = overallVerdict.name,
          confidence = ConfidenceLevel.HIGH.name,
          summaryText =
            "${apps.size} apps • ${scannedApks.size} APKs • ${highRiskApps.size + riskyApks.size} risks",
          timestamp = now
        )
      )
      preferencesStore.updateLastFullScan(now, securityScore)

      val prefs = preferencesStore.preferencesFlow.first()
      if (riskyApks.isNotEmpty()) {
        val alertTitle = "Telegram / Download APK: ${riskyApks.first().appName}"
        val alertMsg = "${riskyApks.size} ta shubhali/xavfli APK fayl topildi"
        database.notificationDao().insertNotification(
          SecurityNotificationEntity(
            title = alertTitle,
            message = alertMsg,
            packageName = riskyApks.first().packageName,
            severity = riskyApks.first().riskAssessment.riskLevel.name,
            createdAt = now
          )
        )
        if (prefs.notificationsEnabled) {
          SecurityNotificationHelper.postAlert(context, alertTitle, alertMsg, 7001)
        }
      } else {
        database.notificationDao().insertNotification(
          SecurityNotificationEntity(
            title = "App Security Scan Completed",
            message = "Score: $securityScore/100 • Apps: ${apps.size} • APKs: ${scannedApks.size}",
            packageName = null,
            severity = overallRisk.name,
            createdAt = now
          )
        )
      }

      stages[4] = stages[4].copy(status = StageStatus.COMPLETED)
      emit(
        snapshot(
          running = false,
          fraction = 1f,
          completed = true,
          score = securityScore,
          appsCount = apps.size,
          apksCount = scannedApks.size,
          suspiciousCount = suspiciousApps.size,
          highRiskCount = highRiskApps.size + riskyApks.size
        )
      )
    }.flowOn(Dispatchers.IO)

  fun buildRecommendations(
    apps: List<InstalledAppInfo>,
    device: DeviceSecurityStatus,
    lastScanTimestamp: Long
  ): List<SecurityRecommendation> {
    val recs = mutableListOf<SecurityRecommendation>()

    val highRisk = apps.filter { !it.isSelfApp && it.riskAssessment.score >= 50 }
    if (highRisk.isNotEmpty()) {
      recs +=
        SecurityRecommendation(
          id = "rec_high_risk_apps",
          priority = RecommendationPriority.HIGH,
          titleKey = "rec_high_risk_title",
          explanationKey = "rec_high_risk_desc",
          actionRoute = "apps",
          extraPackage = highRisk.first().packageName
        )
    }

    val accessibilityApps =
      apps.filter { app ->
        !app.isSelfApp &&
          !app.isSystemApp &&
          app.permissions.any { it.contains("ACCESSIBILITY", ignoreCase = true) }
      }
    if (accessibilityApps.isNotEmpty()) {
      recs +=
        SecurityRecommendation(
          id = "rec_accessibility",
          priority = RecommendationPriority.HIGH,
          titleKey = "rec_accessibility_title",
          explanationKey = "rec_accessibility_desc",
          actionRoute = "permissions"
        )
    }

    if (device.adbEnabledStatus == "ENABLED") {
      recs +=
        SecurityRecommendation(
          id = "rec_adb",
          priority = RecommendationPriority.MEDIUM,
          titleKey = "rec_adb_title",
          explanationKey = "rec_adb_desc",
          actionRoute = "device_security"
        )
    }

    if (lastScanTimestamp == 0L) {
      recs +=
        SecurityRecommendation(
          id = "rec_first_scan",
          priority = RecommendationPriority.MEDIUM,
          titleKey = "rec_first_scan_title",
          explanationKey = "rec_first_scan_desc",
          actionRoute = "full_scan"
        )
    }

    recs +=
      SecurityRecommendation(
        id = "rec_apk_verify",
        priority = RecommendationPriority.LOW,
        titleKey = "rec_apk_verify_title",
        explanationKey = "rec_apk_verify_desc",
        actionRoute = "apk_scanner"
      )

    recs +=
      SecurityRecommendation(
        id = "rec_patch",
        priority = RecommendationPriority.LOW,
        titleKey = "rec_patch_title",
        explanationKey = "rec_patch_desc",
        actionRoute = "device_security"
      )

    return recs
  }

  suspend fun getApkReportById(id: Long): ApkAnalysisResult? =
    withContext(Dispatchers.IO) {
      database.apkReportDao().getReportById(id)?.toDomain()
    }

  suspend fun getApkReportBySha256(sha256: String): ApkAnalysisResult? =
    withContext(Dispatchers.IO) {
      database.apkReportDao().getLatestBySha256(sha256)?.toDomain()
    }

  fun buildSecurityReportJson(
    score: Int,
    apps: List<InstalledAppInfo>,
    device: DeviceSecurityStatus,
    historyCount: Int
  ): String {
    val root = JSONObject()
    root.put("app", "APK Qo‘riqchi")
    root.put("generatedAt", System.currentTimeMillis())
    root.put("securityScore", score)
    root.put("installedAppsCount", apps.size)
    root.put("historyEntriesCount", historyCount)
    root.put(
      "device",
      JSONObject().apply {
        put("manufacturer", device.manufacturer)
        put("model", device.model)
        put("androidVersion", device.androidVersion)
        put("apiLevel", device.apiLevel)
        put("securityPatch", device.securityPatch)
        put("adbEnabled", device.adbEnabledStatus)
      }
    )
    val findingsArray = JSONArray()
    apps.filter { !it.isSelfApp && it.riskAssessment.score >= 20 }.forEach { app ->
      findingsArray.put(
        JSONObject().apply {
          put("packageName", app.packageName)
          put("appName", app.appName)
          put("riskScore", app.riskAssessment.score)
          put("riskLevel", app.riskAssessment.riskLevel.name)
          put("dangerousPermissions", app.dangerousPermissions.size)
        }
      )
    }
    root.put("riskFindings", findingsArray)
    return root.toString(2)
  }

  private suspend fun persistApkReport(result: ApkAnalysisResult): Long {
    val evidenceArray = JSONArray()
    result.riskAssessment.evidence.forEach { ev ->
      evidenceArray.put(
        JSONObject().apply {
          put("ruleId", ev.ruleId)
          put("titleKey", ev.titleKey)
          put("explanationKey", ev.explanationKey)
          put("detailValue", ev.detailValue)
          put("severity", ev.severity.name)
          put("weight", ev.weight)
        }
      )
    }
    val entity =
      ApkReportEntity(
        uriString = result.uriString,
        fileName = result.fileName,
        fileSizeBytes = result.fileSizeBytes,
        sha256 = result.sha256,
        packageName = result.packageName,
        appName = result.appName,
        versionName = result.versionName,
        versionCode = result.versionCode,
        minSdk = result.minSdk,
        targetSdk = result.targetSdk,
        isDebuggable = result.isDebuggable,
        allowBackup = result.allowBackup,
        isSigned = result.signatureInfo.isSigned,
        isDebugCertificate = result.signatureInfo.isDebugCertificate,
        certFingerprint = result.signatureInfo.sha256Fingerprint,
        certSubject = result.signatureInfo.subjectDn,
        permissionsSerialized = result.permissions.joinToString("\n"),
        evidenceSerialized = evidenceArray.toString(),
        riskScore = result.riskAssessment.score,
        riskLevel = result.riskAssessment.riskLevel.name,
        verdict = result.riskAssessment.verdict.name,
        confidence = result.riskAssessment.confidence.name,
        scannedAt = result.scannedAtMillis
      )
    return database.apkReportDao().insertReport(entity)
  }

  private fun ApkReportEntity.toDomain(): ApkAnalysisResult {
    val evidenceList = mutableListOf<RiskEvidence>()
    runCatching {
      val arr = JSONArray(evidenceSerialized)
      for (i in 0 until arr.length()) {
        val obj = arr.getJSONObject(i)
        evidenceList +=
          RiskEvidence(
            ruleId = obj.optString("ruleId"),
            titleKey = obj.optString("titleKey"),
            explanationKey = obj.optString("explanationKey"),
            detailValue = obj.optString("detailValue"),
            severity =
              runCatching { RiskLevel.valueOf(obj.optString("severity")) }
                .getOrDefault(RiskLevel.UNKNOWN),
            weight = obj.optInt("weight", 0)
          )
      }
    }
    return ApkAnalysisResult(
      id = id,
      uriString = uriString,
      fileName = fileName,
      fileSizeBytes = fileSizeBytes,
      sha256 = sha256,
      packageName = packageName,
      appName = appName,
      versionName = versionName,
      versionCode = versionCode,
      minSdk = minSdk,
      targetSdk = targetSdk,
      isDebuggable = isDebuggable,
      allowBackup = allowBackup,
      signatureInfo =
        SignatureInfoResult(
          isSigned = isSigned,
          isDebugCertificate = isDebugCertificate,
          sha256Fingerprint = certFingerprint,
          subjectDn = certSubject,
          issuerDn = certSubject,
          statusLabel =
            when {
              !isSigned -> "UNSIGNED"
              isDebugCertificate -> "DEBUG_SIGNED"
              else -> "VALID_SIGNED"
            }
        ),
      permissions = permissionsSerialized.lines().filter { it.isNotBlank() },
      riskAssessment =
        RiskAssessment(
          score = riskScore,
          riskLevel = runCatching { RiskLevel.valueOf(riskLevel) }.getOrDefault(RiskLevel.UNKNOWN),
          verdict = runCatching { ScanVerdict.valueOf(verdict) }.getOrDefault(ScanVerdict.UNKNOWN),
          confidence =
            runCatching { ConfidenceLevel.valueOf(confidence) }.getOrDefault(ConfidenceLevel.MEDIUM),
          evidence = evidenceList
        ),
      scannedAtMillis = scannedAt
    )
  }
}
