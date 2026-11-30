package org.nexusai.mobile.ui

import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val dayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
private val dayYearFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())

private fun parseInstant(raw: String?): Instant? {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return null
    return runCatching { Instant.parse(value) }.getOrNull()
        ?: runCatching { OffsetDateTime.parse(value).toInstant() }.getOrNull()
        ?: runCatching {
            java.time.LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toInstant()
        }.getOrNull()
}

fun messageTime(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    return timeFormatter.format(instant.atZone(ZoneId.systemDefault()))
}

fun relativeDay(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.year == today.year -> dayFormatter.format(date)
        else -> dayYearFormatter.format(date)
    }
}

fun conversationStamp(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    val date = instant.atZone(ZoneId.systemDefault())
    val today = LocalDate.now()
    return when (date.toLocalDate()) {
        today -> timeFormatter.format(date)
        today.minusDays(1) -> "Yesterday"
        else -> if (date.year == today.year) dayFormatter.format(date) else dayYearFormatter.format(date)
    }
}

fun dayKey(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    return instant.atZone(ZoneId.systemDefault()).toLocalDate().toString()
}

fun dayLabel(key: String): String {
    if (key.isBlank()) return "Earlier"
    val date = runCatching { LocalDate.parse(key) }.getOrNull() ?: return "Earlier"
    val today = LocalDate.now()
    return when {
        date == today -> "Today"
        date == today.minusDays(1) -> "Yesterday"
        date.isAfter(today.minusDays(7)) -> dayFormatter.format(date)
        date.year == today.year -> dayFormatter.format(date)
        else -> dayYearFormatter.format(date)
    }
}

fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    bytes >= 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    bytes >= 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
    bytes > 0 -> "$bytes B"
    else -> ""
}

fun shortModelName(model: String?): String {
    val value = model?.trim().orEmpty()
    if (value.isBlank()) return ""
    return value.substringAfterLast('/').take(28)
}
