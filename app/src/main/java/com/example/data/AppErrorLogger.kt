package com.example.data

import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import com.example.BuildConfig
import com.example.model.ExecutionMode
import com.example.model.ShizukuStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

@Immutable
data class ErrorLogEntry(
    val id: Long,
    val timestampMillis: Long,
    val formattedTime: String,
    val tag: String,
    val message: String,
    val stackTrace: String? = null
)

object AppErrorLogger {
    private const val LOG_FILE_NAME = "autofreezer_error_logs.json"
    private const val MAX_ENTRIES = 100
    private const val MAX_STACK_TRACE_CHARS = 1800

    private val lock = Any()
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val idCounter = AtomicLong(System.currentTimeMillis())

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var initialized = false

    @Volatile
    private var crashHandlerInstalled = false

    private val _logs = MutableStateFlow<List<ErrorLogEntry>>(emptyList())
    val logs: StateFlow<List<ErrorLogEntry>> = _logs.asStateFlow()

    fun init(context: Context) {
        val ctx = context.applicationContext
        appContext = ctx
        if (!initialized) {
            synchronized(lock) {
                if (!initialized) {
                    initialized = true
                    loadFromDiskLocked(ctx)
                }
            }
        }
        installCrashHandler()
    }

    private fun installCrashHandler() {
        if (crashHandlerInstalled) return
        synchronized(lock) {
            if (crashHandlerInstalled) return
            crashHandlerInstalled = true
            val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    recordSync(
                        tag = "CRASH/${thread.name}",
                        message = throwable.message?.ifBlank { null }
                            ?: throwable::class.java.simpleName,
                        throwable = throwable
                    )
                } catch (_: Throwable) {
                } finally {
                    previousHandler?.uncaughtException(thread, throwable)
                }
            }
        }
    }

    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        val entry = createEntry(tag, message, throwable)
        synchronized(lock) {
            val updated = (listOf(entry) + _logs.value).take(MAX_ENTRIES)
            _logs.value = updated
            val ctx = appContext
            if (ctx != null) {
                ioScope.launch {
                    synchronized(lock) {
                        saveToDiskLocked(ctx, _logs.value)
                    }
                }
            }
        }
    }

    private fun recordSync(tag: String, message: String, throwable: Throwable?) {
        val entry = createEntry(tag, message, throwable)
        synchronized(lock) {
            val updated = (listOf(entry) + _logs.value).take(MAX_ENTRIES)
            _logs.value = updated
            appContext?.let { saveToDiskLocked(it, updated) }
        }
    }

    fun clearLogs() {
        synchronized(lock) {
            _logs.value = emptyList()
            val ctx = appContext
            if (ctx != null) {
                ioScope.launch {
                    synchronized(lock) {
                        try {
                            File(ctx.filesDir, LOG_FILE_NAME).delete()
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        }
    }

    fun buildReportText(
        executionMode: ExecutionMode,
        shizukuStatus: ShizukuStatus,
        isRootAvailable: Boolean,
        isAccessibilityEnabled: Boolean,
        maxCharsForEmail: Int? = null
    ): String {
        val currentLogs = _logs.value
        val nowStr = formatTimestamp(System.currentTimeMillis())
        val header = buildString {
            appendLine("=== AutoFreezer Diagnostic & Error Log ===")
            appendLine("App: AutoFreezer Mifuyu Yukino Ai Service v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Package: ${BuildConfig.APPLICATION_ID}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})")
            appendLine("Android: ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
            appendLine("Backend: ${executionMode.name} | Shizuku: ${shizukuStatus.name} | Root: $isRootAvailable | Accessibility: $isAccessibilityEnabled")
            appendLine("Generated: $nowStr")
            appendLine()
            appendLine("--- Error Logs (${currentLogs.size}) ---")
        }

        if (currentLogs.isEmpty()) {
            return "$header(No errors recorded / Belum ada error tercatat)\n"
        }

        val builder = StringBuilder(header)
        for (entry in currentLogs) {
            val block = buildString {
                appendLine("[${entry.formattedTime}] [${entry.tag}] ${entry.message}")
                if (!entry.stackTrace.isNullOrBlank()) {
                    appendLine(entry.stackTrace)
                }
                appendLine()
            }
            if (maxCharsForEmail != null && builder.length + block.length > maxCharsForEmail) {
                builder.appendLine("... (older logs truncated to fit email limit)")
                break
            }
            builder.append(block)
        }
        return builder.toString()
    }

    private fun createEntry(tag: String, message: String, throwable: Throwable?): ErrorLogEntry {
        val now = System.currentTimeMillis()
        val stack = throwable?.let { t ->
            val sw = StringWriter()
            t.printStackTrace(PrintWriter(sw))
            sw.toString().trim().take(MAX_STACK_TRACE_CHARS)
        }
        return ErrorLogEntry(
            id = idCounter.incrementAndGet(),
            timestampMillis = now,
            formattedTime = formatTimestamp(now),
            tag = tag,
            message = message.ifBlank { throwable?.javaClass?.simpleName ?: "Unknown error" },
            stackTrace = stack
        )
    }

    private fun formatTimestamp(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))
    }

    private fun loadFromDiskLocked(context: Context) {
        try {
            val file = File(context.filesDir, LOG_FILE_NAME)
            if (!file.exists()) return
            val raw = file.readText()
            if (raw.isBlank()) return
            val array = JSONArray(raw)
            val parsed = ArrayList<ErrorLogEntry>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val ts = obj.optLong("ts", 0L)
                parsed.add(
                    ErrorLogEntry(
                        id = obj.optLong("id", idCounter.incrementAndGet()),
                        timestampMillis = ts,
                        formattedTime = obj.optString("time", formatTimestamp(ts)),
                        tag = obj.optString("tag", "App"),
                        message = obj.optString("msg", "Error"),
                        stackTrace = obj.optString("trace", "").takeIf { it.isNotBlank() }
                    )
                )
            }
            _logs.value = parsed.take(MAX_ENTRIES)
        } catch (_: Exception) {
        }
    }

    private fun saveToDiskLocked(context: Context, entries: List<ErrorLogEntry>) {
        try {
            val array = JSONArray()
            entries.forEach { entry ->
                val obj = JSONObject().apply {
                    put("id", entry.id)
                    put("ts", entry.timestampMillis)
                    put("time", entry.formattedTime)
                    put("tag", entry.tag)
                    put("msg", entry.message)
                    if (!entry.stackTrace.isNullOrBlank()) {
                        put("trace", entry.stackTrace)
                    }
                }
                array.put(obj)
            }
            File(context.filesDir, LOG_FILE_NAME).writeText(array.toString())
        } catch (_: Exception) {
        }
    }
}
