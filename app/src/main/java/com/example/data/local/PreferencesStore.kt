package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userSettingsDataStore: DataStore<Preferences> by
  preferencesDataStore(name = "apk_qoriqchi_prefs")

enum class AppThemeMode {
  DARK,
  LIGHT,
  SYSTEM
}

enum class AppLanguage(val code: String, val displayName: String) {
  UZ("uz", "O‘zbekcha"),
  RU("ru", "Русский"),
  EN("en", "English");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: UZ
  }
}

data class UserPreferencesState(
  val language: AppLanguage = AppLanguage.UZ,
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  val onboardingCompleted: Boolean = false,
  val permissionIntroCompleted: Boolean = false,
  val monitorNewAppsEnabled: Boolean = true,
  val installGuardEnabled: Boolean = true,
  val notificationsEnabled: Boolean = true,
  val autoScanOnResume: Boolean = false,
  val scanFrequencyHours: Int = 24,
  val lastFullScanTimestamp: Long = 0L,
  val lastDeviceScore: Int = -1,
  val blockedApksCount: Int = 0,
  val deletedApksCount: Int = 0
)

class PreferencesStore(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val PERMISSION_INTRO_DONE = booleanPreferencesKey("permission_intro_done")
    val MONITOR_NEW_APPS = booleanPreferencesKey("monitor_new_apps")
    val INSTALL_GUARD_ENABLED = booleanPreferencesKey("install_guard_enabled")
    val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    val AUTO_SCAN = booleanPreferencesKey("auto_scan")
    val SCAN_FREQ_HOURS = intPreferencesKey("scan_freq_hours")
    val LAST_FULL_SCAN_TS = longPreferencesKey("last_full_scan_ts")
    val LAST_DEVICE_SCORE = intPreferencesKey("last_device_score")
    val BLOCKED_APKS_COUNT = intPreferencesKey("blocked_apks_count")
    val DELETED_APKS_COUNT = intPreferencesKey("deleted_apks_count")
  }

  val preferencesFlow: Flow<UserPreferencesState> =
    context.userSettingsDataStore.data.map { prefs ->
      UserPreferencesState(
        language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
        themeMode = prefs[Keys.THEME_MODE]?.let {
          runCatching { AppThemeMode.valueOf(it) }.getOrNull()
        } ?: AppThemeMode.SYSTEM,
        onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
        permissionIntroCompleted = prefs[Keys.PERMISSION_INTRO_DONE] ?: false,
        monitorNewAppsEnabled = prefs[Keys.MONITOR_NEW_APPS] ?: true,
        installGuardEnabled = prefs[Keys.INSTALL_GUARD_ENABLED] ?: true,
        notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
        autoScanOnResume = prefs[Keys.AUTO_SCAN] ?: false,
        scanFrequencyHours = prefs[Keys.SCAN_FREQ_HOURS] ?: 24,
        lastFullScanTimestamp = prefs[Keys.LAST_FULL_SCAN_TS] ?: 0L,
        lastDeviceScore = prefs[Keys.LAST_DEVICE_SCORE] ?: -1,
        blockedApksCount = prefs[Keys.BLOCKED_APKS_COUNT] ?: 0,
        deletedApksCount = prefs[Keys.DELETED_APKS_COUNT] ?: 0
      )
    }

  suspend fun setLanguage(language: AppLanguage) {
    context.userSettingsDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.userSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setOnboardingCompleted(completed: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.ONBOARDING_DONE] = completed }
  }

  suspend fun setPermissionIntroCompleted(completed: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.PERMISSION_INTRO_DONE] = completed }
  }

  suspend fun setMonitorNewApps(enabled: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.MONITOR_NEW_APPS] = enabled }
  }

  suspend fun setInstallGuardEnabled(enabled: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.INSTALL_GUARD_ENABLED] = enabled }
  }

  suspend fun setNotificationsEnabled(enabled: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
  }

  suspend fun setAutoScanOnResume(enabled: Boolean) {
    context.userSettingsDataStore.edit { it[Keys.AUTO_SCAN] = enabled }
  }

  suspend fun setScanFrequencyHours(hours: Int) {
    context.userSettingsDataStore.edit { it[Keys.SCAN_FREQ_HOURS] = hours }
  }

  suspend fun updateLastFullScan(timestamp: Long, score: Int) {
    context.userSettingsDataStore.edit {
      it[Keys.LAST_FULL_SCAN_TS] = timestamp
      it[Keys.LAST_DEVICE_SCORE] = score
    }
  }

  suspend fun incrementBlockedApks() {
    context.userSettingsDataStore.edit {
      it[Keys.BLOCKED_APKS_COUNT] = (it[Keys.BLOCKED_APKS_COUNT] ?: 0) + 1
    }
  }

  suspend fun incrementDeletedApks() {
    context.userSettingsDataStore.edit {
      it[Keys.DELETED_APKS_COUNT] = (it[Keys.DELETED_APKS_COUNT] ?: 0) + 1
    }
  }

  suspend fun resetScanStats() {
    context.userSettingsDataStore.edit {
      it.remove(Keys.LAST_FULL_SCAN_TS)
      it.remove(Keys.LAST_DEVICE_SCORE)
      it.remove(Keys.BLOCKED_APKS_COUNT)
      it.remove(Keys.DELETED_APKS_COUNT)
    }
  }
}
