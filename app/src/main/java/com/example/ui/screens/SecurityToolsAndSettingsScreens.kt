package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
import com.example.data.local.UserPreferencesState
import com.example.security.monitor.InstallGuardAccessibilityService
import com.example.ui.components.AppHeader
import com.example.ui.components.FilterChipRow
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InfoBanner
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SettingsRowItem
import com.example.ui.components.SquircleIconBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors

@Composable
fun SettingsScreen(
  preferences: UserPreferencesState,
  onSetThemeMode: (AppThemeMode) -> Unit,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetProtectionEnabled: (Boolean) -> Unit,
  onSetInstallGuardEnabled: (Boolean) -> Unit,
  onOpenPermissionsWizard: () -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier
) {
  BackHandler(onBack = onBack)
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

  var installGuardServiceOn by remember {
    mutableStateOf(InstallGuardAccessibilityService.isServiceEnabled(context))
  }
  var notifGranted by remember { mutableStateOf(checkNotif()) }
  var allFilesGranted by remember { mutableStateOf(checkAllFiles()) }

  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          installGuardServiceOn = InstallGuardAccessibilityService.isServiceEnabled(context)
          notifGranted = checkNotif()
          allFilesGranted = checkAllFiles()
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notifLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      notifGranted = granted
    }

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.TopCenter
  ) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
      contentPadding = PaddingValues(bottom = AppSpacing.xxxl)
    ) {
      item { AppHeader(title = strings.settingsTitle, showBack = true, onBackClick = onBack) }

      item {
        Column(
          modifier = Modifier.padding(horizontal = AppSpacing.lg),
          verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
        ) {
          SectionHeader(title = strings.appearanceSection)
          FilterChipRow(
            options =
              listOf(
                AppThemeMode.SYSTEM to strings.themeSystem,
                AppThemeMode.LIGHT to strings.themeLight,
                AppThemeMode.DARK to strings.themeDark
              ),
            selected = preferences.themeMode,
            onSelected = onSetThemeMode
          )

          SectionHeader(title = strings.languageSection)
          FilterChipRow(
            options =
              AppLanguage.entries.map { lang ->
                val flag =
                  when (lang) {
                    AppLanguage.UZ -> "\uD83C\uDDFA\uD83C\uDDFF"
                    AppLanguage.RU -> "\uD83C\uDDF7\uD83C\uDDFA"
                    AppLanguage.EN -> "\uD83C\uDDEC\uD83C\uDDE7"
                  }
                lang to "$flag ${lang.displayName}"
              },
            selected = preferences.language,
            onSelected = onSetLanguage
          )

          SectionHeader(title = strings.securitySection)
          InsetGroupedCard {
            ToggleSettingsRow(
              icon = Icons.Default.Shield,
              iconBg = colors.primary,
              title = strings.protectionTitle,
              subtitle = strings.protectionDesc,
              checked = preferences.monitorNewAppsEnabled,
              onCheckedChange = onSetProtectionEnabled
            )
            HairlineDivider()
            ToggleSettingsRow(
              icon = Icons.Default.GppGood,
              iconBg = colors.danger,
              title = strings.installGuardTitle,
              subtitle =
                if (installGuardServiceOn) {
                  strings.installGuardOn
                } else {
                  strings.installGuardOff
                },
              checked = preferences.installGuardEnabled && installGuardServiceOn,
              onCheckedChange = { enabled ->
                onSetInstallGuardEnabled(enabled)
                if (enabled && !installGuardServiceOn) {
                  runCatching {
                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                  }
                }
              }
            )
            HairlineDivider()
            SettingsRowItem(
              title = strings.allowFilesRow,
              subtitle = if (allFilesGranted) strings.permGranted else strings.permGrantBtn,
              icon = Icons.Default.FolderOpen,
              iconBgColor = colors.warning,
              onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                  val appIntent =
                    Intent(
                      Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                      Uri.parse("package:${context.packageName}")
                    )
                  val fallback = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                  runCatching { context.startActivity(appIntent) }
                    .onFailure { runCatching { context.startActivity(fallback) } }
                }
              }
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
              HairlineDivider()
              SettingsRowItem(
                title = strings.allowNotifRow,
                subtitle = if (notifGranted) strings.permGranted else strings.permGrantBtn,
                icon = Icons.Default.Notifications,
                iconBgColor = colors.success,
                onClick = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
              )
            }
            HairlineDivider()
            SettingsRowItem(
              title = strings.setupPermsRow,
              icon = Icons.Default.Security,
              iconBgColor = colors.info,
              onClick = onOpenPermissionsWizard
            )
          }

          SectionHeader(title = strings.aboutSection)
          InsetGroupedCard {
            Row(
              modifier = Modifier.fillMaxWidth().padding(AppSpacing.lg),
              verticalAlignment = Alignment.CenterVertically
            ) {
              SquircleIconBadge(icon = Icons.Default.Info, backgroundColor = colors.primary, size = 34)
              Spacer(modifier = Modifier.width(AppSpacing.md))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = strings.appVersionLabel,
                  style = MaterialTheme.typography.bodyLarge,
                  color = colors.textPrimary
                )
                Text(
                  text = BuildConfig.VERSION_NAME,
                  style = MaterialTheme.typography.bodySmall,
                  color = colors.textSecondary,
                  fontWeight = FontWeight.Medium
                )
              }
            }
          }

          InfoBanner(text = strings.aboutFriendlyDesc, icon = Icons.Default.Info)

          Box(
            modifier = Modifier.fillMaxWidth().padding(top = AppSpacing.sm),
            contentAlignment = Alignment.Center
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_cartoon_hero_1796307825732),
              contentDescription = strings.appName,
              contentScale = ContentScale.Crop,
              modifier = Modifier.size(76.dp).clip(CircleShape)
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ToggleSettingsRow(
  icon: ImageVector,
  iconBg: Color,
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit
) {
  val colors = LocalSecurityColors.current
  Row(
    modifier = Modifier.fillMaxWidth().padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
    verticalAlignment = Alignment.CenterVertically
  ) {
    SquircleIconBadge(icon = icon, backgroundColor = iconBg, size = 34)
    Spacer(modifier = Modifier.width(AppSpacing.md))
    Column(modifier = Modifier.weight(1f)) {
      Text(text = title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
      Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
    }
    Spacer(modifier = Modifier.width(AppSpacing.md))
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = colors.primary)
    )
  }
}
