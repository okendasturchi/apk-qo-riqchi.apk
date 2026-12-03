package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [
    ScanHistoryEntity::class,
    ApkReportEntity::class,
    InstalledAppEntity::class,
    AppPermissionEntity::class,
    ThreatHashEntity::class,
    SecurityRuleEntity::class,
    SecurityNotificationEntity::class,
    DatabaseVersionEntity::class
  ],
  version = 1,
  exportSchema = false
)
abstract class SecurityDatabase : RoomDatabase() {
  abstract fun scanHistoryDao(): ScanHistoryDao
  abstract fun apkReportDao(): ApkReportDao
  abstract fun installedAppCacheDao(): InstalledAppCacheDao
  abstract fun threatDatabaseDao(): ThreatDatabaseDao
  abstract fun notificationDao(): NotificationDao

  suspend fun replaceAppCache(
    apps: List<InstalledAppEntity>,
    permissions: List<AppPermissionEntity>
  ) {
    withTransaction {
      installedAppCacheDao().clearPermissions()
      installedAppCacheDao().clearApps()
      installedAppCacheDao().upsertApps(apps)
      installedAppCacheDao().insertPermissions(permissions)
    }
  }

  suspend fun wipeAllUserData() {
    withTransaction {
      scanHistoryDao().clearAll()
      apkReportDao().clearAll()
      installedAppCacheDao().clearPermissions()
      installedAppCacheDao().clearApps()
      notificationDao().clearAll()
    }
  }

  companion object {
    @Volatile
    private var INSTANCE: SecurityDatabase? = null

    fun getInstance(context: Context): SecurityDatabase {
      return INSTANCE ?: synchronized(this) {
        INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
      }
    }

    private fun buildDatabase(appContext: Context): SecurityDatabase {
      return Room.databaseBuilder(
        appContext,
        SecurityDatabase::class.java,
        "apk_qoriqchi_security.db"
      )
        .addCallback(
          object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
              super.onCreate(db)
              CoroutineScope(Dispatchers.IO).launch {
                seedInitialRulesAndSignatures(getInstance(appContext))
              }
            }
          }
        )
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
    }

    suspend fun seedInitialRulesAndSignatures(database: SecurityDatabase) {
      val now = System.currentTimeMillis()
      val rules = listOf(
        SecurityRuleEntity(
          ruleId = "RULE_KNOWN_HASH",
          title = "Known Malicious Hash Match",
          weight = 90,
          severity = "CRITICAL",
          description = "Matches a verified local threat signature."
        ),
        SecurityRuleEntity(
          ruleId = "RULE_UNSIGNED_APK",
          title = "Unsigned or Invalid Signature",
          weight = 35,
          severity = "HIGH",
          description = "APK does not carry a valid signing certificate."
        ),
        SecurityRuleEntity(
          ruleId = "RULE_DEBUG_CERT",
          title = "Debug Signing Certificate",
          weight = 25,
          severity = "MEDIUM",
          description = "Signed with an Android debug certificate."
        ),
        SecurityRuleEntity(
          ruleId = "RULE_SMS_OVERLAY_COMBO",
          title = "High-Risk Permission Combination",
          weight = 40,
          severity = "HIGH",
          description = "Combines SMS/Accessibility with Overlay or Package Install permissions."
        ),
        SecurityRuleEntity(
          ruleId = "RULE_LOW_TARGET_SDK",
          title = "Outdated Target SDK",
          weight = 15,
          severity = "MEDIUM",
          description = "Target SDK is below Android 8.0 (API 26)."
        ),
        SecurityRuleEntity(
          ruleId = "RULE_DEBUGGABLE_FLAG",
          title = "Debuggable Manifest Flag",
          weight = 20,
          severity = "MEDIUM",
          description = "android:debuggable=true is enabled."
        )
      )
      val testThreats = listOf(
        ThreatHashEntity(
          sha256 = "275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f",
          familyName = "EICAR-Standard-Anti-Virus-Test-Signature",
          severity = "CRITICAL",
          addedAt = now
        )
      )
      database.withTransaction {
        database.threatDatabaseDao().insertRules(rules)
        database.threatDatabaseDao().insertThreats(testThreats)
        database.threatDatabaseDao().insertDbVersion(
          DatabaseVersionEntity(
            version = 1,
            rulesChecksum = "sha256:local-ruleset-v1",
            threatCount = testThreats.size,
            updatedAt = now
          )
        )
      }
    }
  }
}
