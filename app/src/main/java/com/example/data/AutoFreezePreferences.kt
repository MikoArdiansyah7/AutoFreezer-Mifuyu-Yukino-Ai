package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppLanguage
import com.example.model.ExecutionMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private val Context.autoFreezeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "autofreezer_preferences"
)

object AutoFreezeStateHolder {
    private val KEY_DELAY_SECONDS = intPreferencesKey("auto_freeze_delay_seconds")
    private val KEY_FREEZE_ON_SCREEN_OFF = booleanPreferencesKey("freeze_on_screen_off")
    private val KEY_PINNED_PACKAGES = stringSetPreferencesKey("pinned_freezer_packages")
    private val KEY_MONITORED_PACKAGE = stringPreferencesKey("current_monitored_package")
    private val KEY_LANGUAGE = stringPreferencesKey("app_language")
    private val KEY_EXECUTION_MODE = stringPreferencesKey("execution_mode")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var initialized = false
    private val loadedDeferred = CompletableDeferred<Unit>()

    private val _delaySeconds = MutableStateFlow(3)
    val delaySeconds: StateFlow<Int> = _delaySeconds.asStateFlow()

    private val _freezeOnScreenOff = MutableStateFlow(true)
    val freezeOnScreenOff: StateFlow<Boolean> = _freezeOnScreenOff.asStateFlow()

    private val _pinnedPackages = MutableStateFlow<Set<String>>(emptySet())
    val pinnedPackages: StateFlow<Set<String>> = _pinnedPackages.asStateFlow()

    private val _currentMonitoredPackage = MutableStateFlow<String?>(null)
    val currentMonitoredPackage: StateFlow<String?> = _currentMonitoredPackage.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.INDONESIAN)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _executionMode = MutableStateFlow(ExecutionMode.SHIZUKU)
    val executionMode: StateFlow<ExecutionMode> = _executionMode.asStateFlow()

    private val _packageRefreshEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val packageRefreshEvents: SharedFlow<Unit> = _packageRefreshEvents.asSharedFlow()

    fun init(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            initialized = true
            val appContext = context.applicationContext
            scope.launch {
                try {
                    val prefs = appContext.autoFreezeDataStore.data.first()
                    _delaySeconds.value = prefs[KEY_DELAY_SECONDS] ?: 3
                    _freezeOnScreenOff.value = prefs[KEY_FREEZE_ON_SCREEN_OFF] ?: true
                    _pinnedPackages.value = prefs[KEY_PINNED_PACKAGES] ?: emptySet()
                    _currentMonitoredPackage.value = prefs[KEY_MONITORED_PACKAGE]?.takeIf { it.isNotBlank() }
                    _language.value = AppLanguage.fromCode(prefs[KEY_LANGUAGE])
                    _executionMode.value = ExecutionMode.fromName(prefs[KEY_EXECUTION_MODE])
                } finally {
                    loadedDeferred.complete(Unit)
                }
            }
        }
    }

    suspend fun awaitLoaded(context: Context) {
        init(context)
        loadedDeferred.await()
    }

    fun setDelaySeconds(context: Context, seconds: Int) {
        _delaySeconds.value = seconds
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_DELAY_SECONDS] = seconds
            }
        }
    }

    fun setFreezeOnScreenOff(context: Context, enabled: Boolean) {
        _freezeOnScreenOff.value = enabled
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_FREEZE_ON_SCREEN_OFF] = enabled
            }
        }
    }

    fun setLanguage(context: Context, language: AppLanguage) {
        _language.value = language
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_LANGUAGE] = language.code
            }
        }
    }

    fun setExecutionMode(context: Context, mode: ExecutionMode) {
        _executionMode.value = mode
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_EXECUTION_MODE] = mode.name
            }
        }
    }

    fun togglePinnedPackage(context: Context, packageName: String) {
        val current = _pinnedPackages.value.toMutableSet()
        if (!current.add(packageName)) {
            current.remove(packageName)
        }
        _pinnedPackages.value = current
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_PINNED_PACKAGES] = current
            }
        }
    }

    fun addPinnedPackages(context: Context, packages: Set<String>) {
        if (packages.isEmpty()) return
        val current = _pinnedPackages.value.toMutableSet()
        current.addAll(packages)
        _pinnedPackages.value = current
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                prefs[KEY_PINNED_PACKAGES] = current
            }
        }
    }

    fun setMonitoredPackage(context: Context, packageName: String?) {
        _currentMonitoredPackage.value = packageName
        val appContext = context.applicationContext
        scope.launch {
            appContext.autoFreezeDataStore.edit { prefs ->
                if (packageName.isNullOrBlank()) {
                    prefs.remove(KEY_MONITORED_PACKAGE)
                } else {
                    prefs[KEY_MONITORED_PACKAGE] = packageName
                }
            }
        }
    }

    fun notifyPackagesChanged() {
        _packageRefreshEvents.tryEmit(Unit)
    }
}
