package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GppMaybe
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ApkReportEntity
import com.example.security.model.FullScanProgress
import com.example.security.model.StageStatus
import com.example.ui.components.InsetGroupedCard
import com.example.ui.components.PrimaryButton
import com.example.ui.components.SecondaryButton
import com.example.ui.components.SquircleIconBadge
import com.example.ui.localization.LocalStrings
import com.example.ui.theme.AppSpacing
import com.example.ui.theme.LocalSecurityColors

@Composable
internal fun CircularSafetyBadge(
  score: Int,
  accentColor: Color,
  title: String
) {
  val colors = LocalSecurityColors.current

  Box(
    modifier = Modifier.size(168.dp),
    contentAlignment = Alignment.Center
  ) {
    Canvas(modifier = Modifier.size(168.dp)) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent)
          )
      )
      drawCircle(
        color = accentColor.copy(alpha = 0.16f),
        radius = size.minDimension / 2f - 6.dp.toPx()
      )
      drawCircle(
        color = accentColor,
        radius = size.minDimension / 2f - 6.dp.toPx(),
        style = Stroke(width = 4.dp.toPx())
      )
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Icon(
        imageVector = Icons.Default.Shield,
        contentDescription = title,
        tint = colors.primary,
        modifier = Modifier.size(34.dp)
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.bodySmall,
        color = colors.textSecondary
      )
      Text(
        text = "$score%",
        style = MaterialTheme.typography.headlineLarge.copy(fontSize = 32.sp),
        color = accentColor,
        fontWeight = FontWeight.Bold
      )
    }
  }
}

@Composable
internal fun RadarScanningSection(
  progress: FullScanProgress,
  onCancelScan: () -> Unit
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current

  val infiniteTransition = rememberInfiniteTransition(label = "radar")
  val sweepAngle by
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 360f,
      animationSpec = infiniteRepeatable(tween(1900, easing = LinearEasing), RepeatMode.Restart),
      label = "sweepAngle"
    )
  val pulseScale by
    infiniteTransition.animateFloat(
      initialValue = 0.85f,
      targetValue = 1.08f,
      animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
      label = "pulseScale"
    )

  val runningStage =
    progress.stages.firstOrNull { it.status == StageStatus.RUNNING }
      ?: progress.stages.lastOrNull { it.status == StageStatus.COMPLETED }
  val statusText =
    runningStage?.let { strings.stageLabels[it.id] } ?: strings.scanningInProgress

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = AppSpacing.lg),
    horizontalAlignment = Alignment.CenterHorizontally
  ) {
    Spacer(modifier = Modifier.height(AppSpacing.md))
    Box(
      modifier = Modifier.size(144.dp),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.size(144.dp)) {
        drawArc(
          color = colors.primary.copy(alpha = 0.25f),
          startAngle = 0f,
          sweepAngle = 360f,
          useCenter = false,
          style = Stroke(width = 3.dp.toPx())
        )
        rotate(sweepAngle) {
          drawArc(
            color = colors.primary,
            startAngle = 0f,
            sweepAngle = 95f,
            useCenter = false,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
          )
        }
      }

      Box(
        modifier =
          Modifier
            .size((54 * pulseScale).dp)
            .clip(CircleShape)
            .background(colors.primary),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = Icons.Default.Shield,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(28.dp)
        )
      }
    }

    Spacer(modifier = Modifier.height(AppSpacing.md))
    Text(
      text = strings.scanAnalysisTitle,
      style = MaterialTheme.typography.titleMedium,
      color = colors.textPrimary
    )
    Text(
      text = strings.scanningInProgress,
      style = MaterialTheme.typography.headlineMedium,
      color = colors.primary,
      fontWeight = FontWeight.Bold
    )

    Spacer(modifier = Modifier.height(AppSpacing.xl))
    Box(
      modifier = Modifier.size(220.dp),
      contentAlignment = Alignment.Center
    ) {
      Canvas(modifier = Modifier.size(220.dp)) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
          brush =
            Brush.radialGradient(
              colors =
                listOf(
                  colors.primary.copy(alpha = 0.24f),
                  colors.success.copy(alpha = 0.10f),
                  Color.Transparent
                ),
              center = center,
              radius = radius
            )
        )
        listOf(0.45f, 0.72f, 0.96f).forEach { factor ->
          drawCircle(
            color = colors.primary.copy(alpha = 0.28f),
            radius = radius * factor,
            style = Stroke(width = 1.4.dp.toPx())
          )
        }
        rotate(sweepAngle) {
          drawArc(
            brush =
              Brush.sweepGradient(
                0.0f to Color.Transparent,
                0.12f to colors.primary.copy(alpha = 0.42f),
                0.20f to colors.success.copy(alpha = 0.68f),
                0.22f to Color.Transparent,
                1.0f to Color.Transparent
              ),
            startAngle = 0f,
            sweepAngle = 76f,
            useCenter = true
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(AppSpacing.lg))
    Text(
      text = statusText,
      style = MaterialTheme.typography.titleMedium,
      color = colors.textSecondary,
      textAlign = TextAlign.Center
    )

    Spacer(modifier = Modifier.height(AppSpacing.xl))
    SecondaryButton(
      text = strings.cancelScan,
      icon = Icons.Default.Cancel,
      tint = colors.danger,
      onClick = onCancelScan,
      testTag = "cancel_full_scan_btn"
    )
  }
}

