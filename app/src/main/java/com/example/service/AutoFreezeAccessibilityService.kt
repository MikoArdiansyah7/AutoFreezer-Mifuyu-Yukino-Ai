package com.example.service

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityWindowInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import com.example.data.AppRepository
import com.example.data.AutoFreezeStateHolder
import com.example.model.AppLanguage
import com.example.shizuku.PrivilegeExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AutoFreezeAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pendingFreezeJob: Job? = null
    private lateinit var appRepository: AppRepository
    private lateinit var privilegeExecutor: PrivilegeExecutor

    private var lastMonitoredPkg: String? = null
    private var monitoredSetElapsedMs: Long = 0L
    private var hasObservedMonitoredInForeground: Boolean = false

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_SCREEN_OFF) return
            val pendingResult = goAsync()
            pendingFreezeJob?.cancel()
            pendingFreezeJob = serviceScope.launch {
                try {
                    AutoFreezeStateHolder.awaitLoaded(applicationContext)
                    val monitoredPkg = AutoFreezeStateHolder.currentMonitoredPackage.value ?: return@launch
                    val delaySeconds = AutoFreezeStateHolder.delaySeconds.value
                    val freezeOnScreenOff = AutoFreezeStateHolder.freezeOnScreenOff.value
                    if (delaySeconds < 0 || freezeOnScreenOff) {
                        performAutoFreeze(monitoredPkg)
                    }
                } finally {
                    pendingResult.finish()
                    pendingFreezeJob = null
                }
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate() {
        super.onCreate()
        AutoFreezeStateHolder.init(applicationContext)
        appRepository = AppRepository(applicationContext)
        privilegeExecutor = PrivilegeExecutor.getInstance(applicationContext)
        registerReceiver(
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF)
        )
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(screenOffReceiver)
        } catch (_: IllegalArgumentException) {
        }
        pendingFreezeJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val eventType = event?.eventType ?: return
        if (eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            eventType != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }

        val monitoredPkg = AutoFreezeStateHolder.currentMonitoredPackage.value ?: run {
            lastMonitoredPkg = null
            hasObservedMonitoredInForeground = false
            pendingFreezeJob?.cancel()
            pendingFreezeJob = null
            return
        }

        if (monitoredPkg != lastMonitoredPkg) {
            lastMonitoredPkg = monitoredPkg
            monitoredSetElapsedMs = SystemClock.elapsedRealtime()
            hasObservedMonitoredInForeground = false
            pendingFreezeJob?.cancel()
            pendingFreezeJob = null
        }

        val eventPkg = event.packageName?.toString()?.takeIf { it.isNotBlank() }
        val isFullScreenEvent = if (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            event.isFullScreen
        } else {
            true
        }

        // Wait up to 3s for cold launch before reacting to transition window events
        if (!hasObservedMonitoredInForeground) {
            if (isMonitoredAppActivelyVisible(monitoredPkg) ||
                (eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && eventPkg == monitoredPkg)
            ) {
                hasObservedMonitoredInForeground = true
                pendingFreezeJob?.cancel()
                pendingFreezeJob = null
                return
            }
            if (SystemClock.elapsedRealtime() - monitoredSetElapsedMs < LAUNCH_GRACE_MS) {
                return
            }
        }

        // Keep app alive if visible in ANY window (fullscreen, split-screen, floating window, behind FPS/chat overlay),
        // or if the user tapped a non-fullscreen floating window / overlay / IME / system dialog
        if (shouldKeepMonitoredAppAlive(monitoredPkg, eventPkg, isFullScreenEvent)) {
            pendingFreezeJob?.cancel()
            pendingFreezeJob = null
            return
        }

        val delaySeconds = AutoFreezeStateHolder.delaySeconds.value
        if (delaySeconds < 0) {
            return
        }

        if (pendingFreezeJob?.isActive == true) {
            return
        }

        pendingFreezeJob = serviceScope.launch {
            AutoFreezeStateHolder.awaitLoaded(applicationContext)
            val actualDelaySeconds = AutoFreezeStateHolder.delaySeconds.value
            if (actualDelaySeconds < 0) {
                pendingFreezeJob = null
                return@launch
            }

            val effectiveDelayMs = if (actualDelaySeconds > 0) actualDelaySeconds * 1000L else IMMEDIATE_DEBOUNCE_MS
            delay(effectiveDelayMs)

            // Re-verify across all visible windows & focused overlays before freezing
            if (shouldKeepMonitoredAppAlive(monitoredPkg, eventPkg = null, isFullScreenEvent = true)) {
                pendingFreezeJob = null
                return@launch
            }

            val stillMonitored = AutoFreezeStateHolder.currentMonitoredPackage.value
            if (stillMonitored == monitoredPkg) {
                performAutoFreeze(monitoredPkg)
            }
            pendingFreezeJob = null
        }
    }

    override fun onInterrupt() {
        pendingFreezeJob?.cancel()
    }

    private fun isMonitoredAppActivelyVisible(targetPackage: String): Boolean {
        val activeWindows = safeGetWindows()
        if (activeWindows.isEmpty()) return false
        return activeWindows.any { extractWindowPackage(it) == targetPackage }
    }

    private fun shouldKeepMonitoredAppAlive(
        monitoredPkg: String,
        eventPkg: String?,
        isFullScreenEvent: Boolean
    ): Boolean {
        if (eventPkg == monitoredPkg) {
            hasObservedMonitoredInForeground = true
            return true
        }

        // Non-fullscreen popups, floating windows (e.g. Floating WA), or FPS overlays never kill the underlying app
        if (!isFullScreenEvent) {
            return true
        }

        if (eventPkg != null && isIgnoredSystemDialogOrOverlay(eventPkg)) {
            return true
        }

        val activeWindows = safeGetWindows()
        // If window inspection is unavailable/empty mid-transition, fail safe and do not freeze
        if (activeWindows.isEmpty()) {
            return true
        }

        // If user is currently interacting with any overlay (FPS overlay, game tools, IME, system overlay), keep app alive
        val focusedWindow = activeWindows.firstOrNull { it.isFocused || it.isActive }
        if (focusedWindow != null && isOverlayOrSystemWindowType(focusedWindow.type)) {
            return true
        }

        if (eventPkg != null) {
            val eventFromOverlayWindow = activeWindows.any { win ->
                isOverlayOrSystemWindowType(win.type) && extractWindowPackage(win) == eventPkg
            }
            if (eventFromOverlayWindow) {
                return true
            }
        }

        val appWindows = activeWindows.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        // Only overlay / system windows on screen right now -> underlying app is still alive
        if (appWindows.isEmpty()) {
            return true
        }

        val appWindowPackages = appWindows.map { extractWindowPackage(it) }

        // If TikTok/monitored app is present in ANY active application window (fullscreen, split-screen, behind floating WA)
        if (monitoredPkg in appWindowPackages) {
            hasObservedMonitoredInForeground = true
            return true
        }

        // If any application window's root package could not be read (e.g. masked behind floating window/video surface), fail safe
        if (appWindowPackages.any { it == null }) {
            return true
        }

        // Require at least one real non-ignored fullscreen/foreground app or launcher to be confirmed on screen
        val hasConfirmedReplacementApp = appWindowPackages.any { pkg ->
            pkg != null && pkg !in IGNORED_DIALOG_PACKAGES
        }
        return !hasConfirmedReplacementApp
    }

    private fun isOverlayOrSystemWindowType(windowType: Int): Boolean {
        return windowType != AccessibilityWindowInfo.TYPE_APPLICATION
    }

    private fun safeGetWindows(): List<AccessibilityWindowInfo> {
        return try {
            windows ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun extractWindowPackage(win: AccessibilityWindowInfo): String? {
        return try {
            val root = win.root
            val name = root?.packageName?.toString()
            @Suppress("DEPRECATION")
            root?.recycle()
            name
        } catch (_: Exception) {
            null
        }
    }

    private fun isIgnoredSystemDialogOrOverlay(packageName: String): Boolean {
        if (packageName in IGNORED_DIALOG_PACKAGES) return true
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        val isKeyboard = imm?.enabledInputMethodList?.any { it.packageName == packageName } == true
        return isKeyboard
    }

    private suspend fun performAutoFreeze(packageName: String) {
        if (appRepository.isWhitelistProtected(packageName)) {
            AutoFreezeStateHolder.setMonitoredPackage(applicationContext, null)
            return
        }
        val result = privilegeExecutor.freezePackage(packageName)
        AutoFreezeStateHolder.setMonitoredPackage(applicationContext, null)
        AutoFreezeStateHolder.notifyPackagesChanged()

        val appLabel = appRepository.getAppLabel(packageName)
        val isEnglish = AutoFreezeStateHolder.language.value == AppLanguage.ENGLISH
        if (result.isSuccess) {
            val text = if (isEnglish) {
                "$appLabel has been frozen again"
            } else {
                "$appLabel telah dibekukan kembali"
            }
            Toast.makeText(applicationContext, text, Toast.LENGTH_SHORT).show()
        } else {
            val errMsg = result.exceptionOrNull()?.message ?: if (isEnglish) {
                "Failed to freeze $appLabel"
            } else {
                "Gagal membekukan $appLabel"
            }
            Toast.makeText(applicationContext, errMsg, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val LAUNCH_GRACE_MS = 3000L
        private const val IMMEDIATE_DEBOUNCE_MS = 300L

        private val IGNORED_DIALOG_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.google.android.gms"
        )

        fun isServiceEnabled(context: Context): Boolean {
            val expectedComponent = ComponentName(context, AutoFreezeAccessibilityService::class.java)
            val enabledServices = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ) ?: return false

            val flat = expectedComponent.flattenToString()
            val shortFlat = expectedComponent.flattenToShortString()
            return enabledServices.split(':').any { entry ->
                entry.equals(flat, ignoreCase = true) || entry.equals(shortFlat, ignoreCase = true)
            }
        }
    }
}
