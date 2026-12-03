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
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GppGood
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.AppLanguage
import com.example.security.monitor.InstallGuardAccessibilityService
import com.example.ui.components.HairlineDivider
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SquircleIconBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors
import kotlinx.coroutines.launch

@Composable
fun LanguageSelectionScreen(
  selectedLanguage: AppLanguage,
  onSelectLanguage: (AppLanguage) -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(AppSpacing.xxl),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(modifier = Modifier.height(AppSpacing.xl))
        Image(
          painter = painterResource(id = R.drawable.img_cartoon_hero_1796307825732),
          contentDescription = strings.appName,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(136.dp).clip(RoundedCornerShape(32.dp))
        )
        Spacer(modifier = Modifier.height(AppSpacing.xl))
        Text(
          text = strings.langTitle,
          style = MaterialTheme.typography.headlineLarge,
          color = colors.textPrimary,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        Text(
          text = strings.langSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textSecondary,
          textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(AppSpacing.xxl))

        InsetGroupedCard {
          AppLanguage.entries.forEachIndexed { index, lang ->
            val isSelected = lang == selectedLanguage
            val flagEmoji =
              when (lang) {
                AppLanguage.UZ -> "\uD83C\uDDFA\uD83C\uDDFF"
                AppLanguage.RU -> "\uD83C\uDDF7\uD83C\uDDFA"
                AppLanguage.EN -> "\uD83C\uDDEC\uD83C\uDDE7"
              }
            val rowBg by
              animateColorAsState(
                targetValue = if (isSelected) colors.primary.copy(alpha = 0.08f) else colors.surface,
                label = "langRowBg"
              )

            Row(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .heightIn(min = 64.dp)
                  .background(rowBg)
                  .clickable { onSelectLanguage(lang) }
                  .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md)
                  .testTag("lang_option_${lang.code}"),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier =
                  Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceElevated),
                contentAlignment = Alignment.Center
              ) {
                Text(text = flagEmoji, fontSize = 22.sp)
              }
              Spacer(modifier = Modifier.width(AppSpacing.md))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = lang.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  color = colors.textPrimary,
                  fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                )
              }
              if (isSelected) {
                Box(
                  modifier =
                    Modifier
                      .size(26.dp)
                      .clip(CircleShape)
                      .background(colors.primary),
                  contentAlignment = Alignment.Center
                ) {
                  Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                  )
                }
              }
            }
            if (index < AppLanguage.entries.lastIndex) {
              HairlineDivider()
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(AppSpacing.xxl))
      PrimaryButton(
        text = strings.continueBtn,
        onClick = onContinue,
        testTag = "lang_continue_btn"
      )
    }
  }
}

private data class OnboardingPageData(
  val title: String,
  val description: String,
  val drawableRes: Int
)

@Composable
fun OnboardingScreen(
  onFinish: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current
  val scope = rememberCoroutineScope()

  val pages =
    listOf(
      OnboardingPageData(strings.onboardTitle1, strings.onboardDesc1, R.drawable.img_cartoon_hero_1796307825732),
      OnboardingPageData(strings.onboardTitle2, strings.onboardDesc2, R.drawable.img_cartoon_scan_1796307824566),
      OnboardingPageData(strings.onboardTitle3, strings.onboardDesc3, R.drawable.img_cartoon_hero_1796307825732)
    )
  val pagerState = rememberPagerState(pageCount = { pages.size })

  Box(
    modifier = modifier.fillMaxSize().background(colors.background),
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxSize().padding(AppSpacing.xxl),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        TextButton(
          onClick = onFinish,
          modifier = Modifier.heightIn(min = 48.dp).testTag("onboarding_skip_btn")
        ) {
          Text(
            text = strings.skipBtn,
            color = colors.primary,
            style = MaterialTheme.typography.titleMedium
          )
        }
      }

      HorizontalPager(
        state = pagerState,
        modifier = Modifier.weight(1f).fillMaxWidth()
      ) { index ->
        val page = pages[index]
        Column(
          modifier = Modifier.fillMaxSize(),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Center
        ) {
          InsetGroupedCard(
            modifier = Modifier.widthIn(max = 340.dp)
          ) {
            Image(
              painter = painterResource(id = page.drawableRes),
              contentDescription = page.title,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxWidth().height(250.dp)
            )
          }
          Spacer(modifier = Modifier.height(AppSpacing.xxxl))
          Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary,
            textAlign = TextAlign.Center
          )
          Spacer(modifier = Modifier.height(AppSpacing.md))
          Text(
            text = page.description,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textSecondary,
            textAlign = TextAlign.Center
          )
        }
      }

      Row(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
      ) {
        repeat(pages.size) { idx ->
          val active = pagerState.currentPage == idx
          Box(
            modifier =
              Modifier
                .height(8.dp)
                .width(if (active) 24.dp else 8.dp)
                .clip(CircleShape)
                .background(if (active) colors.primary else colors.border)
          )
        }
      }

      Spacer(modifier = Modifier.height(AppSpacing.xxl))
      val isLast = pagerState.currentPage == pages.lastIndex
      PrimaryButton(
        text = if (isLast) strings.finishBtn else strings.continueBtn,
        onClick = {
          if (isLast) {
            onFinish()
          } else {
            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
          }
        },
        testTag = "onboarding_next_btn"
      )
    }
  }
}

