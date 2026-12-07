package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.ui.components.AnimatedGlassEntrance
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.FrostCyanBright

@Composable
fun GuideScreen(
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onOpenShizuku: () -> Unit,
    onOpenAccessibility: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item(key = "guide_header") {
            AnimatedGlassEntrance(delayMillis = 0) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp),
                    shape = RoundedCornerShape(22.dp),
                    enableShimmer = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = strings.guideTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = strings.guideSubtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        LanguageTogglePill(
                            currentLanguage = language,
                            onSelectLanguage = onSelectLanguage
                        )
                    }
                }
            }
        }

        item(key = "step_1") {
            AnimatedGlassEntrance(delayMillis = 45) {
                GuideStepCard(
                    stepLabel = strings.guideStepPrefix(1),
                    title = strings.guideStep1Title,
                    icon = Icons.Filled.RestartAlt,
                    body = strings.guideStep1Body,
                    copyLabel = strings.copyLabel
                )
            }
        }

        item(key = "step_2") {
            AnimatedGlassEntrance(delayMillis = 90) {
                GuideStepCard(
                    stepLabel = strings.guideStepPrefix(2),
                    title = strings.guideStep2Title,
                    icon = Icons.Filled.DeveloperMode,
                    body = strings.guideStep2Body,
                    copyLabel = strings.copyLabel,
                    actionLabel = strings.guideOpenShizukuBtn,
                    actionTestTag = "guide_open_shizuku_button",
                    onAction = onOpenShizuku
                )
            }
        }

        item(key = "step_3") {
            AnimatedGlassEntrance(delayMillis = 135) {
                GuideStepCard(
                    stepLabel = strings.guideStepPrefix(3),
                    title = strings.guideStep3Title,
                    icon = Icons.Filled.Terminal,
                    body = strings.guideStep3Body,
                    codeSnippet = strings.gateAdbCommand,
                    copyLabel = strings.copyLabel,
                    onCopySnippet = {
                        copyToClipboard(context, "ADB Shizuku", strings.gateAdbCommand, strings.gateCopiedToast)
                    }
                )
            }
        }

        item(key = "step_4") {
            AnimatedGlassEntrance(delayMillis = 175) {
                GuideStepCard(
                    stepLabel = strings.guideStepPrefix(4),
                    title = strings.guideStep4Title,
                    icon = Icons.Filled.AccessibilityNew,
                    body = strings.guideStep4Body,
                    copyLabel = strings.copyLabel,
                    actionLabel = strings.guideOpenAccessibilityBtn,
                    actionTestTag = "guide_open_accessibility_button",
                    onAction = onOpenAccessibility
                )
            }
        }

        item(key = "step_5") {
            AnimatedGlassEntrance(delayMillis = 215) {
                GuideStepCard(
                    stepLabel = strings.guideStepPrefix(5),
                    title = strings.guideStep5Title,
                    icon = Icons.Filled.Build,
                    body = strings.guideStep5Body,
                    codeSnippet = "./gradlew assembleDebug",
                    copyLabel = strings.copyLabel,
                    onCopySnippet = {
                        copyToClipboard(context, "Gradle APK", "./gradlew assembleDebug", strings.gateCopiedToast)
                    }
                )
            }
        }

        item(key = "compat_card") {
            AnimatedGlassEntrance(delayMillis = 250) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = strings.compatTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x88063829)
                        ) {
                            Text(
                                text = strings.compatSupportedBody,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x884F1020)
                        ) {
                            Text(
                                text = strings.compatUnsupportedBody,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Normal,
                                color = Color.White,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    stepLabel: String,
    title: String,
    icon: ImageVector,
    body: String,
    copyLabel: String,
    codeSnippet: String? = null,
    onCopySnippet: (() -> Unit)? = null,
    actionLabel: String? = null,
    actionTestTag: String? = null,
    onAction: (() -> Unit)? = null
) {
    LiquidGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = stepLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = FrostCyanBright,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.86f)
            )

            if (codeSnippet != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xB8040C16)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = codeSnippet,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        if (onCopySnippet != null) {
                            FilledTonalButton(
                                onClick = onCopySnippet,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = copyLabel,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = copyLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }

            if (actionLabel != null && onAction != null) {
                FilledTonalButton(
                    onClick = onAction,
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { mod ->
                            if (actionTestTag != null) mod.testTag(actionTestTag) else mod
                        },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = actionLabel,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, label: String, text: String, toastMessage: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
}
