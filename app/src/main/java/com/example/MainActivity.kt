package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.local.UserPreferencesState
import com.example.ui.localization.LocalStrings
import com.example.ui.localization.getAppStrings
import com.example.ui.screens.AppDetailsScreen
import com.example.ui.screens.AppFilterOption
import com.example.ui.screens.AppsHubScreen
import com.example.ui.screens.LanguageSelectionScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PermissionExplanationScreen
import com.example.ui.screens.ProtectHomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageGuardScreen
import com.example.ui.state.MainViewModel
import com.example.ui.theme.ApkQoriqchiTheme
import com.example.ui.theme.LocalSecurityColors

object AppRoutes {
  const val LANGUAGE = "language"
  const val ONBOARDING = "onboarding"
  const val PERMISSIONS_INTRO = "permissions_intro"
  const val APPS = "apps"
  const val PROTECT_HOME = "protect_home"
  const val STORAGE_GUARD = "storage_guard"
  const val APP_DETAILS = "app_details/{packageName}"
  const val SETTINGS = "settings"

  fun appDetails(packageName: String) = "app_details/${Uri.encode(packageName)}"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val isCenter: Boolean,
  val testTag: String
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as ApkQoriqchiApp
    setContent {
      val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app.securityModule))
      ApkQoriqchiRoot(viewModel = viewModel)
    }
  }
}

@Composable
fun ApkQoriqchiRoot(viewModel: MainViewModel) {
  val loadedPreferences by viewModel.preferencesLoaded.collectAsStateWithLifecycle()
  val activeTheme = loadedPreferences?.themeMode ?: com.example.data.local.AppThemeMode.SYSTEM
  val strings = remember(loadedPreferences?.language) {
    getAppStrings(loadedPreferences?.language ?: com.example.data.local.AppLanguage.UZ)
  }

  ApkQoriqchiTheme(themeMode = activeTheme) {
    CompositionLocalProvider(LocalStrings provides strings) {
      if (loadedPreferences == null) {
        val colors = LocalSecurityColors.current
        Box(
          modifier = Modifier.fillMaxSize().background(colors.background),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = Icons.Default.Shield,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(56.dp)
          )
        }
      } else {
        ApkQoriqchiAppShell(viewModel = viewModel, preferences = loadedPreferences!!)
      }
    }
  }
}

