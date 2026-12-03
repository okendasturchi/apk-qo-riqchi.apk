package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.security.model.InstalledAppInfo
import com.example.ui.components.AppHeader
import com.example.ui.components.AppListItem
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InfoBanner
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.LoadingSkeletonList
import com.example.ui.components.PrimaryButton
import com.example.ui.components.RiskBadge
import com.example.ui.components.SearchBarField
import com.example.ui.components.SectionHeader
import com.example.ui.components.SquircleIconBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors

enum class AppFilterOption {
  ALL,
  DANGEROUS,
  SUSPICIOUS,
  SAFE
}

@Composable
fun AppsHubScreen(
  apps: List<InstalledAppInfo>,
  isLoading: Boolean,
  error: String?,
  filterRequest: Pair<AppFilterOption, Int> = AppFilterOption.ALL to 0,
  onRefresh: () -> Unit,
  onSelectApp: (String) -> Unit,
  onOpenSettings: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current
  var searchQuery by remember { mutableStateOf("") }
  var selectedFilter by remember(filterRequest) { mutableStateOf(filterRequest.first) }

  val dangerousCount = remember(apps) { apps.count { !it.isSelfApp && it.riskAssessment.score >= 50 } }
  val suspiciousCount =
    remember(apps) { apps.count { !it.isSelfApp && it.riskAssessment.score in 20..49 } }
  val safeCount = remember(apps) { apps.count { it.isSelfApp || it.riskAssessment.score < 20 } }

  val filteredApps =
    remember(apps, searchQuery, selectedFilter) {
      apps
        .filter { app ->
          val matchesQuery =
            searchQuery.isBlank() || app.appName.contains(searchQuery, ignoreCase = true)
          val matchesFilter =
            when (selectedFilter) {
              AppFilterOption.ALL -> true
              AppFilterOption.DANGEROUS -> !app.isSelfApp && app.riskAssessment.score >= 50
              AppFilterOption.SUSPICIOUS -> !app.isSelfApp && app.riskAssessment.score in 20..49
              AppFilterOption.SAFE -> app.isSelfApp || app.riskAssessment.score < 20
            }
          matchesQuery && matchesFilter
        }
        .sortedWith(
          compareByDescending<InstalledAppInfo> { it.isSelfApp }
            .thenByDescending { it.riskAssessment.score }
            .thenBy { it.appName.lowercase() }
        )
    }

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter
  ) {
    Column(modifier = Modifier.widthIn(max = 720.dp).fillMaxSize()) {
      AppHeader(
        title = strings.appsTitle,
        onSettingsClick = onOpenSettings
      )

      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(AppSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
      ) {
        item {
          Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
            ) {
              AppSummaryFilterTile(
                title = strings.countDangerous,
                count = dangerousCount,
                icon = Icons.Default.GppMaybe,
                tint = colors.danger,
                selected = selectedFilter == AppFilterOption.DANGEROUS,
                onClick = {
                  selectedFilter =
                    if (selectedFilter == AppFilterOption.DANGEROUS) {
                      AppFilterOption.ALL
                    } else {
                      AppFilterOption.DANGEROUS
                    }
                },
                modifier = Modifier.weight(1f)
              )
              AppSummaryFilterTile(
                title = strings.countSuspicious,
                count = suspiciousCount,
                icon = Icons.Default.WarningAmber,
                tint = colors.warning,
                selected = selectedFilter == AppFilterOption.SUSPICIOUS,
                onClick = {
                  selectedFilter =
                    if (selectedFilter == AppFilterOption.SUSPICIOUS) {
                      AppFilterOption.ALL
                    } else {
                      AppFilterOption.SUSPICIOUS
                    }
                },
                modifier = Modifier.weight(1f)
              )
              AppSummaryFilterTile(
                title = strings.countSafe,
                count = safeCount,
                icon = Icons.Default.CheckCircle,
                tint = colors.success,
                selected = selectedFilter == AppFilterOption.SAFE,
                onClick = {
                  selectedFilter =
                    if (selectedFilter == AppFilterOption.SAFE) {
                      AppFilterOption.ALL
                    } else {
                      AppFilterOption.SAFE
                    }
                },
                modifier = Modifier.weight(1f)
              )
            }

            SearchBarField(
              query = searchQuery,
              onQueryChange = { searchQuery = it },
              placeholder = strings.searchAppsPlaceholder
            )
          }
        }

        when {
          isLoading && apps.isEmpty() -> {
            item { LoadingSkeletonList(count = 5) }
          }
          error != null && apps.isEmpty() -> {
            item {
              ErrorStateCard(
                message = error,
                retryLabel = strings.retryBtn,
                onRetry = onRefresh
              )
            }
          }
          filteredApps.isEmpty() -> {
            item {
              EmptyStateCard(
                title = strings.appsEmpty,
                icon = Icons.Default.Apps,
                showCartoonMascot = true
              )
            }
          }
          else -> {
            items(filteredApps, key = { it.packageName }) { app ->
              AppListItem(
                app = app,
                onClick = { onSelectApp(app.packageName) }
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AppSummaryFilterTile(
  title: String,
  count: Int,
  icon: ImageVector,
  tint: Color,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Surface(
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = if (selected) tint.copy(alpha = 0.22f) else tint.copy(alpha = 0.10f),
    border = if (selected) BorderStroke(1.5.dp, tint) else null
  ) {
    Column(
      modifier = Modifier.padding(vertical = AppSpacing.md, horizontal = AppSpacing.sm),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        color = tint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = colors.textPrimary,
        fontWeight = FontWeight.Bold
      )
      Spacer(modifier = Modifier.height(2.dp))
      Icon(
        imageVector = icon,
        contentDescription = title,
        tint = tint,
        modifier = Modifier.size(16.dp)
      )
    }
  }
}

@Composable
fun AppDetailsScreen(
  app: InstalledAppInfo?,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
  val context = LocalContext.current
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  if (app == null) {
    Box(modifier = modifier.fillMaxSize().background(colors.background)) {
      Column {
        AppHeader(title = strings.appsTitle, showBack = true, onBackClick = onBack)
        Box(modifier = Modifier.padding(AppSpacing.lg)) {
          EmptyStateCard(title = strings.appsEmpty, showCartoonMascot = true)
        }
      }
    }
    return
  }

  val isSafe = app.isSelfApp || app.riskAssessment.score < 20
  val sourceText =
    when {
      app.isSelfApp -> strings.selfAppBadge
      app.isSystemApp || app.installerPackageName == "com.android.vending" -> strings.sourcePlayMarket
      else -> strings.sourceExternal
    }

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(bottom = AppSpacing.xxxl)
    ) {
      item { AppHeader(title = app.appName, showBack = true, onBackClick = onBack) }

      item {
        Column(
          modifier = Modifier.padding(horizontal = AppSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
        ) {
          InsetGroupedCard {
            Row(
              modifier = Modifier.padding(AppSpacing.xl),
              verticalAlignment = Alignment.CenterVertically
            ) {
              val appBitmap =
                remember(app.packageName, app.lastUpdateTime) {
                  runCatching { app.icon?.toBitmap(120, 120)?.asImageBitmap() }.getOrNull()
                }
              if (appBitmap != null) {
                Image(
                  bitmap = appBitmap,
                  contentDescription = app.appName,
                  modifier = Modifier.size(58.dp).clip(RoundedCornerShape(14.dp))
                )
              } else {
                SquircleIconBadge(
                  icon = Icons.Default.Shield,
                  backgroundColor = colors.primary,
                  size = 58
                )
              }
              Spacer(modifier = Modifier.width(AppSpacing.lg))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = app.appName,
                  style = MaterialTheme.typography.titleLarge,
                  color = colors.textPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = sourceText,
                  style = MaterialTheme.typography.bodySmall,
                  color = if (isSafe) colors.success else colors.warning,
                  fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                RiskBadge(
                  riskLevel = app.riskAssessment.riskLevel,
                  labelOverride = if (app.isSelfApp) strings.verdictSafe else null
                )
              }
            }
          }

          InfoBanner(
            text = if (isSafe) strings.appSafeExplain else strings.appRiskyExplain,
            accentColor = if (isSafe) colors.success else colors.warning,
            icon = if (isSafe) Icons.Default.VerifiedUser else Icons.Default.WarningAmber
          )

          if (app.riskAssessment.evidence.isNotEmpty()) {
            SectionHeader(title = strings.appWhySafeTitle)
            InsetGroupedCard {
              app.riskAssessment.evidence.forEachIndexed { idx, ev ->
                Column(modifier = Modifier.padding(AppSpacing.lg)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                  ) {
                    Text(
                      text = strings.text(ev.titleKey),
                      style = MaterialTheme.typography.titleMedium,
                      color = colors.textPrimary,
                      modifier = Modifier.weight(1f)
                    )
                    RiskBadge(riskLevel = ev.severity)
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  Text(
                    text = strings.text(ev.explanationKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                  )
                }
                if (idx < app.riskAssessment.evidence.lastIndex) {
                  HairlineDivider()
                }
              }
            }
          }

          if (!app.isSelfApp) {
            PrimaryButton(
              text = strings.openSystemSettings,
              icon = Icons.Default.OpenInNew,
              onClick = {
                val intent =
                  Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", app.packageName, null)
                  }
                runCatching { context.startActivity(intent) }
              },
              testTag = "open_android_app_settings_btn"
            )
          }
        }
      }
    }
  }
}
