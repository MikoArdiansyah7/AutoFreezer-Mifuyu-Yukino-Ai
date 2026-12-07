package com.example.shizuku

import android.content.Context
import com.example.data.AutoFreezeStateHolder
import com.example.model.ExecutionMode
import com.example.model.ShizukuStatus

class PrivilegeExecutor private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val shizukuHelper = ShizukuHelper.getInstance(appContext)

    suspend fun freezePackage(packageName: String): Result<Unit> {
        return when (AutoFreezeStateHolder.executionMode.value) {
            ExecutionMode.SHIZUKU -> shizukuHelper.freezePackage(packageName)
            ExecutionMode.ROOT -> {
                if (!RootShellHelper.checkRootAvailable()) {
                    Result.failure(IllegalStateException("Root access unavailable"))
                } else {
                    RootShellHelper.setPackageEnabled(packageName, false)
                }
            }
        }
    }

    suspend fun unfreezePackage(packageName: String): Result<Unit> {
        return when (AutoFreezeStateHolder.executionMode.value) {
            ExecutionMode.SHIZUKU -> shizukuHelper.unfreezePackage(packageName)
            ExecutionMode.ROOT -> {
                if (!RootShellHelper.checkRootAvailable()) {
                    Result.failure(IllegalStateException("Root access unavailable"))
                } else {
                    RootShellHelper.setPackageEnabled(packageName, true)
                }
            }
        }
    }

    fun isShizukuReady(): Boolean = shizukuHelper.refreshStatus() == ShizukuStatus.READY

    companion object {
        @Volatile
        private var instance: PrivilegeExecutor? = null

        fun getInstance(context: Context): PrivilegeExecutor {
            return instance ?: synchronized(this) {
                instance ?: PrivilegeExecutor(context).also { instance = it }
            }
        }
    }
}
