package com.nimbus.browser.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object Formatters {

    fun timeOfDay(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestamp))

    fun shortDate(timestamp: Long): String =
        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(timestamp))

    /** "Today", "Yesterday" or a localized date. */
    fun dayBucket(timestamp: Long): String {
        val now = Calendar.getInstance()
        val then = Calendar.getInstance().apply { timeInMillis = timestamp }
        val sameYear = now.get(Calendar.YEAR) == then.get(Calendar.YEAR)
        val pattern = if (sameYear) "EEEE, d MMMM" else "d MMMM yyyy"
        val label = SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))

        val today = Calendar.getInstance()
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return when {
            isSameDay(now, then) -> "Today"
            isSameDay(yesterday, then) -> "Yesterday"
            else -> label
        }
    }

    private fun isSameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

    fun clock(): String =
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

    fun today(): String =
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())

    fun fileSize(bytes: Long): String {
        if (bytes <= 0L) return ""
        val kb = bytes / 1024.0
        if (kb < 1024) return String.format(Locale.getDefault(), "%.0f KB", kb)
        val mb = kb / 1024.0
        if (mb < 1024) return String.format(Locale.getDefault(), "%.1f MB", mb)
        return String.format(Locale.getDefault(), "%.1f GB", mb / 1024.0)
    }
}
