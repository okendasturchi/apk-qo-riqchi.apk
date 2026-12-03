package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.ApkReportEntity
import com.example.data.local.UserPreferencesState
import com.example.ui.components.AppHeader
import com.example.ui.components.ConfirmActionDialog
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.InfoBanner
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SquircleIconBadge
import com.example.ui.components.VerdictBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.state.DashboardStats
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors
import com.example.security.model.ScanVerdict

@Composable
fun StorageGuardScreen(
  preferences: UserPreferencesState,
  stats: DashboardStats,
  riskyApks: List<ApkReportEntity>,
  isLoading: Boolean,
  onRefreshStorage: () -> Unit,
  onDeleteApk: (String, (Boolean) -> Unit) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  LaunchedEffect(Unit) {
    onRefreshStorage()
  }

  var pendingDelete by remember { mutableStateOf<ApkReportEntity?>(null) }
  var feedback by remember { mutableStateOf<String?>(null) }

  if (pendingDelete != null) {
    ConfirmActionDialog(
      title = strings.deleteConfirmTitle,
      body = "${pendingDelete!!.appName.ifBlank { pendingDelete!!.fileName }}\n\n${strings.deleteConfirmBody}",
      confirmLabel = strings.deleteAction,
      cancelLabel = strings.cancelAction,
      onConfirm = {
        val uri = pendingDelete!!.uriString
        pendingDelete = null
        onDeleteApk(uri) { ok ->
          feedback = if (ok) strings.deletedSuccess else strings.deleteFailed
        }
      },
      onDismiss = { pendingDelete = null }
    )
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
          title = strings.storageTitle,
          onSettingsClick = onOpenSettings
        )
      }

      item {
        Column(
          modifier = Modifier.padding(horizontal = AppSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
          if (feedback != null) {
            InfoBanner(text = feedback!!, accentColor = colors.success)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
          ) {
            StorageStatTile(
              icon = Icons.Default.Android,
              count = stats.checkedApksCount,
              label = strings.storageApksInPhone,
              accent = colors.warning,
              progress = if (stats.checkedApksCount > 0) 0.55f else 0.08f,
              modifier = Modifier.weight(1f)
            )
            StorageStatTile(
              icon = Icons.Default.Block,
              count = preferences.blockedApksCount,
              label = strings.storageBlockedApks,
              accent = colors.danger,
              progress = if (preferences.blockedApksCount > 0) 0.65f else 0.08f,
              modifier = Modifier.weight(1f)
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
          ) {
            StorageStatTile(
              icon = Icons.Default.DeleteOutline,
              count = preferences.deletedApksCount,
              label = strings.storageDeletedApks,
              accent = colors.primary,
              progress = if (preferences.deletedApksCount > 0) 0.70f else 0.08f,
              modifier = Modifier.weight(1f)
            )
            StorageStatTile(
              icon = Icons.Default.BarChart,
              count = stats.safeCount,
              label = strings.storageSafetyStats,
              accent = colors.success,
              progress = if (stats.installedAppsCount > 0) stats.safeCount.toFloat() / stats.installedAppsCount.toFloat() else 1f,
              modifier = Modifier.weight(1f)
            )
          }

          SecondaryButton(
            text = strings.storageRefreshBtn,
            icon = Icons.Default.Sync,
            onClick = onRefreshStorage,
            enabled = !isLoading,
            testTag = "storage_refresh_btn"
          )
        }
      }

      item { Spacer(modifier = Modifier.height(AppSpacing.lg)) }

      if (riskyApks.isEmpty()) {
        item {
          Box(modifier = Modifier.padding(horizontal = AppSpacing.lg)) {
            EmptyStateCard(
              title = strings.storageCleanState,
              subtitle = strings.storageCleanDesc,
              showCartoonMascot = true
            )
          }
        }
      } else {
        items(riskyApks, key = { it.id }) { report ->
          val verdict =
            runCatching { ScanVerdict.valueOf(report.verdict) }.getOrDefault(ScanVerdict.SUSPICIOUS)
          val accent = if (report.riskScore >= 50) colors.danger else colors.warning
          Box(modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.xs)) {
            InsetGroupedCard {
              Column(modifier = Modifier.padding(AppSpacing.lg)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  SquircleIconBadge(
                    icon = Icons.Default.Android,
                    backgroundColor = accent,
                    size = 40
                  )
                  Spacer(modifier = Modifier.width(AppSpacing.md))
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = report.appName.ifBlank { report.fileName },
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.textPrimary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                    Text(
                      text = report.fileName,
                      style = MaterialTheme.typography.bodySmall,
                      color = colors.textSecondary,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis
                    )
                  }
                  Spacer(modifier = Modifier.width(AppSpacing.sm))
                  VerdictBadge(verdict = verdict)
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                SecondaryButton(
                  text = strings.deleteApkBtn,
                  icon = Icons.Default.DeleteOutline,
                  tint = accent,
                  onClick = { pendingDelete = report },
                  testTag = "storage_delete_apk_btn"
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StorageStatTile(
  icon: ImageVector,
  count: Int,
  label: String,
  accent: Color,
  progress: Float,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    color = colors.surface,
    tonalElevation = 0.dp
  ) {
    Column(modifier = Modifier.padding(AppSpacing.lg)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = label,
          tint = accent,
          modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(AppSpacing.sm))
        Text(
          text = count.toString(),
          style = MaterialTheme.typography.headlineMedium,
          color = accent,
          fontWeight = FontWeight.Bold
        )
      }
      Spacer(modifier = Modifier.height(AppSpacing.sm))
      Text(
        text = label,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(AppSpacing.md))
      LinearProgressIndicator(
        progress = { progress.coerceIn(0.05f, 1f) },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
        color = accent,
        trackColor = accent.copy(alpha = 0.16f)
      )
    }
  }
}
