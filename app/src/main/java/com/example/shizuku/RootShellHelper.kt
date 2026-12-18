package com.example.shizuku

import com.example.data.AppErrorLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.util.concurrent.TimeUnit

object RootShellHelper {
    private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9_.]+$")
    private val SU_CANDIDATES = listOf(
        "su",
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/debug_ramdisk/su",
        "/su/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su"
    )

    @Volatile
    private var workingSuPath: String? = null

    suspend fun checkRootAvailable(): Boolean = withContext(Dispatchers.IO) {
        val orderedCandidates = buildList {
            workingSuPath?.let { add(it) }
            addAll(SU_CANDIDATES)
        }.distinct()

        for (suBin in orderedCandidates) {
            try {
                if (suBin != "su" && !File(suBin).exists()) continue
                val process = ProcessBuilder(suBin, "-c", "id")
                    .redirectErrorStream(true)
                    .start()
                val finished = process.waitFor(4, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    continue
                }
                val output = BufferedReader(InputStreamReader(process.inputStream)).use {
                    it.readText()
                }
                if (process.exitValue() == 0 && output.contains("uid=0")) {
                    workingSuPath = suBin
                    return@withContext true
                }
            } catch (_: Exception) {
            }
        }
        workingSuPath = null
        false
    }

    suspend fun setPackageEnabled(packageName: String, enabled: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (!PACKAGE_NAME_REGEX.matches(packageName)) {
                val msg = "Invalid package: $packageName"
                AppErrorLogger.logError("RootShell", msg)
                return@withContext Result.failure(IllegalArgumentException(msg))
            }
            val suBin = workingSuPath ?: run {
                if (!checkRootAvailable()) {
                    val msg = "Root access unavailable"
                    AppErrorLogger.logError("RootShell", msg)
                    return@withContext Result.failure(IllegalStateException(msg))
                }
                workingSuPath ?: "su"
            }

            try {
                val cmd = if (enabled) {
                    "pm enable $packageName"
                } else {
                    "pm disable-user --user 0 $packageName"
                }
                val process = ProcessBuilder(suBin, "-c", cmd)
                    .redirectErrorStream(true)
                    .start()
                val finished = process.waitFor(10, TimeUnit.SECONDS)
                if (!finished) {
                    process.destroyForcibly()
                    val msg = "Root command timed out: $cmd"
                    AppErrorLogger.logError("RootShell", msg)
                    return@withContext Result.failure(IllegalStateException("Root command timed out"))
                }
                val output = BufferedReader(InputStreamReader(process.inputStream)).use {
                    it.readText().trim()
                }
                val exitCode = process.exitValue()
                if (exitCode == 0) {
                    Result.success(Unit)
                } else {
                    val msg = output.ifBlank { "Root command failed ($exitCode)" }
                    AppErrorLogger.logError("RootShell", "$cmd -> $msg")
                    Result.failure(IllegalStateException(msg))
                }
            } catch (e: Exception) {
                AppErrorLogger.logError("RootShell", "Exception running root pm for $packageName", e)
                Result.failure(e)
            }
        }
}
