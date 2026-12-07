package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class CpuCoreSnapshot(
    val coreIndex: Int,
    val isOnline: Boolean,
    val currentFreqKhz: Long?,
    val maxFreqKhz: Long?,
    val minFreqKhz: Long?,
    val loadPercent: Float?
) {
    val freqRatio: Float
        get() {
            if (!isOnline) return 0f
            val cur = currentFreqKhz ?: return 0f
            val max = maxFreqKhz?.takeIf { it > 0L } ?: return 0f
            return (cur.toFloat() / max.toFloat()).coerceIn(0.05f, 1f)
        }
}

data class RamSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long,
    val isLowMemory: Boolean
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class StorageSnapshot(
    val totalBytes: Long,
    val availableBytes: Long,
    val usedBytes: Long
) {
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

data class SystemMonitorSnapshot(
    val ram: RamSnapshot,
    val storage: StorageSnapshot,
    val cpuCores: List<CpuCoreSnapshot>,
    val totalCpuLoadPercent: Float?,
    val timestampMillis: Long
)

class SystemMonitorRepository(context: Context) {

    private val appContext = context.applicationContext
    private var previousProcStat: Map<String, Pair<Long, Long>> = emptyMap()

    suspend fun readSnapshot(): SystemMonitorSnapshot = withContext(Dispatchers.IO) {
        val ram = readRam()
        val storage = readStorage()
        val procStatMap = readProcStat()
        val perCoreLoads = computeLoads(previousProcStat, procStatMap)
        previousProcStat = procStatMap

        val coreCount = detectCoreCount()
        val cores = (0 until coreCount).map { idx ->
            readCpuCore(idx, perCoreLoads["cpu$idx"])
        }

        val overallLoad = perCoreLoads["cpu"] ?: run {
            val validRatios = cores.filter { it.isOnline && it.maxFreqKhz != null && it.currentFreqKhz != null }
            if (validRatios.isNotEmpty()) {
                (validRatios.map { it.freqRatio * 100f }.average()).toFloat()
            } else {
                null
            }
        }

        SystemMonitorSnapshot(
            ram = ram,
            storage = storage,
            cpuCores = cores,
            totalCpuLoadPercent = overallLoad,
            timestampMillis = System.currentTimeMillis()
        )
    }

    private fun readRam(): RamSnapshot {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val total = memInfo.totalMem.coerceAtLeast(1L)
        val avail = memInfo.availMem.coerceIn(0L, total)
        return RamSnapshot(
            totalBytes = total,
            availableBytes = avail,
            usedBytes = (total - avail).coerceAtLeast(0L),
            isLowMemory = memInfo.lowMemory
        )
    }

    private fun readStorage(): StorageSnapshot {
        return try {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.coerceAtLeast(1L)
            val avail = stat.availableBytes.coerceIn(0L, total)
            StorageSnapshot(
                totalBytes = total,
                availableBytes = avail,
                usedBytes = (total - avail).coerceAtLeast(0L)
            )
        } catch (_: Exception) {
            StorageSnapshot(totalBytes = 1L, availableBytes = 0L, usedBytes = 0L)
        }
    }

    private fun detectCoreCount(): Int {
        return try {
            val cpuDir = File("/sys/devices/system/cpu")
            val dirs = cpuDir.listFiles { file ->
                file.isDirectory && CORE_DIR_REGEX.matches(file.name)
            }
            val count = dirs?.size ?: 0
            if (count > 0) count else Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        } catch (_: Exception) {
            Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        }
    }

    private fun readCpuCore(index: Int, procLoadPercent: Float?): CpuCoreSnapshot {
        val base = "/sys/devices/system/cpu/cpu$index"
        val onlineVal = readLongFromFile("$base/online")
        val isOnline = onlineVal == null || onlineVal == 1L

        val curFreq = readLongFromFile("$base/cpufreq/scaling_cur_freq")
            ?: readLongFromFile("$base/cpufreq/cpuinfo_cur_freq")
        val maxFreq = readLongFromFile("$base/cpufreq/cpuinfo_max_freq")
            ?: readLongFromFile("$base/cpufreq/scaling_max_freq")
        val minFreq = readLongFromFile("$base/cpufreq/cpuinfo_min_freq")
            ?: readLongFromFile("$base/cpufreq/scaling_min_freq")

        return CpuCoreSnapshot(
            coreIndex = index,
            isOnline = isOnline,
            currentFreqKhz = curFreq,
            maxFreqKhz = maxFreq,
            minFreqKhz = minFreq,
            loadPercent = procLoadPercent
        )
    }

    private fun readLongFromFile(path: String): Long? {
        return try {
            val file = File(path)
            if (!file.canRead()) return null
            file.readText().trim().toLongOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private fun readProcStat(): Map<String, Pair<Long, Long>> {
        val result = mutableMapOf<String, Pair<Long, Long>>()
        try {
            val file = File("/proc/stat")
            if (!file.canRead()) return result
            file.useLines { lines ->
                lines.forEach { line ->
                    if (line.startsWith("cpu")) {
                        val parts = line.trim().split(WHITESPACE_REGEX)
                        if (parts.size >= 5) {
                            val key = parts[0]
                            val numbers = parts.drop(1).mapNotNull { it.toLongOrNull() }
                            if (numbers.size >= 4) {
                                val idle = numbers[3] + (numbers.getOrNull(4) ?: 0L)
                                val total = numbers.sum()
                                result[key] = total to idle
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        return result
    }

    private fun computeLoads(
        prev: Map<String, Pair<Long, Long>>,
        curr: Map<String, Pair<Long, Long>>
    ): Map<String, Float> {
        if (prev.isEmpty() || curr.isEmpty()) return emptyMap()
        val loads = mutableMapOf<String, Float>()
        curr.forEach { (key, curPair) ->
            val prevPair = prev[key] ?: return@forEach
            val totalDelta = curPair.first - prevPair.first
            val idleDelta = curPair.second - prevPair.second
            if (totalDelta > 0L) {
                val busy = (totalDelta - idleDelta).coerceAtLeast(0L)
                loads[key] = ((busy.toFloat() / totalDelta.toFloat()) * 100f).coerceIn(0f, 100f)
            }
        }
        return loads
    }

    companion object {
        private val CORE_DIR_REGEX = Regex("^cpu\\d+$")
        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