@Composable
fun PermissionExplanationScreen(
  onComplete: () -> Unit,
  onStartScanNow: () -> Unit = onComplete,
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
  var installGuardGranted by remember {
    mutableStateOf(InstallGuardAccessibilityService.isServiceEnabled(context))
  }

  DisposableEffect(lifecycleOwner) {
    val observer =
      LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
          notifGranted = checkNotif()
          allFilesGranted = checkAllFiles()
          installGuardGranted = InstallGuardAccessibilityService.isServiceEnabled(context)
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
    contentAlignment = Alignment.Center
  ) {
    Column(
      modifier =
        Modifier
          .widthIn(max = 560.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(AppSpacing.xxl),
      verticalArrangement = Arrangement.SpaceBetween
    ) {
      Column {
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Image(
            painter = painterResource(id = R.drawable.img_cartoon_hero_1796307825732),
            contentDescription = strings.permIntroTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(18.dp))
          )
          Spacer(modifier = Modifier.width(AppSpacing.md))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.permIntroTitle,
              style = MaterialTheme.typography.headlineMedium,
              color = colors.textPrimary
            )
          }
        }
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        Text(
          text = strings.permIntroSubtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(AppSpacing.xl))

        InsetGroupedCard {
          PermissionWizardRow(
            icon = Icons.Default.NotificationsActive,
            iconColor = colors.primary,
            title = strings.permNotifTitle,
            description = strings.permNotifDesc,
            isGranted = notifGranted,
            grantedLabel = strings.permGranted,
            grantButtonLabel = strings.permGrantBtn,
            onGrantClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              }
            },
            testTag = "request_notifications_btn"
          )
          HairlineDivider()
          PermissionWizardRow(
            icon = Icons.Default.FolderOpen,
            iconColor = colors.warning,
            title = strings.permFilesTitle,
            description = strings.permFilesDesc,
            isGranted = allFilesGranted,
            grantedLabel = strings.permGranted,
            grantButtonLabel = strings.permGrantBtn,
            onGrantClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val appIntent =
                  Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:${context.packageName}")
                  )
                val fallbackIntent = Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                runCatching { context.startActivity(appIntent) }
                  .onFailure { runCatching { context.startActivity(fallbackIntent) } }
              }
            },
            testTag = "request_all_files_btn"
          )
          HairlineDivider()
          PermissionWizardRow(
            icon = Icons.Default.Apps,
            iconColor = colors.success,
            title = strings.permAllAppsTitle,
            description = strings.permAllAppsDesc,
            isGranted = true,
            grantedLabel = strings.permIncluded,
            grantButtonLabel = strings.permIncluded,
            onGrantClick = {}
          )
          HairlineDivider()
          PermissionWizardRow(
            icon = Icons.Default.GppGood,
            iconColor = colors.danger,
            title = strings.permGuardTitle,
            description = strings.permGuardDesc,
            isGranted = installGuardGranted,
            grantedLabel = strings.permGranted,
            grantButtonLabel = strings.permGrantBtn,
            onGrantClick = {
              runCatching {
                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
              }
            },
            testTag = "request_install_guard_btn"
          )
        }
      }

      Spacer(modifier = Modifier.height(AppSpacing.xl))
      Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
        PrimaryButton(
          text = strings.startScanNowBtn,
          onClick = onStartScanNow,
          icon = Icons.Default.Radar,
          testTag = "perm_intro_scan_now_btn"
        )
        SecondaryButton(
          text = strings.startUsingBtn,
          onClick = onComplete,
          icon = Icons.Default.Shield,
          testTag = "perm_intro_finish_btn"
        )
      }
    }
  }
}

@Composable
private fun PermissionWizardRow(
  icon: ImageVector,
  iconColor: Color,
  title: String,
  description: String,
  isGranted: Boolean,
  grantedLabel: String,
  grantButtonLabel: String,
  onGrantClick: () -> Unit,
  testTag: String? = null
) {
  val colors = LocalSecurityColors.current
  Column(modifier = Modifier.fillMaxWidth().padding(AppSpacing.lg)) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      SquircleIconBadge(icon = icon, backgroundColor = iconColor, size = 38)
      Spacer(modifier = Modifier.width(AppSpacing.md))
      Column(modifier = Modifier.weight(1f)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary
        )
      }
      Spacer(modifier = Modifier.width(AppSpacing.sm))
      if (isGranted) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = colors.success.copy(alpha = 0.14f)
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = grantedLabel,
              tint = colors.success,
              modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = grantedLabel,
              style = MaterialTheme.typography.labelSmall,
              color = colors.success,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      } else {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = colors.primary,
          modifier =
            Modifier
              .heightIn(min = 36.dp)
              .clip(RoundedCornerShape(999.dp))
              .clickable(onClick = onGrantClick)
              .let { if (testTag != null) it.testTag(testTag) else it }
        ) {
          Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
          ) {
            Text(
              text = grantButtonLabel,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              fontWeight = FontWeight.SemiBold
            )
          }
        }
      }
    }
  }
}
