package com.example.ui.screens

import android.text.format.Formatter
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.CpuCoreSnapshot
import com.example.data.RamSnapshot
import com.example.data.StorageSnapshot
import com.example.data.SystemMonitorSnapshot
import com.example.model.AppLanguage
import com.example.ui.components.AnimatedGlassEntrance
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.FrostCyanBright
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@Composable
fun SystemMonitorScreen(
    snapshot: SystemMonitorSnapshot?,
    isLoading: Boolean,
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onReload: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var isLiveEnabled by rememberSaveable { mutableStateOf(false) }
    var isScreenResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isScreenResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isScreenResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Load once automatically when Monitor screen opens (never runs in background when closed)
    LaunchedEffect(Unit) {
        onReload()
    }

    // Real-time loop ONLY runs while user explicitly enabled Live AND screen is active/resumed
    LaunchedEffect(isLiveEnabled, isScreenResumed) {
        if (isLiveEnabled && isScreenResumed) {
            while (true) {
                delay(1500L)
                onReload()
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header + On-Demand Controls
        item(key = "monitor_header") {
            AnimatedGlassEntrance(delayMillis = 0) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp),
                    shape = RoundedCornerShape(22.dp),
                    enableShimmer = isLiveEnabled
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = strings.monitorTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    text = strings.monitorSubtitle,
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

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = onReload,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("monitor_reload_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                )
                            ) {
                                if (isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = strings.monitorReloadBtn,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = strings.monitorReloadBtn,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            FilterChip(
                                selected = isLiveEnabled,
                                onClick = { isLiveEnabled = !isLiveEnabled },
                                modifier = Modifier.testTag("monitor_live_toggle"),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Sensors,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = strings.monitorLiveToggle,
                                        fontWeight = if (isLiveEnabled) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    selectedContainerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.85f),
                                    labelColor = Color.White,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.10f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.BatterySaver,
                                    contentDescription = null,
                                    tint = Color(0xFF34D399),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = strings.monitorIdleNote,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (snapshot != null) {
            // RAM + Storage Overview
            item(key = "ram_storage_cards") {
                AnimatedGlassEntrance(delayMillis = 70) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                    ) {
                        val isWide = maxWidth >= 560.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RamCard(
                                    ram = snapshot.ram,
                                    strings = strings,
                                    formatSize = { Formatter.formatShortFileSize(context, it) },
                                    modifier = Modifier.weight(1f)
                                )
                                StorageCard(
                                    storage = snapshot.storage,
                                    strings = strings,
                                    formatSize = { Formatter.formatShortFileSize(context, it) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RamCard(
                                    ram = snapshot.ram,
                                    strings = strings,
                                    formatSize = { Formatter.formatShortFileSize(context, it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                StorageCard(
                                    storage = snapshot.storage,
                                    strings = strings,
                                    formatSize = { Formatter.formatShortFileSize(context, it) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Per-Core CPU Grid Card
            item(key = "cpu_per_core_card") {
                AnimatedGlassEntrance(delayMillis = 140) {
                    CpuPerCoreCard(
                        cores = snapshot.cpuCores,
                        totalCpuLoadPercent = snapshot.totalCpuLoadPercent,
                        strings = strings,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 720.dp)
                    )
                }
            }
        } else if (isLoading) {
            item(key = "monitor_loading") {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 42.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun RamCard(
    ram: RamSnapshot,
    strings: AppStrings,
    formatSize: (Long) -> String,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = ram.usedFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "ramProgress"
    )
    val percent = (animatedFraction * 100f).roundToInt()

    MetricCardShell(
        title = strings.monitorRamTitle,
        icon = Icons.Filled.Memory,
        accentColor = FrostCyanBright,
        percentLabel = "$percent%",
        progress = animatedFraction,
        usedText = "${strings.monitorUsedLabel}: ${formatSize(ram.usedBytes)}",
        freeText = "${strings.monitorFreeLabel}: ${formatSize(ram.availableBytes)}",
        totalText = "${strings.monitorTotalLabel}: ${formatSize(ram.totalBytes)}",
        modifier = modifier
    )
}

@Composable
private fun StorageCard(
    storage: StorageSnapshot,
    strings: AppStrings,
    formatSize: (Long) -> String,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = storage.usedFraction,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
        label = "storageProgress"
    )
    val percent = (animatedFraction * 100f).roundToInt()

    MetricCardShell(
        title = strings.monitorStorageTitle,
        icon = Icons.Filled.Storage,
        accentColor = Color(0xFF34D399),
        percentLabel = "$percent%",
        progress = animatedFraction,
        usedText = "${strings.monitorUsedLabel}: ${formatSize(storage.usedBytes)}",
        freeText = "${strings.monitorFreeLabel}: ${formatSize(storage.availableBytes)}",
        totalText = "${strings.monitorTotalLabel}: ${formatSize(storage.totalBytes)}",
        modifier = modifier
    )
}

@Composable
private fun MetricCardShell(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    percentLabel: String,
    progress: Float,
    usedText: String,
    freeText: String,
    totalText: String,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        borderAccent = accentColor.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor.copy(alpha = 0.28f)
                ) {
                    Text(
                        text = percentLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = Color.White.copy(alpha = 0.16f),
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = usedText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Text(
                    text = freeText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.84f)
                )
            }

            Text(
                text = totalText,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun CpuPerCoreCard(
    cores: List<CpuCoreSnapshot>,
    totalCpuLoadPercent: Float?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        borderAccent = FrostCyanBright.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(FrostCyanBright.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = strings.monitorCpuTitle,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "${strings.monitorCpuTitle} (${cores.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                if (totalCpuLoadPercent != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = FrostCyanBright.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = "${totalCpuLoadPercent.roundToInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 560.dp -> 4
                    else -> 2
                }
                val rows = cores.chunked(columns)

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowCores ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowCores.forEach { core ->
                                CpuCoreTile(
                                    core = core,
                                    strings = strings,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowCores.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CpuCoreTile(
    core: CpuCoreSnapshot,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val targetProgress = when {
        !core.isOnline -> 0f
        core.loadPercent != null -> (core.loadPercent / 100f).coerceIn(0.04f, 1f)
        else -> core.freqRatio
    }
    val animatedProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "coreProgress_${core.coreIndex}"
    )

    val freqText = when {
        !core.isOnline -> strings.monitorOfflineLabel
        core.currentFreqKhz != null -> {
            val mhz = core.currentFreqKhz / 1000L
            if (mhz >= 1000L) {
                val ghz = mhz / 1000.0
                String.format("%.2f GHz", ghz)
            } else {
                "$mhz MHz"
            }
        }
        else -> "Online"
    }

    val maxFreqText = core.maxFreqKhz?.let { maxKhz ->
        val maxMhz = maxKhz / 1000L
        if (maxMhz >= 1000L) String.format("/ %.2f GHz", maxMhz / 1000.0) else "/ $maxMhz MHz"
    }.orEmpty()

    val badgeText = when {
        !core.isOnline -> strings.monitorOfflineLabel
        core.loadPercent != null -> "${core.loadPercent.roundToInt()}%"
        core.maxFreqKhz != null && core.currentFreqKhz != null -> "${(core.freqRatio * 100f).roundToInt()}%"
        else -> "ON"
    }

    val barColor = when {
        !core.isOnline -> Color.White.copy(alpha = 0.25f)
        targetProgress >= 0.80f -> Color(0xFFFB7185)
        targetProgress >= 0.50f -> Color(0xFFFBBF24)
        else -> FrostCyanBright
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White.copy(alpha = 0.10f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.monitorCoreLabel(core.coreIndex),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = barColor,
                trackColor = Color.White.copy(alpha = 0.15f),
                strokeCap = StrokeCap.Round
            )

            Text(
                text = freqText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (maxFreqText.isNotEmpty() && core.isOnline) {
                Text(
                    text = maxFreqText,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
