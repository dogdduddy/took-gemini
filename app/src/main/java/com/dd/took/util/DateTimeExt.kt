package com.dd.took.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Long.toDisplayDateTime(): String {
    val sdf = SimpleDateFormat("M/d(E) HH:mm", Locale.KOREAN)
    return sdf.format(Date(this))
}

fun Long.toDisplayDate(): String {
    val sdf = SimpleDateFormat("M월 d일(E)", Locale.KOREAN)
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
        diff < 0 -> "지남"
        diff < 60 * 60 * 1000 -> "${diff / (60 * 1000)}분 후"
        diff < 24 * 60 * 60 * 1000 -> "${diff / (60 * 60 * 1000)}시간 후"
        else -> toDisplayDateTime()
    }
}
