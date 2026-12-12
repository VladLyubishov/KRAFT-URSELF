package com.vladlyubishov.kraft.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.vladlyubishov.kraft.MainActivity
import com.vladlyubishov.kraft.R

object WorkoutNotificationHelper {

    const val CHANNEL_ID = "workout_timer"
    const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Таймер тренировки",
            NotificationManager.IMPORTANCE_LOW
        )
        context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
    }

    fun buildNotification(context: Context, elapsedText: String, workoutId: Long): Notification {
        val requestCode = workoutId.hashCode()
        val contentIntent = PendingIntent.getActivity(
            context,
            requestCode,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(WorkoutTimerService.EXTRA_WORKOUT_ID, workoutId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val finishServiceIntent = Intent(context, WorkoutTimerService::class.java)
            .setAction(WorkoutTimerService.ACTION_FINISH)
            .putExtra(WorkoutTimerService.EXTRA_WORKOUT_ID, workoutId)
        val finishIntent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // The timer is a foreground service. Declaring that explicitly lets the system
            // apply the foreground-service rules instead of background-service limits.
            PendingIntent.getForegroundService(
                context,
                requestCode,
                finishServiceIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        } else {
            PendingIntent.getService(
                context,
                requestCode,
                finishServiceIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
        }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Тренировка идёт")
            .setContentText(elapsedText)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFFFF9F1C.toInt())
            .setOngoing(true)
            .setContentIntent(contentIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Завершить", finishIntent)
            .build()
    }
}
