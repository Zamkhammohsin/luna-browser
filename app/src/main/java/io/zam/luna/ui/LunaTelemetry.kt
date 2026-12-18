package io.zam.luna.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Debug
import android.os.Process
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.zam.luna.data.settings.Settings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

data class TelemetrySnapshot(
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val appPssMb: Int = 0,
    val cpuPercent: Int = 0,
    val gpuLabel: String = "Active",
    val downSpeedKbps: Float = 0f,
    val upSpeedKbps: Float = 0f,
    val totalRxMb: Float = 0f,
    val totalTxMb: Float = 0f,
    val batteryPercent: Int = 0,
    val batteryTempC: Float = 0f,
    val isCharging: Boolean = false,
    val totalAppSeconds: Long = 0L
)

object AppUsageTracker {
    private const val PREFS = "luna_telemetry_prefs"
    private const val KEY_TOTAL_SEC = "total_app_seconds"
    private var sessionStartMs: Long = 0L

    fun onForeground() {
        if (sessionStartMs == 0L) sessionStartMs = System.currentTimeMillis()
    }

    fun onBackground(context: Context) {
        if (sessionStartMs == 0L) return
        val deltaSec = ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L)
        sessionStartMs = 0L
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit().putLong(KEY_TOTAL_SEC, sp.getLong(KEY_TOTAL_SEC, 0L) + deltaSec).apply()
    }

    fun totalSecondsNow(context: Context): Long {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val saved = sp.getLong(KEY_TOTAL_SEC, 0L)
        val live = if (sessionStartMs > 0L) ((System.currentTimeMillis() - sessionStartMs) / 1000L).coerceAtLeast(0L) else 0L
        return saved + live
    }
}