@Composable
internal fun ProtectionPromptCard(
  icon: ImageVector,
  accentColor: Color,
  title: String,
  description: String,
  buttonText: String,
  onClick: () -> Unit,
  testTag: String
) {
  val colors = LocalSecurityColors.current
  Surface(
    modifier = Modifier.fillMaxWidth().testTag(testTag),
    shape = RoundedCornerShape(18.dp),
    color = accentColor.copy(alpha = 0.12f)
  ) {
    Column(modifier = Modifier.padding(AppSpacing.lg)) {
      Row(verticalAlignment = Alignment.Top) {
        SquircleIconBadge(icon = icon, backgroundColor = accentColor, size = 40)
        Spacer(modifier = Modifier.width(AppSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
          )
        }
      }
      Spacer(modifier = Modifier.height(AppSpacing.md))
      PrimaryButton(
        text = buttonText,
        containerColor = accentColor,
        onClick = onClick
      )
    }
  }
}

@Composable
internal fun CompactPermissionCard(
  icon: ImageVector,
  accentColor: Color,
  title: String,
  description: String,
  onClick: () -> Unit,
  testTag: String
) {
  val colors = LocalSecurityColors.current
  InsetGroupedCard(
    modifier =
      Modifier
        .clip(RoundedCornerShape(18.dp))
        .clickable(onClick = onClick)
        .testTag(testTag)
  ) {
    Row(
      modifier = Modifier.padding(AppSpacing.lg),
      verticalAlignment = Alignment.CenterVertically
    ) {
      SquircleIconBadge(icon = icon, backgroundColor = accentColor, size = 40)
      Spacer(modifier = Modifier.width(AppSpacing.md))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = colors.textSecondary
        )
      }
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = accentColor
      )
    }
  }
}

@Composable
internal fun RiskyApkAlertCard(
  report: ApkReportEntity,
  onDeleteClick: () -> Unit
) {
  val colors = LocalSecurityColors.current
  val strings = LocalStrings.current
  val accent = if (report.riskScore >= 50) colors.danger else colors.warning

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    color = accent.copy(alpha = 0.12f)
  ) {
    Column(modifier = Modifier.padding(AppSpacing.lg)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        SquircleIconBadge(icon = Icons.Default.GppMaybe, backgroundColor = accent, size = 40)
        Spacer(modifier = Modifier.width(AppSpacing.md))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.riskyApksFoundTitle,
            style = MaterialTheme.typography.titleMedium,
            color = accent,
            fontWeight = FontWeight.SemiBold
          )
          Text(
            text = report.appName.ifBlank { report.fileName },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
          )
          Text(
            text = strings.riskyApksFoundDesc,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
          )
        }
      }
      Spacer(modifier = Modifier.height(AppSpacing.md))
      PrimaryButton(
        text = strings.deleteApkBtn,
        icon = Icons.Default.DeleteOutline,
        containerColor = accent,
        onClick = onDeleteClick,
        testTag = "home_delete_risky_apk_btn"
      )
    }
  }
}

@Composable
internal fun StatusCountPill(
  count: Int,
  label: String,
  icon: ImageVector,
  tint: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  val colors = LocalSecurityColors.current
  Surface(
    modifier = modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
    shape = RoundedCornerShape(16.dp),
    color = tint.copy(alpha = 0.11f)
  ) {
    Column(
      modifier = Modifier.padding(vertical = AppSpacing.md, horizontal = AppSpacing.sm),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = tint,
        modifier = Modifier.size(20.dp)
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = count.toString(),
        style = MaterialTheme.typography.headlineMedium,
        color = tint,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = colors.textSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}
