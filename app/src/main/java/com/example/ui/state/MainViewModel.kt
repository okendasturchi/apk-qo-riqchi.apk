package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.ApkReportEntity
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.DatabaseVersionEntity
import com.example.data.local.ScanHistoryEntity
import com.example.data.local.SecurityNotificationEntity
import com.example.data.local.UserPreferencesState
import com.example.security.engine.PermissionAnalyzer
import com.example.security.engine.SecurityModule
import com.example.security.model.ApkAnalysisResult
import com.example.security.model.DeviceSecurityStatus
import com.example.security.model.FolderApkEntry
import com.example.security.model.FullScanProgress
import com.example.security.model.FullScanStage
import com.example.security.model.FullScanStageId
import com.example.security.model.InstalledAppInfo
import com.example.security.model.PermissionCategorySummary
import com.example.security.model.SecurityRecommendation
import com.example.security.model.StageStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DashboardStats(
  val installedAppsCount: Int = 0,
  val safeCount: Int = 0,
  val checkedApksCount: Int = 0,
  val suspiciousCount: Int = 0,
  val highRiskCount: Int = 0
)

class MainViewModel(private val securityModule: SecurityModule) : ViewModel() {

  val preferencesLoaded: StateFlow<UserPreferencesState?> =
    securityModule.preferencesStore.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = null
    )

  val preferences: StateFlow<UserPreferencesState> =
    securityModule.preferencesStore.preferencesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.Eagerly,
      initialValue = UserPreferencesState()
    )

  val scanHistory: StateFlow<List<ScanHistoryEntity>> =
    securityModule.database.scanHistoryDao().observeAllHistory().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  val apkReports: StateFlow<List<ApkReportEntity>> =
    securityModule.database.apkReportDao().observeAllReports().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  val riskyApkReports: StateFlow<List<ApkReportEntity>> =
    apkReports
      .map { list ->
        list
          .filter { it.riskScore >= 20 }
          .distinctBy { it.uriString }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
      )

  val notifications: StateFlow<List<SecurityNotificationEntity>> =
    securityModule.database.notificationDao().observeAllNotifications().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  val unreadNotificationsCount: StateFlow<Int> =
    securityModule.database.notificationDao().observeUnreadCount().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = 0
    )

  val threatCount: StateFlow<Int> =
    securityModule.database.threatDatabaseDao().observeThreatCount().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = 1
    )

  val dbVersion: StateFlow<DatabaseVersionEntity?> =
    securityModule.database.threatDatabaseDao().observeLatestDbVersion().stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = null
    )

  private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
  val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

  private val _appsLoading = MutableStateFlow(false)
  val appsLoading: StateFlow<Boolean> = _appsLoading.asStateFlow()

  private val _appsError = MutableStateFlow<String?>(null)
  val appsError: StateFlow<String?> = _appsError.asStateFlow()

  private val _selectedApp = MutableStateFlow<InstalledAppInfo?>(null)
  val selectedApp: StateFlow<InstalledAppInfo?> = _selectedApp.asStateFlow()

  private val _permissionSummaries = MutableStateFlow<List<PermissionCategorySummary>>(emptyList())
  val permissionSummaries: StateFlow<List<PermissionCategorySummary>> = _permissionSummaries.asStateFlow()

  private val _deviceStatus = MutableStateFlow(securityModule.inspectDevice())
  val deviceStatus: StateFlow<DeviceSecurityStatus> = _deviceStatus.asStateFlow()

  private val _fullScanProgress =
    MutableStateFlow(
      FullScanProgress(
        isRunning = false,
        stages = FullScanStageId.entries.map { FullScanStage(it, StageStatus.WAITING) }
      )
    )
  val fullScanProgress: StateFlow<FullScanProgress> = _fullScanProgress.asStateFlow()

  private val _activeApkReport = MutableStateFlow<ApkAnalysisResult?>(null)
  val activeApkReport: StateFlow<ApkAnalysisResult?> = _activeApkReport.asStateFlow()

  private val _apkScanLoading = MutableStateFlow(false)
  val apkScanLoading: StateFlow<Boolean> = _apkScanLoading.asStateFlow()

  private val _apkScanError = MutableStateFlow<String?>(null)
  val apkScanError: StateFlow<String?> = _apkScanError.asStateFlow()

  private val _folderName = MutableStateFlow<String?>(null)
  val folderName: StateFlow<String?> = _folderName.asStateFlow()

  private val _folderEntries = MutableStateFlow<List<FolderApkEntry>>(emptyList())
  val folderEntries: StateFlow<List<FolderApkEntry>> = _folderEntries.asStateFlow()

  private val _folderLoading = MutableStateFlow(false)
  val folderLoading: StateFlow<Boolean> = _folderLoading.asStateFlow()

  private var fullScanJob: Job? = null

  val dashboardStats: StateFlow<DashboardStats> =
    combine(_installedApps, riskyApkReports, _folderEntries) { apps, riskyApks, storageApks ->
      val appSuspicious = apps.count { !it.isSelfApp && it.riskAssessment.score in 20..49 }
      val appHigh = apps.count { !it.isSelfApp && it.riskAssessment.score >= 50 }
      val appSafe = apps.count { it.isSelfApp || it.riskAssessment.score < 20 }
      val apkSuspicious = riskyApks.count { it.riskScore in 20..49 }
      val apkHigh = riskyApks.count { it.riskScore >= 50 }
      DashboardStats(
        installedAppsCount = apps.size,
        safeCount = appSafe,
        checkedApksCount = storageApks.size,
        suspiciousCount = appSuspicious + apkSuspicious,
        highRiskCount = appHigh + apkHigh
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = DashboardStats()
    )

  val recommendations: StateFlow<List<SecurityRecommendation>> =
    combine(_installedApps, _deviceStatus, preferences) { apps, device, prefs ->
      securityModule.buildRecommendations(apps, device, prefs.lastFullScanTimestamp)
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList()
    )

  init {
    refreshInstalledApps()
    loadTelegramAndDownloadApks()
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { securityModule.preferencesStore.setLanguage(language) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { securityModule.preferencesStore.setThemeMode(mode) }
  }

  fun completeOnboarding() {
    viewModelScope.launch { securityModule.preferencesStore.setOnboardingCompleted(true) }
  }

  fun completePermissionIntro() {
    viewModelScope.launch { securityModule.preferencesStore.setPermissionIntroCompleted(true) }
  }

  fun setMonitorNewApps(enabled: Boolean) {
    viewModelScope.launch { securityModule.preferencesStore.setMonitorNewApps(enabled) }
  }

  fun setInstallGuardEnabled(enabled: Boolean) {
    viewModelScope.launch { securityModule.preferencesStore.setInstallGuardEnabled(enabled) }
  }

  fun setNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { securityModule.preferencesStore.setNotificationsEnabled(enabled) }
  }

  fun setAutoScanOnResume(enabled: Boolean) {
    viewModelScope.launch { securityModule.preferencesStore.setAutoScanOnResume(enabled) }
  }

  fun loadTelegramAndDownloadApks() {
    viewModelScope.launch {
      _folderLoading.value = true
      runCatching {
        val entries = securityModule.syncTelegramAndDownloadApks()
        _folderName.value = "Telegram & Downloads"
        _folderEntries.value = entries
      }
      _folderLoading.value = false
    }
  }

  fun refreshInstalledApps() {
    viewModelScope.launch {
      _appsLoading.value = true
      _appsError.value = null
      runCatching {
        val apps = securityModule.loadInstalledApps()
        _installedApps.value = apps
        _permissionSummaries.value = PermissionAnalyzer.summarizeByCategory(apps)
        _deviceStatus.value = securityModule.inspectDevice()
      }.onFailure { err ->
        _appsError.value = err.message ?: "Unable to load installed apps"
      }
      _appsLoading.value = false
    }
  }

  fun selectApp(packageName: String) {
    val cached = _installedApps.value.firstOrNull { it.packageName == packageName }
    if (cached != null) {
      _selectedApp.value = cached
    }
    viewModelScope.launch {
      val refreshed = securityModule.inspectSingleApp(packageName)
      if (refreshed != null) {
        _selectedApp.value = refreshed
        _installedApps.value =
          _installedApps.value.map { if (it.packageName == packageName) refreshed else it }
      }
    }
  }

  fun startFullDeviceScan() {
    fullScanJob?.cancel()
    fullScanJob =
      viewModelScope.launch {
        securityModule.runFullDeviceScan().collect { progress ->
          _fullScanProgress.value = progress
          if (progress.isCompleted) {
            refreshInstalledApps()
            loadTelegramAndDownloadApks()
          }
        }
      }
  }

  fun cancelFullDeviceScan() {
    fullScanJob?.cancel()
    fullScanJob = null
    _fullScanProgress.value =
      _fullScanProgress.value.copy(
        isRunning = false,
        isCancelled = true,
        isCompleted = false
      )
  }

  fun scanApkUri(uri: Uri, onResultReady: (ApkAnalysisResult) -> Unit = {}) {
    viewModelScope.launch {
      _apkScanLoading.value = true
      _apkScanError.value = null
      val result = securityModule.scanApkUri(uri, saveToHistory = true)
      if (result.errorMessage != null) {
        _apkScanError.value = result.errorMessage
      } else {
        _activeApkReport.value = result
        onResultReady(result)
      }
      _apkScanLoading.value = false
    }
  }

  fun clearApkError() {
    _apkScanError.value = null
  }

  fun openApkReportById(id: Long, onLoaded: () -> Unit) {
    viewModelScope.launch {
      val report = securityModule.getApkReportById(id)
      if (report != null) {
        _activeApkReport.value = report
        onLoaded()
      }
    }
  }

  fun openApkReportBySha256(sha256: String, onLoaded: () -> Unit) {
    viewModelScope.launch {
      val report = securityModule.getApkReportBySha256(sha256)
      if (report != null) {
        _activeApkReport.value = report
        onLoaded()
      }
    }
  }

  fun loadFolderApks(treeUri: Uri) {
    viewModelScope.launch {
      _folderLoading.value = true
      runCatching {
        val (name, entries) = securityModule.listFolderApks(treeUri)
        _folderName.value = name
        _folderEntries.value = entries
      }
      _folderLoading.value = false
    }
  }

  fun deleteApkFile(uriString: String, onComplete: (Boolean) -> Unit = {}) {
    viewModelScope.launch {
      val success = securityModule.deleteApkDocument(Uri.parse(uriString))
      if (success) {
        _folderEntries.value = _folderEntries.value.filterNot { it.uriString == uriString }
      }
      onComplete(success)
    }
  }

  fun deleteHistoryEntry(id: Long) {
    viewModelScope.launch { securityModule.database.scanHistoryDao().deleteById(id) }
  }

  fun clearHistory() {
    viewModelScope.launch { securityModule.database.scanHistoryDao().clearAll() }
  }

  fun markAllNotificationsRead() {
    viewModelScope.launch { securityModule.database.notificationDao().markAllRead() }
  }

  fun wipeAllLocalData() {
    viewModelScope.launch {
      securityModule.database.wipeAllUserData()
      securityModule.preferencesStore.resetScanStats()
      _activeApkReport.value = null
    }
  }

  class Factory(private val securityModule: SecurityModule) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
      return MainViewModel(securityModule) as T
    }
  }
}
