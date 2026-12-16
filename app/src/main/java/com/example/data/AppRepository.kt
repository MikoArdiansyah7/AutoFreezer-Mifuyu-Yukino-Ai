package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.view.inputmethod.InputMethodManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.example.model.ManagedAppInfo
import com.example.shizuku.ShizukuHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class AppRepository(context: Context) {

    private val appContext = context.applicationContext
    private val pm = appContext.packageManager
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()

    fun buildSafetyWhitelist(): Set<String> {
        val whitelist = mutableSetOf<String>()
        whitelist.add(appContext.packageName)
        whitelist.addAll(ShizukuHelper.KNOWN_SHIZUKU_PACKAGES)
        ShizukuHelper.getInstance(appContext).findInstalledShizukuPackage()?.let {
            whitelist.add(it)
        }
        whitelist.addAll(CRITICAL_SYSTEM_PACKAGES)

        // Protect all installed Home Launchers (including default launcher)
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveHome = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        resolveHome?.activityInfo?.packageName?.let { whitelist.add(it) }

        val homeActivities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(homeIntent, PackageManager.MATCH_ALL)
        }
        homeActivities.mapNotNullTo(whitelist) { it.activityInfo?.packageName }

        // Protect enabled keyboard / IME apps so user cannot lock themselves out of typing
        val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
        imm?.enabledInputMethodList?.mapTo(whitelist) { it.packageName }

        return whitelist
    }

    fun isWhitelistProtected(packageName: String): Boolean {
        return packageName in buildSafetyWhitelist()
    }

    suspend fun loadThirdPartyApps(pinnedPackages: Set<String>): List<ManagedAppInfo> =
        withContext(Dispatchers.IO) {
            val whitelist = buildSafetyWhitelist()
            val flags = PackageManager.MATCH_DISABLED_COMPONENTS or PackageManager.MATCH_UNINSTALLED_PACKAGES
            val installedApps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(flags)
            }

            installedApps.mapNotNull { appInfo ->
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (isSystemApp) return@mapNotNull null

                val pkgName = appInfo.packageName
                if (pkgName in whitelist) return@mapNotNull null

                val enabledSetting = try {
                    pm.getApplicationEnabledSetting(pkgName)
                } catch (_: Exception) {
                    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
                }

                val isFrozen = !appInfo.enabled ||
                    enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER ||
                    enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED ||
                    enabledSetting == PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED

                val label = try {
                    pm.getApplicationLabel(appInfo).toString().ifBlank { pkgName }
                } catch (_: Exception) {
                    pkgName
                }

                val versionName = try {
                    val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pm.getPackageInfo(pkgName, PackageManager.PackageInfoFlags.of(flags.toLong()))
                    } else {
                        @Suppress("DEPRECATION")
                        pm.getPackageInfo(pkgName, flags)
                    }
                    pkgInfo.versionName ?: "1.0"
                } catch (_: Exception) {
                    "-"
                }

                val iconBitmap = iconCache[pkgName] ?: try {
                    val bitmap = pm.getApplicationIcon(appInfo)
                        .toBitmap(width = 104, height = 104, config = Bitmap.Config.ARGB_8888)
                    bitmap.prepareToDraw()
                    bitmap.asImageBitmap().also { img ->
                        img.prepareToDraw()
                        iconCache[pkgName] = img
                    }
                } catch (_: Exception) {
                    null
                }

                ManagedAppInfo(
                    packageName = pkgName,
                    appName = label,
                    versionName = versionName,
                    isFrozen = isFrozen,
                    isPinnedToFreezer = pkgName in pinnedPackages,
                    iconBitmap = iconBitmap
                )
            }.sortedWith(
                compareByDescending<ManagedAppInfo> { it.isPinnedToFreezer }
                    .thenBy { it.appName.lowercase() }
            )
        }

    fun getAppLabel(packageName: String): String {
        return try {
            val flags = PackageManager.MATCH_DISABLED_COMPONENTS
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(flags.toLong()))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, flags)
            }
            pm.getApplicationLabel(appInfo).toString().ifBlank { packageName }
        } catch (_: Exception) {
            packageName
        }
    }

    fun launchApp(packageName: String): Boolean {
        val intent = pm.getLaunchIntentForPackage(packageName) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            appContext.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private val CRITICAL_SYSTEM_PACKAGES = setOf(
            "android",
            "com.android.systemui",
            "com.android.settings",
            "com.android.vending",
            "com.google.android.gms",
            "com.google.android.gsf",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.phone",
            "com.android.providers.settings"
        )
    }
}
