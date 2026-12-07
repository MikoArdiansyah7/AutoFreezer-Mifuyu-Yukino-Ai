package com.example.shizuku

import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

class ShellUserService : IShellUserService.Stub() {

    @Volatile
    private var lastErrorMessage: String = ""

    override fun destroy() {
        exitProcess(0)
    }

    override fun setPackageEnabled(packageName: String?, enabled: Boolean): Int {
        if (packageName.isNullOrBlank() || !PACKAGE_NAME_REGEX.matches(packageName)) {
            lastErrorMessage = "Package name tidak valid: $packageName"
            return -1
        }

        return try {
            val command = if (enabled) {
                listOf("pm", "enable", packageName)
            } else {
                listOf("pm", "disable-user", "--user", "0", packageName)
            }

            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()

            val output = BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                reader.readText().trim()
            }

            val exitCode = process.waitFor()
            if (exitCode != 0) {
                lastErrorMessage = output.ifBlank { "Perintah pm gagal dengan kode $exitCode" }
            } else {
                lastErrorMessage = ""
            }
            exitCode
        } catch (e: Exception) {
            lastErrorMessage = e.message ?: "Gagal menjalankan perintah pm melalui Shizuku"
            -1
        }
    }

    override fun getLastError(): String = lastErrorMessage

    companion object {
        private val PACKAGE_NAME_REGEX = Regex("^[a-zA-Z0-9_.]+$")
    }
}
