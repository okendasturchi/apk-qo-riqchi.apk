package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
  tableName = "scan_history",
  indices = [Index(value = ["timestamp"]), Index(value = ["verdict"]), Index(value = ["sha256"])]
)
data class ScanHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val scanType: String,
  val targetName: String,
  val packageName: String,
  val sha256: String,
  val riskScore: Int,
  val riskLevel: String,
  val verdict: String,
  val confidence: String,
  val summaryText: String,
  val timestamp: Long = System.currentTimeMillis()
)

@Entity(
  tableName = "apk_reports",
  indices = [Index(value = ["sha256"]), Index(value = ["scannedAt"])]
)
data class ApkReportEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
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
  val isSigned: Boolean,
  val isDebugCertificate: Boolean,
  val certFingerprint: String,
  val certSubject: String,
  val permissionsSerialized: String,
  val evidenceSerialized: String,
  val riskScore: Int,
  val riskLevel: String,
  val verdict: String,
  val confidence: String,
  val scannedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_apps")
data class InstalledAppEntity(
  @PrimaryKey val packageName: String,
  val appName: String,
  val versionName: String,
  val isSystemApp: Boolean,
  val installerPackage: String?,
  val riskScore: Int,
  val riskLevel: String,
  val dangerousPermissionCount: Int,
  val lastScannedAt: Long
)

@Entity(
  tableName = "app_permissions",
  indices = [Index(value = ["packageName"]), Index(value = ["category"])]
)
data class AppPermissionEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val packageName: String,
  val permissionName: String,
  val category: String,
  val isDangerous: Boolean
)

@Entity(
  tableName = "threat_hashes",
  indices = [Index(value = ["sha256"], unique = true)]
)
data class ThreatHashEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val sha256: String,
  val familyName: String,
  val severity: String,
  val addedAt: Long
)

@Entity(tableName = "security_rules")
data class SecurityRuleEntity(
  @PrimaryKey val ruleId: String,
  val title: String,
  val weight: Int,
  val severity: String,
  val description: String,
  val enabled: Boolean = true
)

@Entity(
  tableName = "notifications",
  indices = [Index(value = ["createdAt"])]
)
data class SecurityNotificationEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val title: String,
  val message: String,
  val packageName: String?,
  val severity: String,
  val isRead: Boolean = false,
  val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "database_versions")
data class DatabaseVersionEntity(
  @PrimaryKey val version: Int,
  val rulesChecksum: String,
  val threatCount: Int,
  val updatedAt: Long
)
