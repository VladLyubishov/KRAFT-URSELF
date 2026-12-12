package com.vladlyubishov.kraft.domain.usecase

import java.util.Locale

object WorkoutTimeFormatter {

    fun format(elapsedMs: Long): String {
        // A clock adjustment or a malformed imported session must not render "-1:-1".
        val totalSeconds = (elapsedMs / 1000).coerceAtLeast(0L)
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
        }
    }
}
