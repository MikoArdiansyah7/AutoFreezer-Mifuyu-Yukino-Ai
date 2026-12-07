package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AutoFreezeDelayOption
import com.example.model.ExecutionMode
import com.example.model.ShizukuStatus
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.FrostCyanBright

@Composable
fun PermissionStatusSection(
    executionMode: ExecutionMode,
    shizukuStatus: ShizukuStatus,
    isRootAvailable: Boolean,
    isAccessibilityEnabled: Boolean,
    strings: AppStrings,
    onPrivilegeAction: () -> Unit,
    onAccessibilityAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isWide = maxWidth >= 520.dp
        if (isWide) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrivilegeStatusCard(
                    executionMode = executionMode,
                    shizukuStatus = shizukuStatus,
                    isRootAvailable = isRootAvailable,
                    strings = strings,
                    onActionClick = onPrivilegeAction,
                    modifier = Modifier.weight(1f)
                )
                AccessibilityStatusCard(
                    isEnabled = isAccessibilityEnabled,
                    strings = strings,
                    onActionClick = onAccessibilityAction,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PrivilegeStatusCard(
                    executionMode = executionMode,
                    shizukuStatus = shizukuStatus,
                    isRootAvailable = isRootAvailable,
                    strings = strings,
                    onActionClick = onPrivilegeAction,
                    modifier = Modifier.fillMaxWidth()
                )
                AccessibilityStatusCard(
                    isEnabled = isAccessibilityEnabled,
                    strings = strings,
                    onActionClick = onAccessibilityAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PrivilegeStatusCard(
    executionMode: ExecutionMode,
    shizukuStatus: ShizukuStatus,
    isRootAvailable: Boolean,
    strings: AppStrings,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val meta = if (executionMode == ExecutionMode.ROOT && isRootAvailable) {
        StatusMeta(
            title = strings.rootReadyTitle,
            subtitle = strings.rootReadySub,
            buttonLabel = strings.actionConfigure,
            isOk = true
        )
    } else {
        when (shizukuStatus) {
            ShizukuStatus.READY -> StatusMeta(
                title = strings.shizukuReadyTitle,
                subtitle = strings.shizukuReadySub,
                buttonLabel = strings.actionOpen,
                isOk = true
            )
            ShizukuStatus.PERMISSION_REQUIRED -> StatusMeta(
                title = strings.shizukuPermTitle,
                subtitle = strings.shizukuPermSub,
                buttonLabel = strings.actionGrant,
                isOk = false
            )
            ShizukuStatus.NOT_RUNNING -> StatusMeta(
                title = strings.shizukuNotRunningTitle,
                subtitle = strings.shizukuNotRunningSub,
                buttonLabel = strings.actionOpen,
                isOk = false
            )
            ShizukuStatus.NOT_INSTALLED -> StatusMeta(
                title = strings.shizukuNotInstalledTitle,
                subtitle = strings.shizukuNotInstalledSub,
                buttonLabel = strings.actionGuide,
                isOk = false
            )
        }
    }

    val accentColor = when {
        meta.isOk -> Color(0xFF34D399)
        shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED -> Color(0xFFFBBF24)
        else -> Color(0xFFFB7185)
    }

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderAccent = accentColor.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        executionMode == ExecutionMode.ROOT && isRootAvailable -> Icons.Filled.Terminal
                        meta.isOk -> Icons.Filled.Shield
                        shizukuStatus == ShizukuStatus.PERMISSION_REQUIRED -> Icons.Filled.WarningAmber
                        else -> Icons.Filled.ErrorOutline
                    },
                    contentDescription = meta.title,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = meta.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!meta.isOk) {
                Button(
                    onClick = onActionClick,
                    modifier = Modifier.testTag("shizuku_action_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = meta.buttonLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = meta.title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun AccessibilityStatusCard(
    isEnabled: Boolean,
    strings: AppStrings,
    onActionClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = if (isEnabled) FrostCyanBright else Color(0xFFFBBF24)

    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        borderAccent = accentColor.copy(alpha = 0.65f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AccessibilityNew,
                    contentDescription = strings.accessibilityOnTitle,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEnabled) strings.accessibilityOnTitle else strings.accessibilityOffTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEnabled) strings.accessibilityOnSub else strings.accessibilityOffSub,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            FilledTonalButton(
                onClick = onActionClick,
                modifier = Modifier.testTag("accessibility_settings_button"),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = if (isEnabled) strings.actionConfigure else strings.actionEnable,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun MonitoredAppBanner(
    appName: String?,
    packageName: String?,
    delayOption: AutoFreezeDelayOption,
    strings: AppStrings,
    onFreezeNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = !packageName.isNullOrBlank(),
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        val infiniteTransition = rememberInfiniteTransition(label = "monitorPulse")
        val pulseAlpha by infiniteTransition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseAlpha"
        )

        LiquidGlassCard(
            shape = RoundedCornerShape(20.dp),
            tintColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            borderAccent = FrostCyanBright,
            enableShimmer = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .alpha(pulseAlpha)
                        .clip(CircleShape)
                        .background(Color.White)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.monitoringPrefix}: ${appName ?: packageName.orEmpty()}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val timingInfo = when (delayOption) {
                        AutoFreezeDelayOption.SCREEN_OFF_ONLY -> strings.timingScreenOff
                        AutoFreezeDelayOption.IMMEDIATE -> strings.timingImmediate
                        else -> strings.timingSeconds(delayOption.seconds)
                    }
                    Text(
                        text = timingInfo,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Normal,
                        color = Color.White.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onFreezeNow,
                    modifier = Modifier.testTag("freeze_monitored_now_button"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.AcUnit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        strings.freezeNowButton,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private data class StatusMeta(
    val title: String,
    val subtitle: String,
    val buttonLabel: String,
    val isOk: Boolean
)
