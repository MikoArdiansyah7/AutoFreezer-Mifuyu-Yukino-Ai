package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ManagedAppInfo
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.FrostCyanBright

private val APP_CARD_SHAPE = RoundedCornerShape(22.dp)
private val APP_ICON_SHAPE = RoundedCornerShape(14.dp)
private val STATUS_BADGE_SHAPE = RoundedCornerShape(8.dp)
private val FROZEN_GRAYSCALE_FILTER = ColorFilter.colorMatrix(
    ColorMatrix().apply { setToSaturation(0.12f) }
)

@Composable
fun AppListItem(
    app: ManagedAppInfo,
    isBusy: Boolean,
    isMonitored: Boolean,
    strings: AppStrings,
    onCardClick: () -> Unit,
    onToggleFreeze: () -> Unit,
    onTogglePin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderAccent = if (isMonitored) FrostCyanBright else null
    val iconBitmap = app.iconBitmap

    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("app_card_${app.packageName}"),
        shape = APP_CARD_SHAPE,
        borderAccent = borderAccent,
        enablePressScale = false,
        onClick = if (!isBusy) onCardClick else null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.appName,
                        contentScale = ContentScale.Crop,
                        alpha = if (app.isFrozen) 0.58f else 1f,
                        colorFilter = if (app.isFrozen) FROZEN_GRAYSCALE_FILTER else null,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(APP_ICON_SHAPE)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(APP_ICON_SHAPE)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.appName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                if (app.isFrozen) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AcUnit,
                            contentDescription = strings.frozenLabel,
                            tint = Color.White,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = app.appName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = if (app.isFrozen) 0.88f else 1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    StatusBadge(
                        isFrozen = app.isFrozen,
                        isMonitored = isMonitored,
                        strings = strings
                    )
                }

                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                val hintText = if (app.isFrozen) {
                    strings.frozenAppHint
                } else {
                    strings.activeAppHint(app.versionName)
                }
                Text(
                    text = hintText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (app.isFrozen) FontWeight.SemiBold else FontWeight.Normal,
                    color = Color.White.copy(alpha = if (app.isFrozen) 0.94f else 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onTogglePin,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("pin_button_${app.packageName}")
            ) {
                Icon(
                    imageVector = if (app.isPinnedToFreezer) {
                        Icons.Filled.Bookmark
                    } else {
                        Icons.Outlined.BookmarkBorder
                    },
                    contentDescription = if (app.isPinnedToFreezer) {
                        strings.bookmarkRemoveDesc
                    } else {
                        strings.bookmarkAddDesc
                    },
                    tint = if (app.isPinnedToFreezer) {
                        FrostCyanBright
                    } else {
                        Color.White.copy(alpha = 0.72f)
                    }
                )
            }

            if (isBusy) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                        color = Color.White
                    )
                }
            } else {
                Switch(
                    checked = app.isFrozen,
                    onCheckedChange = { onToggleFreeze() },
                    modifier = Modifier.testTag("freeze_switch_${app.packageName}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        checkedIconColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.25f),
                        uncheckedIconColor = Color(0xFF0A1624)
                    ),
                    thumbContent = {
                        Icon(
                            imageVector = if (app.isFrozen) Icons.Filled.AcUnit else Icons.Filled.PlayArrow,
                            contentDescription = if (app.isFrozen) strings.frozenLabel else strings.activeLabel,
                            modifier = Modifier.size(SwitchDefaults.IconSize)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusBadge(
    isFrozen: Boolean,
    isMonitored: Boolean,
    strings: AppStrings
) {
    val bgColor = when {
        isMonitored -> MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
        isFrozen -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
        else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
    }
    val dotColor = when {
        isMonitored -> Color.White
        isFrozen -> FrostCyanBright
        else -> Color(0xFF34D399)
    }
    val label = when {
        isMonitored -> strings.monitoredStatusLabel
        isFrozen -> strings.frozenLabel
        else -> strings.activeLabel
    }

    Surface(
        shape = STATUS_BADGE_SHAPE,
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
