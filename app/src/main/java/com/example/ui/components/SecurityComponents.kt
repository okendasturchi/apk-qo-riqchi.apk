package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.security.model.InstalledAppInfo
import com.example.security.model.RiskLevel
import com.example.security.model.ScanVerdict
import com.example.ui.localization.LocalStrings
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors

/** iOS / Telegram style borderless inset grouped container */
@Composable
fun InsetGroupedCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit
) {
  val colors = LocalSecurityColors.current
  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = colors.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = if (colors.isDark) 0.dp else 1.5.dp),
    content = content
  )
}

@Composable
fun HairlineDivider(modifier: Modifier = Modifier) {
  val colors = LocalSecurityColors.current
  HorizontalDivider(
    modifier = modifier.padding(start = 60.dp),
    thickness = 0.6.dp,
    color = colors.border.copy(alpha = 0.7f)
  )
}

/** Signature iOS / Telegram squircle colored icon */
@Composable
fun SquircleIconBadge(
  icon: ImageVector,
  backgroundColor: Color,
  modifier: Modifier = Modifier,
  size: Int = 34
) {
  Box(
    modifier =
      modifier
        .size(size.dp)
        .clip(RoundedCornerShape(10.dp))
        .background(backgroundColor),
    contentAlignment = Alignment.Center
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = Color.White,
      modifier = Modifier.size((size * 0.56f).dp)
    )
  }
}

@Composable
fun AppHeader(
  title: String,
  modifier: Modifier = Modifier,
  showBack: Boolean = false,
  onBackClick: () -> Unit = {},
  onSettingsClick: (() -> Unit)? = null
) {
  val colors = LocalSecurityColors.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
    verticalAlignment = Alignment.CenterVertically
  ) {
    if (showBack) {
      IconButton(
        onClick = onBackClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("header_back_button")
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          tint = colors.primary
        )
      }
      Spacer(modifier = Modifier.width(AppSpacing.xs))
    } else {
      Image(
        painter = painterResource(id = R.drawable.ic_launcher_shield_v2_1796309280267),
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
      )
      Spacer(modifier = Modifier.width(AppSpacing.md))
    }

    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      color = colors.textPrimary,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f)
    )

    if (onSettingsClick != null) {
      IconButton(
        onClick = onSettingsClick,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("header_settings_btn")
      ) {
        Icon(
          imageVector = Icons.Default.Settings,
          contentDescription = "Settings",
          tint = colors.primary
        )
      }
    }
  }
}

@Composable
fun RiskBadge(
  riskLevel: RiskLevel,
  labelOverride: String? = null,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current
  val (tint, icon) =
    when (riskLevel) {
      RiskLevel.LOW -> colors.success to Icons.Default.VerifiedUser
      RiskLevel.MEDIUM -> colors.warning to Icons.Default.WarningAmber
      RiskLevel.HIGH -> colors.highRisk to Icons.Default.WarningAmber
      RiskLevel.CRITICAL -> colors.danger to Icons.Default.GppBad
      RiskLevel.UNKNOWN -> colors.unknown to Icons.Default.HelpOutline
    }

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(999.dp),
    color = tint.copy(alpha = 0.14f)
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = icon,
        contentDescription = labelOverride ?: strings.riskLabel(riskLevel),
        tint = tint,
        modifier = Modifier.size(14.dp)
      )
      Spacer(modifier = Modifier.width(4.dp))
      Text(
        text = labelOverride ?: strings.riskLabel(riskLevel),
        style = MaterialTheme.typography.labelSmall,
        color = tint,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1
      )
    }
  }
}

@Composable
fun VerdictBadge(verdict: ScanVerdict, modifier: Modifier = Modifier) {
  val strings = LocalStrings.current
  val mappedRisk =
    when (verdict) {
      ScanVerdict.SAFE -> RiskLevel.LOW
      ScanVerdict.SUSPICIOUS -> RiskLevel.MEDIUM
      ScanVerdict.MALICIOUS -> RiskLevel.CRITICAL
      ScanVerdict.UNKNOWN -> RiskLevel.UNKNOWN
    }
  RiskBadge(riskLevel = mappedRisk, labelOverride = strings.verdictLabel(verdict), modifier = modifier)
}

