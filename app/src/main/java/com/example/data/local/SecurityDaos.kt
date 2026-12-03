package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ScanHistoryDao {
  @Query("SELECT * FROM scan_history ORDER BY timestamp DESC")
  fun observeAllHistory(): Flow<List<ScanHistoryEntity>>

  @Query("SELECT * FROM scan_history ORDER BY timestamp DESC LIMIT :limit")
  fun observeRecentHistory(limit: Int): Flow<List<ScanHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertHistory(item: ScanHistoryEntity): Long

  @Query("DELETE FROM scan_history WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM scan_history")
  suspend fun clearAll()
}

@Dao
interface ApkReportDao {
  @Query("SELECT * FROM apk_reports ORDER BY scannedAt DESC")
  fun observeAllReports(): Flow<List<ApkReportEntity>>

  @Query("SELECT * FROM apk_reports")
  suspend fun getAllReportsOnce(): List<ApkReportEntity>

  @Query("SELECT * FROM apk_reports WHERE riskScore >= 50 ORDER BY scannedAt DESC")
  suspend fun getFlaggedReports(): List<ApkReportEntity>

  @Query("SELECT * FROM apk_reports WHERE id = :id LIMIT 1")
  suspend fun getReportById(id: Long): ApkReportEntity?

  @Query("SELECT * FROM apk_reports WHERE sha256 = :sha256 ORDER BY scannedAt DESC LIMIT 1")
  suspend fun getLatestBySha256(sha256: String): ApkReportEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertReport(report: ApkReportEntity): Long

  @Query("DELETE FROM apk_reports WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM apk_reports WHERE uriString = :uriString")
  suspend fun deleteByUri(uriString: String)

  @Query("DELETE FROM apk_reports")
  suspend fun clearAll()
}

@Dao
interface InstalledAppCacheDao {
  @Query("SELECT * FROM installed_apps ORDER BY riskScore DESC, appName ASC")
  fun observeCachedApps(): Flow<List<InstalledAppEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertApps(apps: List<InstalledAppEntity>)

  @Query("DELETE FROM installed_apps")
  suspend fun clearApps()

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPermissions(permissions: List<AppPermissionEntity>)

  @Query("DELETE FROM app_permissions")
  suspend fun clearPermissions()
}

@Dao
interface ThreatDatabaseDao {
  @Query("SELECT * FROM threat_hashes WHERE sha256 = :sha256 LIMIT 1")
  suspend fun findThreatBySha256(sha256: String): ThreatHashEntity?

  @Query("SELECT COUNT(*) FROM threat_hashes")
  fun observeThreatCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertThreats(threats: List<ThreatHashEntity>)

  @Query("SELECT * FROM security_rules")
  suspend fun getAllRules(): List<SecurityRuleEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertRules(rules: List<SecurityRuleEntity>)

  @Query("SELECT * FROM database_versions ORDER BY version DESC LIMIT 1")
  fun observeLatestDbVersion(): Flow<DatabaseVersionEntity?>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertDbVersion(version: DatabaseVersionEntity)
}

@Dao
interface NotificationDao {
  @Query("SELECT * FROM notifications ORDER BY createdAt DESC")
  fun observeAllNotifications(): Flow<List<SecurityNotificationEntity>>

  @Query("SELECT COUNT(*) FROM notifications WHERE isRead = 0")
  fun observeUnreadCount(): Flow<Int>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotification(notification: SecurityNotificationEntity): Long

  @Query("UPDATE notifications SET isRead = 1")
  suspend fun markAllRead()

  @Query("DELETE FROM notifications")
  suspend fun clearAll()
}
