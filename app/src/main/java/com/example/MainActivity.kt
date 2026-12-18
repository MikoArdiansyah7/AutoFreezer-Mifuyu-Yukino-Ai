package com.example

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.AutoFreezerViewModel
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassWallpaperBackground
import com.example.ui.i18n.AppStrings
import com.example.ui.screens.FreezerScreen
import com.example.ui.screens.GuideScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SystemMonitorScreen
import com.example.ui.theme.AutoFreezerTheme

sealed class AutoFreezerRoute(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Freezer : AutoFreezerRoute(
        route = "freezer",
        selectedIcon = Icons.Filled.AcUnit,
        unselectedIcon = Icons.Outlined.AcUnit
    )

    data object Monitor : AutoFreezerRoute(
        route = "monitor",
        selectedIcon = Icons.Filled.Memory,
        unselectedIcon = Icons.Outlined.Memory
    )

    data object Settings : AutoFreezerRoute(
        route = "settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    data object Guide : AutoFreezerRoute(
        route = "guide",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook
    )

    data object Profile : AutoFreezerRoute(
        route = "profile",
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.Person
    )

    fun label(strings: AppStrings): String = when (this) {
        Freezer -> strings.navFreezer
        Monitor -> strings.navMonitor
        Settings -> strings.navSettings
        Guide -> strings.navGuide
        Profile -> strings.navProfile
    }
}

private val TOP_LEVEL_ROUTES = listOf(
    AutoFreezerRoute.Freezer,
    AutoFreezerRoute.Monitor,
    AutoFreezerRoute.Settings,
    AutoFreezerRoute.Guide,
    AutoFreezerRoute.Profile
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enableHighRefreshRate()
        setContent {
            AutoFreezerTheme {
                AutoFreezerApp()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        enableHighRefreshRate()
    }

    private fun enableHighRefreshRate() {
        try {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display ?: @Suppress("DEPRECATION") windowManager.defaultDisplay
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val activeMode = currentDisplay.mode ?: return
            val bestMode = currentDisplay.supportedModes
                ?.filter {
                    it.physicalWidth == activeMode.physicalWidth &&
                        it.physicalHeight == activeMode.physicalHeight
                }
                ?.maxByOrNull { it.refreshRate }
                ?: activeMode

            val params = window.attributes
            if (params.preferredDisplayModeId != bestMode.modeId) {
                params.preferredDisplayModeId = bestMode.modeId
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    params.preferredRefreshRate = bestMode.refreshRate
                }
                window.attributes = params
            }
        } catch (_: Exception) {
            // Keep default display refresh rate if device/emulator restricts mode changes
        }
    }
}

