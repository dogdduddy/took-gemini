package com.dd.took.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Long.toDisplayDateTime(): String {
    val sdf = if (AppLanguage.isKorean) {
        SimpleDateFormat("M/d(E) HH:mm", Locale.KOREAN)
    } else {
        SimpleDateFormat("EEE, MMM d HH:mm", Locale.ENGLISH)
    }
    return sdf.format(Date(this))
}

fun Long.toDisplayDate(): String {
    val sdf = if (AppLanguage.isKorean) {
        SimpleDateFormat("M월 d일(E)", Locale.KOREAN)
    } else {
        SimpleDateFormat("EEE, MMM d", Locale.ENGLISH)
    }
    return sdf.format(Date(this))
}

fun Long.toDisplayTime(): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.KOREAN)
    return sdf.format(Date(this))
}

fun Long.toRelativeTimeLabel(): String {
    val now = System.currentTimeMillis()
    val diff = this - now
    return when {
        diff < 0 -> tr("지남", "Overdue")
        diff < 60 * 60 * 1000 -> tr("${diff / (60 * 1000)}분 후", "in ${diff / (60 * 1000)} min")
        diff < 24 * 60 * 60 * 1000 -> tr("${diff / (60 * 60 * 1000)}시간 후", "in ${diff / (60 * 60 * 1000)} hr")
        else -> toDisplayDateTime()
    }
}
