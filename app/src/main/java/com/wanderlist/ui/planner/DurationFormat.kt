package com.wanderlist.ui.planner

import kotlin.math.roundToLong

/** Czas przejazdu, np. „45 min”, „1 h 05 min”, „3 h”. Poniżej minuty pokazujemy „1 min”. */
fun formatDuration(seconds: Double): String {
    val totalMinutes = (seconds / 60).roundToLong().coerceAtLeast(1)
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0L -> "$minutes min"
        minutes == 0L -> "$hours h"
        else -> "$hours h %02d min".format(minutes)
    }
}
