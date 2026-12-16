package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppFilter
import com.example.model.AppLanguage
import com.example.model.ExecutionMode
import com.example.model.ManagedAppInfo
import com.example.ui.AutoFreezerUiState
import com.example.ui.components.ActivationGateScreen
import com.example.ui.components.AppListItem
import com.example.ui.components.LanguageTogglePill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassPill
import com.example.ui.components.MonitoredAppBanner
import com.example.ui.components.PermissionStatusSection
import com.example.ui.i18n.AppStrings
import com.example.ui.theme.FrostCyanBright

@Composable
fun FreezerScreen(
    uiState: AutoFreezerUiState,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRefresh: () -> Unit,
    onOpenShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onOpenDeveloperSettings: () -> Unit,
    onTryRootMode: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onAccessibilityAction: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onFilterSelect: (AppFilter) -> Unit,
    onAppCardClick: (ManagedAppInfo) -> Unit,
    onToggleFreeze: (ManagedAppInfo) -> Unit,
    onTogglePin: (String) -> Unit,
    onFreezeMonitoredNow: () -> Unit,
    onFreezeAll: (onlyPinned: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (!uiState.isPrivilegeUnlocked) {
        ActivationGateScreen(
            shizukuStatus = uiState.shizukuStatus,
            isCheckingRoot = uiState.isCheckingRoot,
            language = uiState.language,
            strings = strings,
            onSelectLanguage = onSelectLanguage,
            onOpenShizuku = onOpenShizuku,
            onRequestShizukuPermission = onRequestShizukuPermission,
            onOpenDeveloperSettings = onOpenDeveloperSettings,
            onRecheckStatus = onRefresh,
            onTryRootMode = onTryRootMode,
            onOpenGuide = onOpenGuide,
            modifier = modifier.padding(bottom = 86.dp)
        )
        return
    }

    var showFreezeAllDialog by remember { mutableStateOf(false) }

    val activePinnedCount = remember(uiState.allApps) {
        uiState.allApps.count { it.isPinnedToFreezer && !it.isFrozen }
    }

    val listState = rememberLazyListState()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 14.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header", contentType = "header") {
                FreezerTopHeader(
                    frozenCount = uiState.frozenCount,
                    activeCount = uiState.activeCount,
                    language = uiState.language,
                    strings = strings,
                    onSelectLanguage = onSelectLanguage,
                    onRefresh = onRefresh
                )
            }

            item(key = "permissions", contentType = "permissions") {
                PermissionStatusSection(
                    executionMode = uiState.executionMode,
                    shizukuStatus = uiState.shizukuStatus,
                    isRootAvailable = uiState.isRootAvailable,
                    isAccessibilityEnabled = uiState.isAccessibilityEnabled,
                    strings = strings,
                    onPrivilegeAction = {
                        if (uiState.executionMode == ExecutionMode.ROOT) {
                            onOpenSettings()
                        } else {
                            onOpenShizuku()
                        }
                    },
                    onAccessibilityAction = onAccessibilityAction
                )
            }

            item(key = "monitored_banner", contentType = "monitored_banner") {
                MonitoredAppBanner(
                    appName = uiState.currentMonitoredAppName,
                    packageName = uiState.currentMonitoredPackage,
                    delayOption = uiState.delayOption,
                    strings = strings,
                    onFreezeNow = onFreezeMonitoredNow
                )
            }

            item(key = "search_and_filters", contentType = "search_and_filters") {
                LiquidGlassCard(shape = RoundedCornerShape(22.dp)) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("search_apps_input"),
                                placeholder = {
                                    Text(
                                        text = strings.searchPlaceholder,
                                        color = Color.White.copy(alpha = 0.70f)
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = strings.searchPlaceholder,
                                        tint = Color.White
                                    )
                                },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(
                                            onClick = { onSearchQueryChange("") },
                                            modifier = Modifier.testTag("clear_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Clear,
                                                contentDescription = strings.clearSearchDesc,
                                                tint = Color.White
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    cursorColor = Color.White,
                                    focusedContainerColor = Color.White.copy(alpha = 0.14f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.08f),
                                    focusedBorderColor = FrostCyanBright,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.28f)
                                )
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppFilter.entries.forEach { filter ->
                                        val count = when (filter) {
                                            AppFilter.ALL -> uiState.allApps.size
                                            AppFilter.FROZEN -> uiState.frozenCount
                                            AppFilter.ACTIVE -> uiState.activeCount
                                            AppFilter.PINNED -> uiState.pinnedCount
                                        }
                                        val selected = uiState.selectedFilter == filter
                                        FilterChip(
                                            selected = selected,
                                            onClick = { onFilterSelect(filter) },
                                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                                            label = {
                                                Text(
                                                    text = "${strings.filterLabel(filter)} ($count)",
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    color = Color.White
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                containerColor = Color.White.copy(alpha = 0.12f),
                                                labelColor = Color.White,
                                                selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.88f),
                                                selectedLabelColor = Color.White
                                            )
                                        )
                                    }
                                }

                                Button(
                                    onClick = { showFreezeAllDialog = true },
                                    enabled = !uiState.isBatchFreezing && uiState.activeCount > 0,
                                    modifier = Modifier.testTag("freeze_all_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    )
                                ) {
                                    if (uiState.isBatchFreezing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = Color.White
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = uiState.batchProgressText ?: strings.processing,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.AcUnit,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.freezeAll,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

            if (uiState.isLoading) {
                item(key = "loading", contentType = "loading") {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 42.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = Color.White)
                            Text(
                                text = strings.scanningApps,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            } else if (uiState.filteredApps.isEmpty()) {
                item(key = "empty", contentType = "empty") {
                    EmptyAppsState(
                        filter = uiState.selectedFilter,
                        hasSearchQuery = uiState.searchQuery.isNotBlank(),
                        strings = strings
                    )
                }
            } else {
                items(
                    items = uiState.filteredApps,
                    key = { it.packageName },
                    contentType = { "app_item" }
                ) { app ->
                    val cardClick = remember(app) { { onAppCardClick(app) } }
                    val toggleFreeze = remember(app) { { onToggleFreeze(app) } }
                    val togglePin = remember(app.packageName) { { onTogglePin(app.packageName) } }
                    AppListItem(
                        app = app,
                        isBusy = uiState.busyPackage == app.packageName || uiState.isBatchFreezing,
                        isMonitored = uiState.currentMonitoredPackage == app.packageName,
                        strings = strings,
                        onCardClick = cardClick,
                        onToggleFreeze = toggleFreeze,
                        onTogglePin = togglePin
                    )
                }
            }
        }
    }

    if (showFreezeAllDialog) {
        AlertDialog(
            onDismissRequest = { showFreezeAllDialog = false },
            containerColor = Color(0xEE081726),
            titleContentColor = Color.White,
            textContentColor = Color.White,
            icon = {
                Icon(
                    imageVector = Icons.Filled.AcUnit,
                    contentDescription = null,
                    tint = FrostCyanBright
                )
            },
            title = {
                Text(
                    text = strings.batchFreezeTitle,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            },
            text = {
                Text(
                    text = if (uiState.isPrivilegeUnlocked) {
                        strings.batchFreezePrompt
                    } else {
                        strings.batchFreezeNotReady
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            },
            confirmButton = {
                if (activePinnedCount > 0) {
                    Button(
                        onClick = {
                            showFreezeAllDialog = false
                            onFreezeAll(true)
                        },
                        modifier = Modifier.testTag("confirm_freeze_pinned_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.batchFreezePinned(activePinnedCount),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            showFreezeAllDialog = false
                            onFreezeAll(false)
                        },
                        modifier = Modifier.testTag("confirm_freeze_all_active_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = strings.batchFreezeAllActive(uiState.activeCount),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (activePinnedCount > 0 && uiState.activeCount > activePinnedCount) {
                        OutlinedButton(
                            onClick = {
                                showFreezeAllDialog = false
                                onFreezeAll(false)
                            },
                            modifier = Modifier.testTag("confirm_freeze_all_secondary_button"),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                        ) {
                            Text(
                                text = strings.batchFreezeAllActive(uiState.activeCount),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                        }
                    }
                    TextButton(
                        onClick = { showFreezeAllDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                    ) {
                        Text(
                            text = strings.cancel,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        )
    }
}

@Composable
private fun FreezerTopHeader(
    frozenCount: Int,
    activeCount: Int,
    language: AppLanguage,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onRefresh: () -> Unit
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        enableShimmer = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_art),
                    contentDescription = strings.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                )

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = strings.appSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeaderCountPill(
                            label = "$frozenCount ${strings.frozenLabel}",
                            containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                        )
                        HeaderCountPill(
                            label = "$activeCount ${strings.activeLabel}",
                            containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                LanguageTogglePill(
                    currentLanguage = language,
                    onSelectLanguage = onSelectLanguage
                )

                LiquidGlassPill(cornerRadius = 14.dp) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("refresh_apps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = strings.refreshDesc,
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderCountPill(
    label: String,
    containerColor: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyAppsState(
    filter: AppFilter,
    hasSearchQuery: Boolean,
    strings: AppStrings
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 42.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AcUnit,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = when {
                    hasSearchQuery -> strings.emptyNotFoundTitle
                    filter == AppFilter.FROZEN -> strings.emptyFrozenTitle
                    filter == AppFilter.PINNED -> strings.emptyPinnedTitle
                    else -> strings.emptyAllTitle
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    hasSearchQuery -> strings.emptyNotFoundBody
                    filter == AppFilter.FROZEN -> strings.emptyFrozenBody
                    filter == AppFilter.PINNED -> strings.emptyPinnedBody
                    else -> strings.emptyAllBody
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Normal,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
