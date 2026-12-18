package com.example.shizuku

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import com.example.BuildConfig
import com.example.data.AppErrorLogger
import com.example.model.ShizukuStatus
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku

class ShizukuHelper private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val bindMutex = Mutex()

    private val _shizukuStatus = MutableStateFlow(ShizukuStatus.NOT_INSTALLED)
    val shizukuStatus: StateFlow<ShizukuStatus> = _shizukuStatus.asStateFlow()

    @Volatile
    private var shellService: IShellUserService? = null

    @Volatile
    private var pendingServiceDeferred: CompletableDeferred<IShellUserService?>? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(appContext.packageName, ShellUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("autofreezer_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(1)
    }

    private val userServiceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val bound = if (service != null && service.pingBinder()) {
                IShellUserService.Stub.asInterface(service)
            } else {
                null
            }
            shellService = bound
            pendingServiceDeferred?.complete(bound)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshStatus()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        refreshStatus()
    }

    private val permissionResultListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == SHIZUKU_PERMISSION_REQUEST_CODE) {
                refreshStatus()
                if (grantResult == PackageManager.PERMISSION_GRANTED) {
                    bindUserServiceAsync()
                }
            }
        }

    init {
        Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionResultListener)
        refreshStatus()
    }

    fun refreshStatus(): ShizukuStatus {
        val status = computeStatus()
        _shizukuStatus.value = status
        return status
    }

    private fun computeStatus(): ShizukuStatus {
        val binderAlive = try {
            Shizuku.pingBinder()
        } catch (_: Throwable) {
            false
        }

        if (binderAlive) {
            val granted = try {
                if (Shizuku.isPreV11()) {
                    false
                } else {
                    Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
                }
            } catch (_: Throwable) {
                false
            }
            return if (granted) ShizukuStatus.READY else ShizukuStatus.PERMISSION_REQUIRED
        }

        return if (findInstalledShizukuPackage() != null) {
            ShizukuStatus.NOT_RUNNING
        } else {
            ShizukuStatus.NOT_INSTALLED
        }
    }

    fun findInstalledShizukuPackage(): String? {
        val pm = appContext.packageManager
        for (pkg in KNOWN_SHIZUKU_PACKAGES) {
            try {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
                } else {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                }
                return pkg
            } catch (_: PackageManager.NameNotFoundException) {
            }
        }
        // Fallback: detect any Shizuku fork (e.g., Shizuku Next custom package IDs)
        return try {
            val apps = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
            apps.firstOrNull { appInfo ->
                val pkg = appInfo.packageName
                pkg != appContext.packageName &&
                    pkg.contains("shizuku", ignoreCase = true)
            }?.packageName
        } catch (_: Exception) {
            null
        }
    }

    fun isShizukuInstalled(): Boolean = findInstalledShizukuPackage() != null

    fun requestPermission() {
        try {
            if (Shizuku.pingBinder() && !Shizuku.isPreV11()) {
                if (Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED) {
                    Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
                }
            }
        } catch (t: Throwable) {
            AppErrorLogger.logError("ShizukuPerm", "Gagal meminta izin Shizuku", t)
            refreshStatus()
        }
    }

    fun openShizukuApp(): Boolean {
        val pm = appContext.packageManager
        val detectedPkg = findInstalledShizukuPackage()
        val candidates = if (detectedPkg != null) {
            listOf(detectedPkg) + KNOWN_SHIZUKU_PACKAGES
        } else {
            KNOWN_SHIZUKU_PACKAGES
        }
        for (pkg in candidates.distinct()) {
            val launchIntent = pm.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(launchIntent)
                return true
            }
        }
        return false
    }

    private fun bindUserServiceAsync() {
        try {
            Shizuku.bindUserService(userServiceArgs, userServiceConnection)
        } catch (t: Throwable) {
            AppErrorLogger.logError("ShizukuBind", "Gagal bindUserServiceAsync", t)
            shellService = null
        }
    }

    private suspend fun ensureServiceConnected(): IShellUserService? {
        val existing = shellService
        if (existing != null && existing.asBinder().pingBinder()) {
            return existing
        }

        if (refreshStatus() != ShizukuStatus.READY) {
            return null
        }

        return bindMutex.withLock {
            val rechecked = shellService
            if (rechecked != null && rechecked.asBinder().pingBinder()) {
                return@withLock rechecked
            }

            val deferred = CompletableDeferred<IShellUserService?>()
            pendingServiceDeferred = deferred
            withContext(Dispatchers.Main) {
                try {
                    Shizuku.bindUserService(userServiceArgs, userServiceConnection)
                } catch (t: Throwable) {
                    AppErrorLogger.logError("ShizukuBind", "Gagal bind Shizuku UserService", t)
                    deferred.complete(null)
                }
            }
            val result = withTimeoutOrNull(4500L) { deferred.await() }
            if (pendingServiceDeferred === deferred) {
                pendingServiceDeferred = null
            }
            if (result == null) {
                AppErrorLogger.logError("ShizukuBind", "Timeout menghubungkan Shizuku UserService (4.5s)")
            }
            result
        }
    }

    suspend fun freezePackage(packageName: String): Result<Unit> = setPackageEnabled(packageName, false)

    suspend fun unfreezePackage(packageName: String): Result<Unit> = setPackageEnabled(packageName, true)

    private suspend fun setPackageEnabled(packageName: String, enabled: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            val status = refreshStatus()
            if (status != ShizukuStatus.READY) {
                val message = when (status) {
                    ShizukuStatus.NOT_INSTALLED -> "Shizuku / Shizuku Next belum terpasang di perangkat."
                    ShizukuStatus.NOT_RUNNING -> "Layanan Shizuku / Shizuku Next belum berjalan."
                    ShizukuStatus.PERMISSION_REQUIRED -> "Izin Shizuku / Shizuku Next belum diberikan."
                    ShizukuStatus.READY -> ""
                }
                AppErrorLogger.logError("Shizuku", "setPackageEnabled($packageName, $enabled) ditolak: $message")
                return@withContext Result.failure(IllegalStateException(message))
            }

            val service = ensureServiceConnected()
                ?: return@withContext Result.failure(
                    IllegalStateException("Gagal menghubungkan Shizuku UserService.")
                )

            try {
                val exitCode = service.setPackageEnabled(packageName, enabled)
                if (exitCode == 0) {
                    Result.success(Unit)
                } else {
                    val err = service.lastError?.takeIf { it.isNotBlank() }
                        ?: "Perintah Shizuku gagal (exitCode=$exitCode)"
                    AppErrorLogger.logError("ShizukuExec", "pm($packageName, enabled=$enabled) gagal: $err")
                    Result.failure(IllegalStateException(err))
                }
            } catch (e: Exception) {
                shellService = null
                AppErrorLogger.logError("ShizukuExec", "Exception saat pm($packageName, enabled=$enabled)", e)
                Result.failure(e)
            }
        }

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        val KNOWN_SHIZUKU_PACKAGES = listOf(
            "moe.shizuku.privileged.api",
            "moe.shizuku",
            "moe.shizuku.privileged.api.next",
            "io.github.vvb2060.shizuku",
            "rikka.sui"
        )
        private const val SHIZUKU_PERMISSION_REQUEST_CODE = 2001

        @Volatile
        private var instance: ShizukuHelper? = null

        fun getInstance(context: Context): ShizukuHelper {
            return instance ?: synchronized(this) {
                instance ?: ShizukuHelper(context).also { instance = it }
            }
        }
    }
}