@Composable
fun AutoFreezerApp(
    viewModel: AutoFreezerViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monitorSnapshot by viewModel.monitorSnapshot.collectAsStateWithLifecycle()
    val isMonitorLoading by viewModel.isMonitorLoading.collectAsStateWithLifecycle()
    val errorLogs by viewModel.errorLogs.collectAsStateWithLifecycle()
    val strings = remember(uiState.language) { AppStrings.forLanguage(uiState.language) }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val currentRoute = currentDestination?.route ?: AutoFreezerRoute.Freezer.route
    val snackbarHostState = remember { SnackbarHostState() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshAll()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navigateTo: (AutoFreezerRoute) -> Unit = { dest ->
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isLockedGateVisible = !uiState.isPrivilegeUnlocked && currentRoute == AutoFreezerRoute.Freezer.route

    LiquidGlassWallpaperBackground(isLockedBlur = isLockedGateVisible) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(bottom = if (useNavRail) 12.dp else 88.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = Color(0xEE081726),
                            contentColor = Color.White,
                            shape = RoundedCornerShape(16.dp)
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = Color(0x9007121E)
                            ) {
                                TOP_LEVEL_ROUTES.forEach { item ->
                                    val selected = currentDestination?.hierarchy?.any {
                                        it.route == item.route
                                    } == true
                                    val icon = if (item == AutoFreezerRoute.Freezer && !uiState.isPrivilegeUnlocked) {
                                        Icons.Filled.Lock
                                    } else if (selected) {
                                        item.selectedIcon
                                    } else {
                                        item.unselectedIcon
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { navigateTo(item) },
                                        modifier = Modifier.testTag("nav_rail_${item.route}"),
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = Color.White,
                                            unselectedIconColor = Color.White.copy(alpha = 0.72f),
                                            unselectedTextColor = Color.White.copy(alpha = 0.72f),
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                        ),
                                        icon = {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = item.label(strings)
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label(strings),
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        NavHost(
                            navController = navController,
                            startDestination = AutoFreezerRoute.Freezer.route,
                            modifier = Modifier.weight(1f),
                            enterTransition = {
                                fadeIn(animationSpec = tween(240)) +
                                    slideInVertically(animationSpec = tween(260)) { it / 16 }
                            },
                            exitTransition = {
                                fadeOut(animationSpec = tween(160))
                            },
                            popEnterTransition = {
                                fadeIn(animationSpec = tween(240)) +
                                    slideInVertically(animationSpec = tween(260)) { it / 16 }
                            },
                            popExitTransition = {
                                fadeOut(animationSpec = tween(160))
                            }
                        ) {
                            composable(AutoFreezerRoute.Freezer.route) {
                                FreezerScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onRefresh = viewModel::refreshAll,
                                    onOpenShizuku = viewModel::openShizukuApp,
                                    onRequestShizukuPermission = viewModel::requestShizukuPermission,
                                    onOpenDeveloperSettings = viewModel::openDeveloperSettings,
                                    onTryRootMode = viewModel::trySwitchToRootMode,
                                    onOpenGuide = { navigateTo(AutoFreezerRoute.Guide) },
                                    onOpenSettings = { navigateTo(AutoFreezerRoute.Settings) },
                                    onAccessibilityAction = viewModel::openAccessibilitySettings,
                                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                                    onFilterSelect = viewModel::onFilterSelected,
                                    onAppCardClick = viewModel::onAppCardClick,
                                    onToggleFreeze = viewModel::toggleFreeze,
                                    onTogglePin = viewModel::togglePin,
                                    onFreezeMonitoredNow = viewModel::freezeMonitoredNow,
                                    onFreezeAll = viewModel::freezeAll
                                )
                            }

                            composable(AutoFreezerRoute.Monitor.route) {
                                SystemMonitorScreen(
                                    snapshot = monitorSnapshot,
                                    isLoading = isMonitorLoading,
                                    language = uiState.language,
                                    strings = strings,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onReload = viewModel::reloadSystemMonitor
                                )
                            }

                            composable(AutoFreezerRoute.Settings.route) {
                                SettingsScreen(
                                    uiState = uiState,
                                    strings = strings,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onSwitchToShizuku = viewModel::switchToShizukuMode,
                                    onTryRootMode = viewModel::trySwitchToRootMode,
                                    onSelectDelay = viewModel::setDelayOption,
                                    onToggleFreezeOnScreenOff = viewModel::setFreezeOnScreenOff,
                                    onUnfreezeAll = viewModel::unfreezeAll,
                                    onGetExportText = viewModel::getPinnedOrFrozenExportText,
                                    onImportPinnedPackages = viewModel::importPinnedPackages
                                )
                            }

                            composable(AutoFreezerRoute.Guide.route) {
                                GuideScreen(
                                    language = uiState.language,
                                    strings = strings,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onOpenShizuku = viewModel::openShizukuApp,
                                    onOpenAccessibility = viewModel::openAccessibilitySettings
                                )
                            }

                            composable(AutoFreezerRoute.Profile.route) {
                                ProfileScreen(
                                    language = uiState.language,
                                    strings = strings,
                                    errorLogs = errorLogs,
                                    onSelectLanguage = viewModel::setLanguage,
                                    onClearErrorLogs = viewModel::clearErrorLogs,
                                    onBuildErrorReport = viewModel::buildErrorReportText
                                )
                            }
                        }
                    }

                    if (!useNavRail) {
                        LiquidGlassFloatingNavBar(
                            currentDestination = currentDestination,
                            isPrivilegeUnlocked = uiState.isPrivilegeUnlocked,
                            strings = strings,
                            onNavigate = navigateTo,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 10.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassFloatingNavBar(
    currentDestination: androidx.navigation.NavDestination?,
    isPrivilegeUnlocked: Boolean,
    strings: AppStrings,
    onNavigate: (AutoFreezerRoute) -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 460.dp),
        shape = RoundedCornerShape(28.dp),
        enableShimmer = true
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TOP_LEVEL_ROUTES.forEach { item ->
                val selected = currentDestination?.hierarchy?.any {
                    it.route == item.route
                } == true
                val icon = if (item == AutoFreezerRoute.Freezer && !isPrivilegeUnlocked) {
                    Icons.Filled.Lock
                } else if (selected) {
                    item.selectedIcon
                } else {
                    item.unselectedIcon
                }

                val pillBg = if (selected) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.78f)
                } else {
                    Color.Transparent
                }
                val contentColor = if (selected) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.74f)
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillBg)
                        .clickable { onNavigate(item) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("nav_${item.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.label(strings),
                        tint = contentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = item.label(strings),
                        style = MaterialTheme.typography.labelMedium,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