@Composable
fun PrimaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  isLoading: Boolean = false,
  icon: ImageVector? = null,
  containerColor: Color? = null,
  testTag: String? = null
) {
  val colors = LocalSecurityColors.current
  Button(
    onClick = onClick,
    enabled = enabled && !isLoading,
    shape = RoundedCornerShape(16.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = containerColor ?: colors.primary,
        contentColor = Color.White,
        disabledContainerColor = colors.surfaceElevated,
        disabledContentColor = colors.textSecondary
      ),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 54.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
  ) {
    if (isLoading) {
      CircularProgressIndicator(
        modifier = Modifier.size(18.dp),
        strokeWidth = 2.dp,
        color = Color.White
      )
      Spacer(modifier = Modifier.width(AppSpacing.sm))
    } else if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(20.dp))
      Spacer(modifier = Modifier.width(AppSpacing.sm))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun SecondaryButton(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  icon: ImageVector? = null,
  tint: Color? = null,
  testTag: String? = null
) {
  val colors = LocalSecurityColors.current
  val effectiveTint = tint ?: colors.primary
  Button(
    onClick = onClick,
    enabled = enabled,
    shape = RoundedCornerShape(14.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = effectiveTint.copy(alpha = 0.12f),
        contentColor = effectiveTint,
        disabledContainerColor = colors.surfaceElevated,
        disabledContentColor = colors.textSecondary
      ),
    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 50.dp)
        .let { if (testTag != null) it.testTag(testTag) else it }
  ) {
    if (icon != null) {
      Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(modifier = Modifier.width(AppSpacing.sm))
    }
    Text(
      text = text,
      style = MaterialTheme.typography.labelMedium.copy(fontSize = 14.sp),
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis
    )
  }
}

@Composable
fun SectionHeader(
  title: String,
  actionLabel: String? = null,
  onActionClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Row(
    modifier = modifier.fillMaxWidth().padding(horizontal = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = colors.textSecondary,
      fontWeight = FontWeight.SemiBold
    )
    if (actionLabel != null && onActionClick != null) {
      TextButton(
        onClick = onActionClick,
        modifier = Modifier.heightIn(min = 48.dp)
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelMedium,
          color = colors.primary
        )
      }
    }
  }
}

@Composable
fun AppListItem(
  app: InstalledAppInfo,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  val sourceText =
    when {
      app.isSelfApp -> strings.selfAppBadge
      app.isSystemApp || app.installerPackageName == "com.android.vending" -> strings.sourcePlayMarket
      else -> strings.sourceExternal
    }
  val sourceColor =
    when {
      app.isSelfApp -> colors.success
      app.isSystemApp || app.installerPackageName == "com.android.vending" -> colors.success
      else -> colors.warning
    }

  InsetGroupedCard(
    modifier =
      modifier
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag("app_item_${app.packageName}")
  ) {
    Row(
      modifier = Modifier.padding(AppSpacing.lg),
      verticalAlignment = Alignment.CenterVertically
    ) {
      val rowBitmap =
        androidx.compose.runtime.remember(app.packageName, app.lastUpdateTime) {
          runCatching { app.icon?.toBitmap(96, 96)?.asImageBitmap() }.getOrNull()
        }
      if (rowBitmap != null) {
        Image(
          bitmap = rowBitmap,
          contentDescription = app.appName,
          modifier = Modifier.size(48.dp).clip(RoundedCornerShape(13.dp))
        )
      } else {
        SquircleIconBadge(icon = Icons.Default.Shield, backgroundColor = colors.primary, size = 48)
      }

      Spacer(modifier = Modifier.width(AppSpacing.md))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = app.appName,
          style = MaterialTheme.typography.titleMedium,
          color = colors.textPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
          text = sourceText,
          style = MaterialTheme.typography.bodySmall,
          color = sourceColor,
          fontWeight = FontWeight.Medium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis
        )
      }

      Spacer(modifier = Modifier.width(AppSpacing.sm))
      RiskBadge(
        riskLevel = app.riskAssessment.riskLevel,
        labelOverride = if (app.isSelfApp) strings.verdictSafe else null
      )
    }
  }
}

@Composable
fun SearchBarField(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = {
      Text(
        text = placeholder,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textSecondary
      )
    },
    leadingIcon = {
      Icon(
        imageVector = Icons.Default.Search,
        contentDescription = null,
        tint = colors.textSecondary
      )
    },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(onClick = { onQueryChange("") }) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = "Clear",
            tint = colors.textSecondary
          )
        }
      }
    },
    shape = RoundedCornerShape(16.dp),
    colors =
      OutlinedTextFieldDefaults.colors(
        focusedContainerColor = colors.surface,
        unfocusedContainerColor = colors.surface,
        focusedBorderColor = colors.primary,
        unfocusedBorderColor = Color.Transparent,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary
      ),
    modifier = modifier.fillMaxWidth().testTag("search_input")
  )
}

