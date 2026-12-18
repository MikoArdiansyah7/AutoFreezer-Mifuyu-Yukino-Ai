package com.example.ui

import android.app.Application
import android.content.Intent
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppErrorLogger
import com.example.data.AppRepository
import com.example.data.AutoFreezeStateHolder
import com.example.data.ErrorLogEntry
import com.example.data.SystemMonitorRepository
import com.example.data.SystemMonitorSnapshot
import com.example.model.AppFilter
import com.example.model.AppLanguage
import com.example.model.AutoFreezeDelayOption
import com.example.model.ExecutionMode
import com.example.model.ManagedAppInfo
import com.example.model.ShizukuStatus
import com.example.service.AutoFreezeAccessibilityService
import com.example.shizuku.PrivilegeExecutor
import com.example.shizuku.RootShellHelper
import com.example.shizuku.ShizukuHelper
import com.example.ui.i18n.AppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class AutoFreezerUiState(
    val allApps: List<ManagedAppInfo> = emptyList(),
    val filteredApps: List<ManagedAppInfo> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: AppFilter = AppFilter.ALL,
    val shizukuStatus: ShizukuStatus = ShizukuStatus.NOT_INSTALLED,
    val executionMode: ExecutionMode = ExecutionMode.SHIZUKU,
    val isRootAvailable: Boolean = false,
    val isCheckingRoot: Boolean = false,
    val isPrivilegeUnlocked: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val currentMonitoredPackage: String? = null,
    val currentMonitoredAppName: String? = null,
    val delayOption: AutoFreezeDelayOption = AutoFreezeDelayOption.THREE_SECONDS,
    val freezeOnScreenOff: Boolean = true,
    val language: AppLanguage = AppLanguage.INDONESIAN,
    val isLoading: Boolean = true,
    val busyPackage: String? = null,
    val isBatchFreezing: Boolean = false,
    val batchProgressText: String? = null,
    val frozenCount: Int = 0,
    val activeCount: Int = 0,
    val pinnedCount: Int = 0
)

class AutoFreezerViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = AppRepository(appContext)
    private val systemMonitorRepository = SystemMonitorRepository(appContext)
    private val shizukuHelper = ShizukuHelper.getInstance(appContext)
    private val privilegeExecutor = PrivilegeExecutor.getInstance(appContext)

    private val _allApps = MutableStateFlow<List<ManagedAppInfo>>(emptyList())
    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(AppFilter.ALL)
    private val _isAccessibilityEnabled = MutableStateFlow(false)
    private val _isRootAvailable = MutableStateFlow(false)
    private val _isCheckingRoot = MutableStateFlow(false)
    private val _isLoading = MutableStateFlow(true)
    private val _busyPackage = MutableStateFlow<String?>(null)
    private val _isBatchFreezing = MutableStateFlow(false)
    private val _batchProgressText = MutableStateFlow<String?>(null)

    private val _monitorSnapshot = MutableStateFlow<SystemMonitorSnapshot?>(null)
    val monitorSnapshot: StateFlow<SystemMonitorSnapshot?> = _monitorSnapshot.asStateFlow()

    private val _isMonitorLoading = MutableStateFlow(false)
    val isMonitorLoading: StateFlow<Boolean> = _isMonitorLoading.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val errorLogs: StateFlow<List<ErrorLogEntry>> = AppErrorLogger.logs

    private fun currentStrings(): AppStrings =
        AppStrings.forLanguage(AutoFreezeStateHolder.language.value)

    private data class FilterInputs(
        val apps: List<ManagedAppInfo>,
        val query: String,
        val filter: AppFilter,
        val shizuku: ShizukuStatus,
        val accessibility: Boolean
    )

    private data class PreferenceInputs(
        val monitoredPkg: String?,
        val delaySec: Int,
        val screenOff: Boolean,
        val language: AppLanguage,
        val executionMode: ExecutionMode
    )

    private data class RuntimeInputs(
        val loading: Boolean,
        val busyPkg: String?,
        val batchFreezing: Boolean,
        val batchText: String?,
        val rootAvailable: Boolean,
        val checkingRoot: Boolean
    )

    private val filterFlow = combine(
        _allApps,
        _searchQuery,
        _selectedFilter,
        shizukuHelper.shizukuStatus,
        _isAccessibilityEnabled
    ) { apps, query, filter, shizuku, accessibility ->
        FilterInputs(apps, query, filter, shizuku, accessibility)
    }

    private val prefFlow = combine(
        AutoFreezeStateHolder.currentMonitoredPackage,
        AutoFreezeStateHolder.delaySeconds,
        AutoFreezeStateHolder.freezeOnScreenOff,
        AutoFreezeStateHolder.language,
        AutoFreezeStateHolder.executionMode
    ) { monitoredPkg, delaySec, screenOff, language, executionMode ->
        PreferenceInputs(monitoredPkg, delaySec, screenOff, language, executionMode)
    }

    private val runtimeFlow = combine(
        _isLoading,
        _busyPackage,
        _isBatchFreezing,
        _batchProgressText,
        _isRootAvailable
    ) { loading, busyPkg, batchFreezing, batchText, rootAvailable ->
        RuntimeInputs(loading, busyPkg, batchFreezing, batchText, rootAvailable, _isCheckingRoot.value)
    }

    val uiState: StateFlow<AutoFreezerUiState> = combine(
        filterFlow,
        prefFlow,
        runtimeFlow,
        _isCheckingRoot
    ) { f, p, r, checkingRoot ->
        val queryLower = f.query.trim().lowercase()
        val filtered = f.apps.filter { app ->
            val matchesFilter = when (f.filter) {
                AppFilter.ALL -> true
                AppFilter.FROZEN -> app.isFrozen
                AppFilter.ACTIVE -> !app.isFrozen
                AppFilter.PINNED -> app.isPinnedToFreezer
            }
            val matchesQuery = queryLower.isEmpty() ||
                app.appName.lowercase().contains(queryLower) ||
                app.packageName.lowercase().contains(queryLower)
            matchesFilter && matchesQuery
        }

        val monitoredName = p.monitoredPkg?.let { pkg ->
            f.apps.firstOrNull { it.packageName == pkg }?.appName ?: repository.getAppLabel(pkg)
        }

        val unlocked = when (p.executionMode) {
            ExecutionMode.SHIZUKU -> f.shizuku == ShizukuStatus.READY
            ExecutionMode.ROOT -> r.rootAvailable
        }

        AutoFreezerUiState(
            allApps = f.apps,
            filteredApps = filtered,
            searchQuery = f.query,
            selectedFilter = f.filter,
            shizukuStatus = f.shizuku,
            executionMode = p.executionMode,
            isRootAvailable = r.rootAvailable,
            isCheckingRoot = checkingRoot,
            isPrivilegeUnlocked = unlocked,
            isAccessibilityEnabled = f.accessibility,
            currentMonitoredPackage = p.monitoredPkg,
            currentMonitoredAppName = monitoredName,
            delayOption = AutoFreezeDelayOption.fromSeconds(p.delaySec),
            freezeOnScreenOff = p.screenOff,
            language = p.language,
            isLoading = r.loading,
            busyPackage = r.busyPkg,
            isBatchFreezing = r.batchFreezing,
            batchProgressText = r.batchText,
            frozenCount = f.apps.count { it.isFrozen },
            activeCount = f.apps.count { !it.isFrozen },
            pinnedCount = f.apps.count { it.isPinnedToFreezer }
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AutoFreezerUiState()
        )

    init {
        AppErrorLogger.init(appContext)
        AutoFreezeStateHolder.init(appContext)
        refreshAll()

        viewModelScope.launch {
            AutoFreezeStateHolder.pinnedPackages.collect {
                loadApps()
            }
        }
        viewModelScope.launch {
            AutoFreezeStateHolder.packageRefreshEvents.collect {
                loadApps()
            }
        }
        viewModelScope.launch {
            AutoFreezeStateHolder.executionMode.collect { mode ->
                if (mode == ExecutionMode.ROOT) {
                    _isRootAvailable.value = RootShellHelper.checkRootAvailable()
                }
            }
        }
    }

    fun refreshAll() {
        shizukuHelper.refreshStatus()
        _isAccessibilityEnabled.value = AutoFreezeAccessibilityService.isServiceEnabled(appContext)
        viewModelScope.launch {
            if (AutoFreezeStateHolder.executionMode.value == ExecutionMode.ROOT) {
                _isRootAvailable.value = RootShellHelper.checkRootAvailable()
            }
            loadApps()
        }
    }

    private suspend fun loadApps() {
        _isLoading.value = _allApps.value.isEmpty()
        val pinned = AutoFreezeStateHolder.pinnedPackages.value
        _allApps.value = repository.loadThirdPartyApps(pinned)
        _isLoading.value = false
    }

    fun setLanguage(language: AppLanguage) {
        AutoFreezeStateHolder.setLanguage(appContext, language)
    }

    fun toggleLanguage() {
        val next = if (AutoFreezeStateHolder.language.value == AppLanguage.INDONESIAN) {
            AppLanguage.ENGLISH
        } else {
            AppLanguage.INDONESIAN
        }
        AutoFreezeStateHolder.setLanguage(appContext, next)
    }

    fun switchToShizukuMode() {
        AutoFreezeStateHolder.setExecutionMode(appContext, ExecutionMode.SHIZUKU)
        shizukuHelper.refreshStatus()
    }

    fun trySwitchToRootMode() {
        if (_isCheckingRoot.value) return
        viewModelScope.launch {
            _isCheckingRoot.value = true
            val hasRoot = RootShellHelper.checkRootAvailable()
            _isRootAvailable.value = hasRoot
            if (hasRoot) {
                AutoFreezeStateHolder.setExecutionMode(appContext, ExecutionMode.ROOT)
                _messages.tryEmit(currentStrings().msgRootActivated)
            } else {
                _messages.tryEmit(currentStrings().msgRootUnavailable)
            }
            _isCheckingRoot.value = false
        }
    }

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: AppFilter) {
        _selectedFilter.value = filter
    }

    fun requestShizukuPermission() {
        shizukuHelper.requestPermission()
    }

    fun openShizukuApp() {
        if (!shizukuHelper.openShizukuApp()) {
            _messages.tryEmit(currentStrings().msgShizukuNotInstalled)
        }
    }

    fun openDeveloperSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            appContext.startActivity(intent)
        } catch (_: Exception) {
            try {
                appContext.startActivity(
                    Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (_: Exception) {
                _messages.tryEmit(currentStrings().msgDevSettingsUnavailable)
            }
        }
    }

    fun openAccessibilitySettings() {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(intent)
    }

    fun togglePin(packageName: String) {
        AutoFreezeStateHolder.togglePinnedPackage(appContext, packageName)
    }

    fun onAppCardClick(app: ManagedAppInfo) {
        if (_busyPackage.value != null || _isBatchFreezing.value) return
        if (!uiState.value.isPrivilegeUnlocked) {
            _messages.tryEmit(currentStrings().msgPrivilegeRequired)
            return
        }

        if (!app.isFrozen) {
            if (!repository.launchApp(app.packageName)) {
                _messages.tryEmit(currentStrings().msgNoLaunchIntent(app.appName))
            }
            return
        }

        viewModelScope.launch {
            _busyPackage.value = app.packageName
            val result = privilegeExecutor.unfreezePackage(app.packageName)
            if (result.isSuccess) {
                AutoFreezeStateHolder.setMonitoredPackage(appContext, app.packageName)
                loadApps()
                delay(120L)
                val launched = repository.launchApp(app.packageName)
                if (!launched) {
                    AppErrorLogger.logError("Launch", "Gagal meluncurkan ${app.packageName} setelah unfreeze")
                    _messages.tryEmit(currentStrings().msgLaunchFailedAfterUnfreeze(app.appName))
                }
            } else {
                val err = result.exceptionOrNull()
                AppErrorLogger.logError("UnfreezeLaunch", "Gagal unfreeze ${app.packageName}: ${err?.message}", err)
                _messages.tryEmit(
                    err?.message ?: currentStrings().msgActionFailed(app.appName)
                )
            }
            _busyPackage.value = null
        }
    }

    fun toggleFreeze(app: ManagedAppInfo) {
        if (_busyPackage.value != null || _isBatchFreezing.value) return
        if (!uiState.value.isPrivilegeUnlocked) {
            _messages.tryEmit(currentStrings().msgPrivilegeRequired)
            return
        }

        if (repository.isWhitelistProtected(app.packageName)) {
            _messages.tryEmit(currentStrings().msgWhitelistProtected(app.appName))
            return
        }

        viewModelScope.launch {
            _busyPackage.value = app.packageName
            val targetFreeze = !app.isFrozen
            val result = if (targetFreeze) {
                privilegeExecutor.freezePackage(app.packageName)
            } else {
                privilegeExecutor.unfreezePackage(app.packageName)
            }

            if (result.isSuccess) {
                if (targetFreeze && AutoFreezeStateHolder.currentMonitoredPackage.value == app.packageName) {
                    AutoFreezeStateHolder.setMonitoredPackage(appContext, null)
                }
                loadApps()
                val msg = if (targetFreeze) {
                    currentStrings().msgFreezeSuccess(app.appName)
                } else {
                    currentStrings().msgUnfreezeSuccess(app.appName)
                }
                _messages.tryEmit(msg)
            } else {
                val err = result.exceptionOrNull()
                AppErrorLogger.logError(
                    if (targetFreeze) "Freeze" else "Unfreeze",
                    "Gagal mengubah status ${app.packageName}: ${err?.message}",
                    err
                )
                _messages.tryEmit(
                    err?.message ?: currentStrings().msgActionFailed(app.appName)
                )
            }
            _busyPackage.value = null
        }
    }

    fun freezeMonitoredNow() {
        val pkg = AutoFreezeStateHolder.currentMonitoredPackage.value ?: return
        if (!uiState.value.isPrivilegeUnlocked) {
            _messages.tryEmit(currentStrings().msgPrivilegeRequired)
            return
        }

        viewModelScope.launch {
            _busyPackage.value = pkg
            val result = privilegeExecutor.freezePackage(pkg)
            AutoFreezeStateHolder.setMonitoredPackage(appContext, null)
            loadApps()
            val label = repository.getAppLabel(pkg)
            if (result.isSuccess) {
                _messages.tryEmit(currentStrings().msgFreezeSuccess(label))
            } else {
                val err = result.exceptionOrNull()
                AppErrorLogger.logError("FreezeNow", "Gagal freeze manual $pkg: ${err?.message}", err)
                _messages.tryEmit(
                    err?.message ?: currentStrings().msgActionFailed(label)
                )
            }
            _busyPackage.value = null
        }
    }

    fun freezeAll(onlyPinned: Boolean) {
        if (_isBatchFreezing.value) return
        if (!uiState.value.isPrivilegeUnlocked) {
            _messages.tryEmit(currentStrings().msgPrivilegeRequired)
            return
        }

        val targets = _allApps.value.filter { app ->
            !app.isFrozen &&
                !repository.isWhitelistProtected(app.packageName) &&
                (!onlyPinned || app.isPinnedToFreezer)
        }

        if (targets.isEmpty()) {
            val reason = if (onlyPinned) {
                currentStrings().msgNoPinnedToFreeze
            } else {
                currentStrings().msgAllAlreadyFrozen
            }
            _messages.tryEmit(reason)
            return
        }

        viewModelScope.launch {
            _isBatchFreezing.value = true
            var successCount = 0
            targets.forEachIndexed { index, app ->
                _batchProgressText.value = "${index + 1} / ${targets.size}"
                val result = privilegeExecutor.freezePackage(app.packageName)
                if (result.isSuccess) {
                    successCount++
                    if (AutoFreezeStateHolder.currentMonitoredPackage.value == app.packageName) {
                        AutoFreezeStateHolder.setMonitoredPackage(appContext, null)
                    }
                }
            }
            loadApps()
            _isBatchFreezing.value = false
            _batchProgressText.value = null
            _messages.tryEmit(currentStrings().msgBatchResult(successCount, targets.size))
        }
    }

    fun setDelayOption(option: AutoFreezeDelayOption) {
        AutoFreezeStateHolder.setDelaySeconds(appContext, option.seconds)
    }

    fun setFreezeOnScreenOff(enabled: Boolean) {
        AutoFreezeStateHolder.setFreezeOnScreenOff(appContext, enabled)
    }

    fun reloadSystemMonitor() {
        if (_isMonitorLoading.value) return
        viewModelScope.launch {
            _isMonitorLoading.value = true
            try {
                _monitorSnapshot.value = systemMonitorRepository.readSnapshot()
            } catch (e: Exception) {
                AppErrorLogger.logError("SystemMonitor", "Gagal membaca statistik sistem", e)
            } finally {
                _isMonitorLoading.value = false
            }
        }
    }

    fun unfreezeAll() {
        if (_isBatchFreezing.value) return
        if (!uiState.value.isPrivilegeUnlocked) {
            _messages.tryEmit(currentStrings().msgPrivilegeRequired)
            return
        }

        val frozenTargets = _allApps.value.filter { app ->
            app.isFrozen && !repository.isWhitelistProtected(app.packageName)
        }
        if (frozenTargets.isEmpty()) {
            _messages.tryEmit(currentStrings().recoveryUnfreezeResult(0))
            return
        }

        viewModelScope.launch {
            _isBatchFreezing.value = true
            var restored = 0
            frozenTargets.forEachIndexed { index, app ->
                _batchProgressText.value = "${index + 1} / ${frozenTargets.size}"
                val result = privilegeExecutor.unfreezePackage(app.packageName)
                if (result.isSuccess) {
                    restored++
                }
            }
            loadApps()
            _isBatchFreezing.value = false
            _batchProgressText.value = null
            _messages.tryEmit(currentStrings().recoveryUnfreezeResult(restored))
        }
    }

    fun getPinnedOrFrozenExportText(): String {
        val packages = buildSet {
            addAll(AutoFreezeStateHolder.pinnedPackages.value)
            _allApps.value.filter { it.isPinnedToFreezer || it.isFrozen }.forEach {
                add(it.packageName)
            }
        }.sorted()

        if (packages.isEmpty()) {
            _messages.tryEmit(currentStrings().recoveryExportEmpty)
            return ""
        }
        return packages.joinToString(separator = "\n")
    }

    fun importPinnedPackages(rawText: String) {
        val pkgRegex = Regex("[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+")
        val extracted = pkgRegex.findAll(rawText)
            .map { it.value.trim() }
            .filter { pkg -> !repository.isWhitelistProtected(pkg) }
            .toSet()

        if (extracted.isEmpty()) {
            _messages.tryEmit(currentStrings().recoveryImportEmpty)
            return
        }

        AutoFreezeStateHolder.addPinnedPackages(appContext, extracted)
        _messages.tryEmit(currentStrings().recoveryImportSuccess(extracted.size))
    }

    fun clearErrorLogs() {
        AppErrorLogger.clearLogs()
        _messages.tryEmit(currentStrings().errorLogClearedToast)
    }

    fun buildErrorReportText(maxCharsForEmail: Int? = null): String {
        val current = uiState.value
        return AppErrorLogger.buildReportText(
            executionMode = current.executionMode,
            shizukuStatus = current.shizukuStatus,
            isRootAvailable = current.isRootAvailable,
            isAccessibilityEnabled = current.isAccessibilityEnabled,
            maxCharsForEmail = maxCharsForEmail
        )
    }
}