@Composable
private fun ApkQoriqchiAppShell(
  viewModel: MainViewModel,
  preferences: UserPreferencesState
) {
  val navController = rememberNavController()
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
  val apps by viewModel.installedApps.collectAsStateWithLifecycle()
  val appsLoading by viewModel.appsLoading.collectAsStateWithLifecycle()
  val appsError by viewModel.appsError.collectAsStateWithLifecycle()
  val selectedApp by viewModel.selectedApp.collectAsStateWithLifecycle()
  val fullScanProgress by viewModel.fullScanProgress.collectAsStateWithLifecycle()
  val riskyApks by viewModel.riskyApkReports.collectAsStateWithLifecycle()
  val folderLoading by viewModel.folderLoading.collectAsStateWithLifecycle()

  var appsFilterNonce by remember { mutableIntStateOf(0) }
  var appsFilterRequest by remember { mutableStateOf(AppFilterOption.ALL to 0) }

  val startDestination =
    remember(preferences.onboardingCompleted, preferences.permissionIntroCompleted) {
      when {
        !preferences.onboardingCompleted -> AppRoutes.LANGUAGE
        !preferences.permissionIntroCompleted -> AppRoutes.PERMISSIONS_INTRO
        else -> AppRoutes.PROTECT_HOME
      }
    }

  val bottomTabs =
    listOf(
      BottomTab(AppRoutes.APPS, strings.navApps, Icons.Default.Apps, false, "nav_apps"),
      BottomTab(AppRoutes.PROTECT_HOME, strings.navScan, Icons.Default.Shield, true, "nav_dashboard"),
      BottomTab(
        AppRoutes.STORAGE_GUARD,
        strings.navStorage,
        Icons.AutoMirrored.Filled.List,
        false,
        "nav_storage"
      )
    )

  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showPrimaryChrome = bottomTabs.any { it.route == currentRoute }

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useNavigationRail = maxWidth >= 600.dp

    Scaffold(
      containerColor = colors.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (showPrimaryChrome && !useNavigationRail) {
          ThreeTabBottomBar(
            tabs = bottomTabs,
            currentRoute = currentRoute,
            onTabClick = { tab ->
              if (tab.route == AppRoutes.APPS) {
                appsFilterRequest = AppFilterOption.ALL to ++appsFilterNonce
              }
              if (tab.route == AppRoutes.PROTECT_HOME && currentRoute == AppRoutes.PROTECT_HOME) {
                if (!fullScanProgress.isRunning) {
                  viewModel.startFullDeviceScan()
                }
              } else {
                navigateTab(tab.route)
              }
            }
          )
        }
      }
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showPrimaryChrome && useNavigationRail) {
          NavigationRail(containerColor = colors.surface) {
            bottomTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = {
                  if (tab.route == AppRoutes.APPS) {
                    appsFilterRequest = AppFilterOption.ALL to ++appsFilterNonce
                  }
                  navigateTab(tab.route)
                },
                icon = { Icon(tab.icon, contentDescription = tab.label) },
                label = { Text(tab.label, maxLines = 1) },
                colors =
                  NavigationRailItemDefaults.colors(
                    selectedIconColor = colors.primary,
                    selectedTextColor = colors.primary,
                    indicatorColor = colors.primary.copy(alpha = 0.14f),
                    unselectedIconColor = colors.textSecondary,
                    unselectedTextColor = colors.textSecondary
                  ),
                modifier = Modifier.testTag(tab.testTag)
              )
            }
          }
        }

        NavHost(
          navController = navController,
          startDestination = startDestination,
          modifier = Modifier.weight(1f).fillMaxSize()
        ) {
          composable(AppRoutes.LANGUAGE) {
            LanguageSelectionScreen(
              selectedLanguage = preferences.language,
              onSelectLanguage = viewModel::setLanguage,
              onContinue = { navController.navigate(AppRoutes.ONBOARDING) }
            )
          }

          composable(AppRoutes.ONBOARDING) {
            OnboardingScreen(
              onFinish = {
                viewModel.completeOnboarding()
                navController.navigate(AppRoutes.PERMISSIONS_INTRO) {
                  popUpTo(AppRoutes.LANGUAGE) { inclusive = true }
                }
              }
            )
          }

          composable(AppRoutes.PERMISSIONS_INTRO) {
            PermissionExplanationScreen(
              onComplete = {
                viewModel.completePermissionIntro()
                navController.navigate(AppRoutes.PROTECT_HOME) {
                  popUpTo(AppRoutes.PERMISSIONS_INTRO) { inclusive = true }
                }
              },
              onStartScanNow = {
                viewModel.completePermissionIntro()
                viewModel.startFullDeviceScan()
                navController.navigate(AppRoutes.PROTECT_HOME) {
                  popUpTo(AppRoutes.PERMISSIONS_INTRO) { inclusive = true }
                }
              }
            )
          }

          composable(AppRoutes.PROTECT_HOME) {
            ProtectHomeScreen(
              preferences = preferences,
              stats = stats,
              fullScanProgress = fullScanProgress,
              riskyApks = riskyApks,
              onStartScan = viewModel::startFullDeviceScan,
              onCancelScan = viewModel::cancelFullDeviceScan,
              onDeleteRiskyApk = viewModel::deleteApkFile,
              onOpenAppsFilter = { filter ->
                appsFilterRequest = filter to ++appsFilterNonce
                navigateTab(AppRoutes.APPS)
              },
              onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
            )
          }

          composable(AppRoutes.APPS) {
            AppsHubScreen(
              apps = apps,
              isLoading = appsLoading,
              error = appsError,
              filterRequest = appsFilterRequest,
              onRefresh = viewModel::refreshInstalledApps,
              onSelectApp = { pkg ->
                viewModel.selectApp(pkg)
                navController.navigate(AppRoutes.appDetails(pkg))
              },
              onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
            )
          }

          composable(AppRoutes.STORAGE_GUARD) {
            StorageGuardScreen(
              preferences = preferences,
              stats = stats,
              riskyApks = riskyApks,
              isLoading = folderLoading,
              onRefreshStorage = viewModel::loadTelegramAndDownloadApks,
              onDeleteApk = viewModel::deleteApkFile,
              onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
            )
          }

          composable(
            route = AppRoutes.APP_DETAILS,
            arguments = listOf(navArgument("packageName") { type = NavType.StringType })
          ) { entry ->
            val pkg = entry.arguments?.getString("packageName").orEmpty()
            AppDetailsScreen(
              app = selectedApp?.takeIf { it.packageName == pkg } ?: apps.firstOrNull { it.packageName == pkg },
              onBack = { navController.popBackStack() }
            )
          }

          composable(AppRoutes.SETTINGS) {
            SettingsScreen(
              preferences = preferences,
              onSetThemeMode = viewModel::setThemeMode,
              onSetLanguage = viewModel::setLanguage,
              onSetProtectionEnabled = { enabled ->
                viewModel.setMonitorNewApps(enabled)
                viewModel.setNotificationsEnabled(enabled)
              },
              onSetInstallGuardEnabled = viewModel::setInstallGuardEnabled,
              onOpenPermissionsWizard = { navController.navigate(AppRoutes.PERMISSIONS_INTRO) },
              onBack = { navController.popBackStack() }
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ThreeTabBottomBar(
  tabs: List<BottomTab>,
  currentRoute: String?,
  onTabClick: (BottomTab) -> Unit
) {
  val colors = LocalSecurityColors.current
  Surface(
    color = colors.surface,
    tonalElevation = 0.dp
  ) {
    Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
      HorizontalDivider(thickness = 0.6.dp, color = colors.border.copy(alpha = 0.7f))
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
      ) {
        tabs.forEach { tab ->
          val selected = currentRoute == tab.route
          Column(
            modifier =
              Modifier
                .weight(1f)
                .heightIn(min = 52.dp)
                .clip(CircleShape)
                .clickable { onTabClick(tab) }
                .padding(vertical = 4.dp)
                .testTag(tab.testTag),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
          ) {
            if (tab.isCenter) {
              Box(
                modifier =
                  Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (selected) colors.primary else colors.primary.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
              ) {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = tab.label,
                  tint = Color.White,
                  modifier = Modifier.size(22.dp)
                )
              }
            } else {
              Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = if (selected) colors.primary else colors.textSecondary,
                modifier = Modifier.size(22.dp)
              )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
              text = tab.label,
              style = MaterialTheme.typography.labelSmall,
              color = if (selected) colors.primary else colors.textSecondary,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
          }
        }
      }
    }
  }
}