@Composable
fun <T> FilterChipRow(
  options: List<Pair<T, String>>,
  selected: T,
  onSelected: (T) -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Row(
    modifier = modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
  ) {
    options.forEach { (value, label) ->
      val isSelected = value == selected
      FilterChip(
        selected = isSelected,
        onClick = { onSelected(value) },
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        shape = RoundedCornerShape(999.dp),
        colors =
          FilterChipDefaults.filterChipColors(
            selectedContainerColor = colors.primary,
            selectedLabelColor = Color.White,
            containerColor = colors.surface,
            labelColor = colors.textSecondary
          ),
        border = null,
        modifier = Modifier.heightIn(min = 40.dp)
      )
    }
  }
}

@Composable
fun InfoBanner(
  text: String,
  accentColor: Color? = null,
  icon: ImageVector = Icons.Default.CheckCircle,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  val effectiveTint = accentColor ?: colors.primary
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = effectiveTint.copy(alpha = 0.1f)
  ) {
    Row(
      modifier = Modifier.padding(AppSpacing.md),
      verticalAlignment = Alignment.CenterVertically
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = effectiveTint,
        modifier = Modifier.size(18.dp)
      )
      Spacer(modifier = Modifier.width(AppSpacing.sm))
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textPrimary
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  title: String,
  subtitle: String = "",
  icon: ImageVector = Icons.Default.Shield,
  showCartoonMascot: Boolean = false,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  InsetGroupedCard(modifier = modifier) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(AppSpacing.xxl),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      if (showCartoonMascot) {
        Image(
          painter = painterResource(id = R.drawable.img_cartoon_scan_1796307824566),
          contentDescription = title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.size(120.dp).clip(RoundedCornerShape(22.dp))
        )
      } else {
        SquircleIconBadge(icon = icon, backgroundColor = colors.primary, size = 54)
      }
      Spacer(modifier = Modifier.height(AppSpacing.md))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = colors.textPrimary,
        textAlign = TextAlign.Center
      )
      if (subtitle.isNotBlank()) {
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary,
          textAlign = TextAlign.Center
        )
      }
    }
  }
}

@Composable
fun ErrorStateCard(
  message: String,
  retryLabel: String,
  onRetry: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  InsetGroupedCard(modifier = modifier) {
    Column(
      modifier = Modifier.padding(AppSpacing.xl),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      SquircleIconBadge(icon = Icons.Default.ErrorOutline, backgroundColor = colors.danger, size = 44)
      Spacer(modifier = Modifier.height(AppSpacing.sm))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.textPrimary
      )
      Spacer(modifier = Modifier.height(AppSpacing.md))
      SecondaryButton(text = retryLabel, onClick = onRetry, tint = colors.danger)
    }
  }
}

@Composable
fun LoadingSkeletonList(count: Int = 4, modifier: Modifier = Modifier) {
  val colors = LocalSecurityColors.current
  val transition = rememberInfiniteTransition(label = "skeleton")
  val alpha by
    transition.animateFloat(
      initialValue = 0.4f,
      targetValue = 0.85f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "skeletonAlpha"
    )
  Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
    repeat(count) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface.copy(alpha = alpha))
      )
    }
  }
}

@Composable
fun SettingsRowItem(
  title: String,
  subtitle: String? = null,
  icon: ImageVector,
  iconBgColor: Color? = null,
  onClick: () -> Unit,
  trailing: (@Composable () -> Unit)? = null,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .heightIn(min = 58.dp)
        .clickable(onClick = onClick)
        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
    verticalAlignment = Alignment.CenterVertically
  ) {
    SquircleIconBadge(
      icon = icon,
      backgroundColor = iconBgColor ?: colors.primary,
      size = 34
    )
    Spacer(modifier = Modifier.width(AppSpacing.md))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = colors.textPrimary
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary
        )
      }
    }
    if (trailing != null) {
      trailing()
    } else {
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = colors.textSecondary
      )
    }
  }
}

@Composable
fun ConfirmActionDialog(
  title: String,
  body: String,
  confirmLabel: String,
  cancelLabel: String,
  onConfirm: () -> Unit,
  onDismiss: () -> Unit,
  isDestructive: Boolean = true
) {
  val colors = LocalSecurityColors.current
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = colors.surface,
    titleContentColor = colors.textPrimary,
    textContentColor = colors.textSecondary,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
    confirmButton = {
      TextButton(onClick = onConfirm) {
        Text(
          text = confirmLabel,
          color = if (isDestructive) colors.danger else colors.primary,
          fontWeight = FontWeight.SemiBold
        )
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = cancelLabel, color = colors.textSecondary)
      }
    }
  )
}

@Composable
fun SimpleCircleProgress(progress: Float): Float {
  val animated by
    animateFloatAsState(
      targetValue = progress.coerceIn(0f, 1f),
      animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
      label = "circleProgress"
    )
  return animated
}