@Composable
fun TelemetryHudOverlay(
    visible: Boolean,
    hazeState: HazeState,
    settings: Settings,
    accent: Color,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(TelemetrySnapshot()) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        val uid = Process.myUid()
        var prevRx = TrafficStats.getUidRxBytes(uid).let { if (it < 0L) TrafficStats.getTotalRxBytes() else it }
        var prevTx = TrafficStats.getUidTxBytes(uid).let { if (it < 0L) TrafficStats.getTotalTxBytes() else it }
        val baseRx = prevRx
        val baseTx = prevTx
        var prevCpuTotal = 0L
        var prevCpuIdle = 0L
        var prevTs = System.currentTimeMillis()

        while (true) {
            val next = withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val dtSec = ((now - prevTs) / 1000f).coerceAtLeast(0.5f)
                prevTs = now

                // RAM
                val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                val memInfo = ActivityManager.MemoryInfo()
                am.getMemoryInfo(memInfo)
                val totalGb = memInfo.totalMem / (1024f * 1024f * 1024f)
                val usedGb = (memInfo.totalMem - memInfo.availMem) / (1024f * 1024f * 1024f)
                val dbgInfo = Debug.MemoryInfo()
                Debug.getMemoryInfo(dbgInfo)
                val pssMb = dbgInfo.totalPss / 1024

                // CPU (/proc/stat)
                var cpuPct = snapshot.cpuPercent
                runCatching {
                    val line = File("/proc/stat").bufferedReader().readLine()
                    val parts = line.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
                    if (parts.size >= 4) {
                        val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
                        val total = parts.sum()
                        if (prevCpuTotal > 0L && total > prevCpuTotal) {
                            val dTotal = total - prevCpuTotal
                            val dIdle = idle - prevCpuIdle
                            cpuPct = (((dTotal - dIdle) * 100L) / dTotal).toInt().coerceIn(0, 100)
                        }
                        prevCpuTotal = total
                        prevCpuIdle = idle
                    }
                }

                // GPU (sysfs busy/utilization if readable)
                val gpu = readGpuUtilization()

                // Network
                val curRx = TrafficStats.getUidRxBytes(uid).let { if (it < 0L) TrafficStats.getTotalRxBytes() else it }
                val curTx = TrafficStats.getUidTxBytes(uid).let { if (it < 0L) TrafficStats.getTotalTxBytes() else it }
                val downKbps = ((curRx - prevRx).coerceAtLeast(0L) / 1024f) / dtSec
                val upKbps = ((curTx - prevTx).coerceAtLeast(0L) / 1024f) / dtSec
                prevRx = curRx
                prevTx = curTx

                // Battery
                val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
                val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
                val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
                val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
                val temp = (batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10f
                val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
                val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

                TelemetrySnapshot(
                    ramUsedGb = usedGb,
                    ramTotalGb = totalGb,
                    appPssMb = pssMb,
                    cpuPercent = cpuPct,
                    gpuLabel = gpu,
                    downSpeedKbps = downKbps,
                    upSpeedKbps = upKbps,
                    totalRxMb = (curRx - baseRx).coerceAtLeast(0L) / (1024f * 1024f),
                    totalTxMb = (curTx - baseTx).coerceAtLeast(0L) / (1024f * 1024f),
                    batteryPercent = pct,
                    batteryTempC = temp,
                    isCharging = charging,
                    totalAppSeconds = AppUsageTracker.totalSecondsNow(context)
                )
            }
            snapshot = next
            delay(1000L)
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
                .padding(horizontal = 14.dp, vertical = 56.dp),
            contentAlignment = Alignment.TopEnd
        ) {
            Column(
                modifier = Modifier
                    .widthIn(min = 240.dp, max = 310.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .lunaFrosted(
                        hazeState = hazeState,
                        blurRadius = settings.blurStrength.dp,
                        dimAlpha = (settings.dimStrength + 0.14f).coerceAtMost(0.92f),
                        shape = RoundedCornerShape(22.dp),
                        themeMode = settings.themeMode,
                        amoledMode = settings.amoledMode
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Speed, null, tint = accent, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Luna Telemetry", color = Color.White, style = MaterialTheme.typography.titleSmall)
                }
                HairlineDivider()
                TelemetryRow(
                    icon = Icons.Default.Memory,
                    label = "RAM",
                    value = String.format("%.1f / %.1f GB (App %d MB)", snapshot.ramUsedGb, snapshot.ramTotalGb, snapshot.appPssMb),
                    tint = accent
                )
                TelemetryRow(
                    icon = Icons.Default.Speed,
                    label = "CPU / GPU",
                    value = "CPU ${snapshot.cpuPercent}% • GPU ${snapshot.gpuLabel}",
                    tint = Color(0xFF7DD3FC)
                )
                TelemetryRow(
                    icon = Icons.Default.Wifi,
                    label = "Net Speed",
                    value = "↓ ${formatRate(snapshot.downSpeedKbps)}  ↑ ${formatRate(snapshot.upSpeedKbps)}",
                    tint = Color(0xFF4ADE80)
                )
                TelemetryRow(
                    icon = Icons.Default.Wifi,
                    label = "Net Usage",
                    value = String.format("RX %.1f MB • TX %.1f MB", snapshot.totalRxMb, snapshot.totalTxMb),
                    tint = Color.White.copy(alpha = 0.78f)
                )
                TelemetryRow(
                    icon = Icons.Default.BatteryChargingFull,
                    label = "Battery",
                    value = "${snapshot.batteryPercent}%${if (snapshot.isCharging) " ⚡" else ""} • ${String.format("%.1f°C", snapshot.batteryTempC)}",
                    tint = Color(0xFFFBBF24)
                )
                TelemetryRow(
                    icon = Icons.Default.Timer,
                    label = "App Time",
                    value = formatDuration(snapshot.totalAppSeconds),
                    tint = Color(0xFFC4B5FD)
                )
            }
        }
    }
}

@Composable
private fun TelemetryRow(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(7.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.62f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(64.dp)
        )
        Text(
            value,
            color = Color.White,
            style = MaterialTheme.typography.labelSmall
        )
    }
}

private fun readGpuUtilization(): String {
    val candidates = listOf(
        "/sys/class/kgsl/kgsl-3d0/gpubusy",
        "/sys/devices/platform/1c500000.mali/utilization",
        "/sys/devices/platform/mali/utilization"
    )
    for (path in candidates) {
        val text = runCatching { File(path).readText().trim() }.getOrNull() ?: continue
        val parts = text.split(Regex("\\s+")).mapNotNull { it.toLongOrNull() }
        if (parts.size >= 2 && parts[1] > 0L) {
            val pct = ((parts[0] * 100L) / parts[1]).coerceIn(0L, 100L)
            return "$pct%"
        }
        if (parts.size == 1 && parts[0] in 0..100) {
            return "${parts[0]}%"
        }
    }
    return "120Hz HW"
}

private fun formatRate(kbps: Float): String =
    if (kbps >= 1024f) String.format("%.1f MB/s", kbps / 1024f)
    else String.format("%.0f KB/s", kbps)

private fun formatDuration(totalSec: Long): String {
    val h = totalSec / 3600L
    val m = (totalSec % 3600L) / 60L
    val s = totalSec % 60L
    return if (h > 0L) "${h}h ${m}m ${s}s" else "${m}m ${s}s"
}
