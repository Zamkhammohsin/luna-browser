package io.zam.luna.data.settings

enum class WallpaperSchedule(val label: String, val intervalMs: Long) {
    MANUAL("Manual", 0L),
    HOURLY("Hourly", 3_600_000L),
    DAILY("Daily", 86_400_000L),
    WEEKLY("Weekly", 604_800_000L)
}
