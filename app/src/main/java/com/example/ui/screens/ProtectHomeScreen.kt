package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.ApkReportEntity
import com.example.data.local.UserPreferencesState
import com.example.security.model.FullScanProgress
import com.example.security.monitor.InstallGuardAccessibilityService
import com.example.ui.components.AppHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.InfoBanner
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SquircleIconBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.state.DashboardStats
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors

@Composable
fun ProtectHomeScreen(
  preferences: UserPreferencesState,
  stats: DashboardStats,
  fullScanProgress: FullScanProgress,
  riskyApks: List<ApkReportEntity>,
  onStartScan: () -> Unit,
  onCancelScan: () -> Unit,
  onDeleteRiskyApk: (String, (Boolean) -> Unit) -> Unit,
  onOpenAppsFilter: (AppFilterOption) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  fun checkNotif(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  fun checkAllFiles(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      Environment.isExternalStorageManager()
    } else {
      true
    }

  var notifGranted by remember { mutableStateOf(checkNotif()) }
  var allFilesGranted by remember { mutableStateOf(checkAllFiles()) }
  var installGuardActive by remember {
    mutableStateOf(InstallGuardAccessibilityService.isServiceEnabled(context))
  }

  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          notifGranted = checkNotif()
          allFilesGranted = checkAllFiles()
          installGuardActive = InstallGuardAccessibilityService.isServiceEnabled(context)
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notifLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notifGranted = granted
    }

  var apkPendingDelete by remember { mutableStateOf<ApkReportEntity?>(null) }
  var deleteFeedback by remember { mutableStateOf<String?>(null) }

  if (apkPendingDelete != null) {
    ConfirmActionDialog(
      title = strings.deleteConfirmTitle,
      body = "${apkPendingDelete!!.appName.ifBlank { apkPendingDelete!!.fileName }}\n\n${strings.deleteConfirmBody}",
      confirmLabel = strings.deleteAction,
      cancelLabel = strings.cancelAction,
      onConfirm = {
        val uri = apkPendingDelete!!.uriString
        apkPendingDelete = null
        onDeleteRiskyApk(uri) { ok ->
          deleteFeedback = if (ok) strings.deletedSuccess else strings.deleteFailed
        }
      },
      onDismiss = { apkPendingDelete = null }
    )
  }

  val currentScore =
    when {
      fullScanProgress.isCompleted -> fullScanProgress.overallScore
      preferences.lastDeviceScore >= 0 -> preferences.lastDeviceScore
      else -> 100
    }

  val hasDanger = stats.highRiskCount > 0 || riskyApks.any { it.riskScore >= 50 }
  val hasSuspicious = stats.suspiciousCount > 0 || riskyApks.isNotEmpty()
  val isHealthy = !hasDanger && !hasSuspicious
  val statusAccent =
    when {
      hasDanger -> colors.danger
      hasSuspicious -> colors.warning
      else -> colors.success
    }
  val statusLabel =
    when {
      hasDanger -> strings.countDangerous
      hasSuspicious -> strings.countSuspicious
      else -> strings.countSafe
    }

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(bottom = AppSpacing.xxxl)
    ) {
      item {
        AppHeader(
          title = strings.appName,
          onSettingsClick = onOpenSettings
        )
      }

      if (fullScanProgress.isRunning) {
        item {
          RadarScanningSection(
            progress = fullScanProgress,
            onCancelScan = onCancelScan
          )
        }
      } else {
        item {
          Column(
            modifier = Modifier.padding(horizontal = AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
          ) {
            if (deleteFeedback != null) {
              InfoBanner(text = deleteFeedback!!, accentColor = colors.success)
            }

            InsetGroupedCard {
              Column(
                modifier = Modifier.fillMaxWidth().padding(AppSpacing.xl),
                horizontalAlignment = Alignment.CenterHorizontally
              ) {
                CircularSafetyBadge(
                  score = currentScore,
                  accentColor = statusAccent,
                  title = strings.scanAnalysisTitle
                )
                Spacer(modifier = Modifier.height(AppSpacing.lg))
                PrimaryButton(
                  text =
                    if (fullScanProgress.isCompleted) {
                      strings.scanAgain
                    } else {
                      strings.scanButtonText
                    },
                  icon = Icons.Default.Radar,
                  onClick = {
                    deleteFeedback = null
                    onStartScan()
                  },
                  testTag = "dashboard_full_scan_cta"
                )
              }
            }

            if (riskyApks.isNotEmpty()) {
              riskyApks.forEach { risky ->
                RiskyApkAlertCard(
                  report = risky,
                  onDeleteClick = { apkPendingDelete = risky }
                )
              }
            }

            if (!installGuardActive) {
              ProtectionPromptCard(
                icon = Icons.Default.Shield,
                accentColor = colors.warning,
                title = strings.guardStoppedTitle,
                description = strings.guardStoppedDesc,
                buttonText = strings.enableNowBtn,
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                  }
                },
                testTag = "home_enable_install_guard_btn"
              )
            }

            if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              CompactPermissionCard(
                icon = Icons.Default.NotificationsActive,
                accentColor = colors.warning,
                title = strings.notifNeededTitle,
                description = strings.notifNeededDesc,
                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                testTag = "home_enable_notif_btn"
              )
            }

            if (!allFilesGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
              CompactPermissionCard(
                icon = Icons.Default.FolderOpen,
                accentColor = colors.primary,
                title = strings.filesNeededTitle,
                description = strings.filesNeededDesc,
                onClick = {
                  val appIntent =
                    Intent(
                      Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                      Uri.parse("package:${context.packageName}")
                    )
                  val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                  runCatching { context.startActivity(appIntent) }
                    .onFailure { runCatching { context.startActivity(fallback) } }
                },
                testTag = "home_enable_files_btn"
              )
            }

            InsetGroupedCard {
              Column(modifier = Modifier.padding(AppSpacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  SquircleIconBadge(
                    icon = Icons.Default.Shield,
                    backgroundColor = statusAccent,
                    size = 38
                  )
                  Spacer(modifier = Modifier.width(AppSpacing.md))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = strings.deviceSafetyTitle,
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.textPrimary
                    )
                    Text(
                      text =
                        if (isHealthy) {
                          "• ${strings.everythingOkText}"
                        } else {
                          "• ${strings.checkNeededText}"
                        },
                      style = MaterialTheme.typography.bodySmall,
                      color = statusAccent,
                      fontWeight = FontWeight.Medium
                    )
                  }
                }

                Spacer(modifier = Modifier.height(AppSpacing.lg))
                Text(
                  text = strings.safetyScoreLabel,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.textSecondary
                )
                Text(
                  text = "$currentScore% $statusLabel",
                  style = MaterialTheme.typography.headlineLarge,
                  color = statusAccent,
                  fontWeight = FontWeight.Bold
                )
                Text(
                  text = "${stats.installedAppsCount} ${strings.monitoredAppsLabel}",
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(AppSpacing.lg))
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                  StatusCountPill(
                    count = stats.highRiskCount,
                    label = strings.countDangerous,
                    icon = Icons.Default.GppMaybe,
                    tint = colors.danger,
                    onClick = { onOpenAppsFilter(AppFilterOption.DANGEROUS) },
                    modifier = Modifier.weight(1f)
                  )
                  StatusCountPill(
                    count = stats.suspiciousCount,
                    label = strings.countSuspicious,
                    icon = Icons.Default.WarningAmber,
                    tint = colors.warning,
                    onClick = { onOpenAppsFilter(AppFilterOption.SUSPICIOUS) },
                    modifier = Modifier.weight(1f)
                  )
                  StatusCountPill(
                    count = stats.safeCount,
                    label = strings.countSafe,
                    icon = Icons.Default.CheckCircle,
                    tint = colors.success,
                    onClick = { onOpenAppsFilter(AppFilterOption.SAFE) },
                    modifier = Modifier.weight(1f)
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
