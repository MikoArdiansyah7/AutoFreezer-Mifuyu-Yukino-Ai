package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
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

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                val monitoredPkg = AutoFreezeStateHolder.currentMonitoredPackage.value ?: return
                val delaySeconds = AutoFreezeStateHolder.delaySeconds.value
                val freezeOnScreenOff = AutoFreezeStateHolder.freezeOnScreenOff.value
                if (delaySeconds < 0 || freezeOnScreenOff) {
                    pendingFreezeJob?.cancel()
                    pendingFreezeJob = serviceScope.launch {
                        performAutoFreeze(monitoredPkg)
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        AutoFreezeStateHolder.init(applicationContext)
        appRepository = AppRepository(applicationContext)
        privilegeExecutor = PrivilegeExecutor.getInstance(applicationContext)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            IntentFilter(Intent.ACTION_SCREEN_OFF),
            ContextCompat.RECEIVER_NOT_EXPORTED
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
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val monitoredPkg = AutoFreezeStateHolder.currentMonitoredPackage.value ?: return
        val foregroundPkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return

        if (foregroundPkg == monitoredPkg) {
            pendingFreezeJob?.cancel()
            pendingFreezeJob = null
            return
        }

        if (isIgnoredSystemDialogOrOverlay(foregroundPkg)) {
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
            if (delaySeconds > 0) {
                delay(delaySeconds * 1000L)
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
