package org.forumidea.free.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun timeAgo(ms: Long): String {
    if (ms <= 0) return ""
    val diff = System.currentTimeMillis() - ms
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "刚刚"
        diff < hour -> "${diff / minute} 分钟前"
        diff < day -> "${diff / hour} 小时前"
        diff < 30 * day -> "${diff / day} 天前"
        else -> SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date(ms))
    }
}

fun formatDate(ms: Long): String {
    if (ms <= 0) return ""
    return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA).format(Date(ms))
}

fun formatCount(n: Int): String {
    return if (n >= 10000) String.format(Locale.CHINA, "%.1f万", n / 10000.0) else n.toString()
}

/** 自某个时间戳起已经过的天数（当天算第 1 天）。 */
fun daysSince(ms: Long): Int {
    if (ms <= 0) return 0
    val diff = System.currentTimeMillis() - ms
    if (diff <= 0) return 1
    return (diff / 86_400_000L).toInt() + 1
}

fun formatSize(bytes: Long): String {
    return when {
        bytes >= 1024 * 1024 -> String.format(Locale.CHINA, "%.2f MB", bytes / 1048576.0)
        bytes >= 1024 -> String.format(Locale.CHINA, "%.1f KB", bytes / 1024.0)
        else -> "$bytes B"
    }
}

fun formatDuration(ms: Int): String {
    if (ms <= 0) return "0:00"
    val total = ms / 1000
    val m = total / 60
    val s = total % 60
    return "%d:%02d".format(m, s)
}
