package com.example.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

enum class AppLanguage(val code: String, val shortLabel: String, val fullLabel: String) {
    INDONESIAN("id", "ID", "Bahasa Indonesia"),
    ENGLISH("en", "EN", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: INDONESIAN
    }
}

enum class ExecutionMode {
    SHIZUKU,
    ROOT;

    companion object {
        fun fromName(name: String?): ExecutionMode =
            entries.firstOrNull { it.name == name } ?: SHIZUKU
    }
}

enum class AppFilter {
    ALL,
    FROZEN,
    ACTIVE,
    PINNED
}

enum class AutoFreezeDelayOption(val seconds: Int) {
    IMMEDIATE(0),
    THREE_SECONDS(3),
    FIVE_SECONDS(5),
    SCREEN_OFF_ONLY(-1);

    companion object {
        fun fromSeconds(seconds: Int): AutoFreezeDelayOption =
            entries.firstOrNull { it.seconds == seconds } ?: THREE_SECONDS
    }
}

enum class ShizukuStatus {
    NOT_INSTALLED,
    NOT_RUNNING,
    PERMISSION_REQUIRED,
    READY
}

@Immutable
data class ManagedAppInfo(
    val packageName: String,
    val appName: String,
    val versionName: String,
    val isFrozen: Boolean,
    val isPinnedToFreezer: Boolean,
    val iconBitmap: ImageBitmap?
)
