package com.example.security.model

import android.graphics.drawable.Drawable

enum class RiskLevel {
  LOW,
  MEDIUM,
  HIGH,
  CRITICAL,
  UNKNOWN
}

enum class ScanVerdict {
  SAFE,
  SUSPICIOUS,
  MALICIOUS,
  UNKNOWN
}

enum class ConfidenceLevel {
  HIGH,
  MEDIUM,
  LOW
}

enum class ScanType {
  FULL_DEVICE,
  APK_FILE,
  FOLDER_APK,
  APP_AUDIT
}

enum class PermissionCategory {
  CAMERA,
  MICROPHONE,
  LOCATION,
  CONTACTS,
  SMS,
  CALL_LOG,
  STORAGE,
  ACCESSIBILITY,
  NOTIFICATIONS,
  OVERLAY,
  DEVICE_INFO
}

data class RiskEvidence(
  val ruleId: String,
  val titleKey: String,
  val explanationKey: String,
  val detailValue: String = "",
  val severity: RiskLevel,
  val weight: Int
)

data class RiskAssessment(
  val score: Int,
  val riskLevel: RiskLevel,
  val verdict: ScanVerdict,
  val confidence: ConfidenceLevel,
  val evidence: List<RiskEvidence>
)

data class SignatureInfoResult(
  val isSigned: Boolean,
  val isDebugCertificate: Boolean,
  val sha256Fingerprint: String,
  val subjectDn: String,
  val issuerDn: String,
  val statusLabel: String
)

data class ApkAnalysisResult(
  val id: Long = 0L,
  val uriString: String,
  val fileName: String,
  val fileSizeBytes: Long,
  val sha256: String,
  val packageName: String,
  val appName: String,
  val versionName: String,
  val versionCode: Long,
  val minSdk: Int,
  val targetSdk: Int,
  val isDebuggable: Boolean,
  val allowBackup: Boolean,
  val signatureInfo: SignatureInfoResult,
  val permissions: List<String>,
  val riskAssessment: RiskAssessment,
  val scannedAtMillis: Long = System.currentTimeMillis(),
  val errorMessage: String? = null
)

data class InstalledAppInfo(
  val packageName: String,
  val appName: String,
  val versionName: String,
  val versionCode: Long,
  val isSystemApp: Boolean,
  val firstInstallTime: Long,
  val lastUpdateTime: Long,
  val installerPackageName: String?,
  val targetSdk: Int,
  val minSdk: Int,
  val isDebuggable: Boolean,
  val permissions: List<String>,
  val dangerousPermissions: List<String>,
  val signatureInfo: SignatureInfoResult,
  val riskAssessment: RiskAssessment,
  val icon: Drawable? = null,
  val isSelfApp: Boolean = false
)

data class PermissionCategorySummary(
  val category: PermissionCategory,
  val matchingPackages: List<String>,
  val matchingAppNames: List<String>
)

data class FolderApkEntry(
  val uriString: String,
  val fileName: String,
  val sizeBytes: Long,
  val lastModifiedMillis: Long,
  val lastResult: ApkAnalysisResult? = null
)

enum class FullScanStageId {
  INSTALLED_APPS,
  APP_PERMISSIONS,
  APK_FILES,
  SIGNATURES,
  RISK_ASSESSMENT
}

enum class StageStatus {
  WAITING,
  RUNNING,
  COMPLETED,
  WARNING,
  FAILED,
  SKIPPED
}

data class FullScanStage(
  val id: FullScanStageId,
  val status: StageStatus,
  val detail: String = ""
)

data class FullScanProgress(
  val isRunning: Boolean,
  val isCancelled: Boolean = false,
  val isCompleted: Boolean = false,
  val progressFraction: Float = 0f,
  val stages: List<FullScanStage> = emptyList(),
  val overallScore: Int = 100,
  val scannedAppsCount: Int = 0,
  val scannedApksCount: Int = 0,
  val suspiciousCount: Int = 0,
  val highRiskCount: Int = 0,
  val summaryTimestamp: Long = 0L
)

enum class RecommendationPriority {
  HIGH,
  MEDIUM,
  LOW
}

data class SecurityRecommendation(
  val id: String,
  val priority: RecommendationPriority,
  val titleKey: String,
  val explanationKey: String,
  val actionRoute: String,
  val extraPackage: String? = null
)

data class DeviceSecurityStatus(
  val manufacturer: String,
  val model: String,
  val androidVersion: String,
  val apiLevel: Int,
  val securityPatch: String,
  val isDebugBuild: Boolean,
  val adbEnabledStatus: String,
  val unknownSourcesStatus: String,
  val playProtectStatus: String,
  val verifiedBootStatus: String
)
