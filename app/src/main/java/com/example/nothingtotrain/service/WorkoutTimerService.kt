package com.example.nothingtotrain.service

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.example.nothingtotrain.NothingToTrainApp
import com.example.nothingtotrain.domain.model.WorkoutStatus
import com.example.nothingtotrain.domain.usecase.WorkoutTimeFormatter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Keeps the workout visible via a foreground notification while the app is backgrounded.
 * Owns no timer state of its own: it just mirrors [com.example.nothingtotrain.data.repository.WorkoutRepository.observeElapsedMs],
 * the same source of truth the UI reads from, and stops itself once the workout finishes.
 */
class WorkoutTimerService : Service() {

    private var scope: CoroutineScope? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val workoutId = intent?.getLongExtra(EXTRA_WORKOUT_ID, -1L) ?: -1L
        if (workoutId == -1L) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_FINISH) {
            startForeground(
                WorkoutNotificationHelper.NOTIFICATION_ID,
                WorkoutNotificationHelper.buildNotification(this, "00:00", workoutId)
            )
            finishWorkoutFromNotification(workoutId)
            return START_NOT_STICKY
        }

        startForeground(
            WorkoutNotificationHelper.NOTIFICATION_ID,
            WorkoutNotificationHelper.buildNotification(this, "00:00", workoutId)
        )
        observe(workoutId)
        // There is no safe way to restore a foreground service without its workout id after
        // a process death; restarting it with a null intent would only leak a notification.
        return START_NOT_STICKY
    }

    private fun observe(workoutId: Long) {
        scope?.cancel()
        val repository = (application as NothingToTrainApp).serviceLocator.workoutRepository
        val newScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
        scope = newScope
        newScope.launch {
            combine(
                repository.observeWorkout(workoutId),
                repository.observeElapsedMs(workoutId)
            ) { workout, elapsedMs -> workout to elapsedMs }
                .collectLatest { (workout, elapsedMs) ->
                    if (workout == null || workout.status == WorkoutStatus.FINISHED) {
                        stopSelf()
                        return@collectLatest
                    }
                    val notification = WorkoutNotificationHelper.buildNotification(
                        this@WorkoutTimerService,
                        WorkoutTimeFormatter.format(elapsedMs),
                        workoutId
                    )
                    getSystemService(NotificationManager::class.java)
                        ?.notify(WorkoutNotificationHelper.NOTIFICATION_ID, notification)
                }
        }
    }

    private fun finishWorkoutFromNotification(workoutId: Long) {
        val repository = (application as NothingToTrainApp).serviceLocator.workoutRepository
        CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
            try {
                repository.finishWorkout(workoutId)
            } finally {
                stopSelf()
            }
        }
    }

    override fun onDestroy() {
        scope?.cancel()
        scope = null
        super.onDestroy()
    }

    companion object {
        const val EXTRA_WORKOUT_ID = "workout_id"
        const val ACTION_FINISH = "com.example.nothingtotrain.action.FINISH_WORKOUT"

        fun start(context: Context, workoutId: Long) {
            val intent = Intent(context, WorkoutTimerService::class.java)
                .putExtra(EXTRA_WORKOUT_ID, workoutId)
            // Context.startForegroundService (API 26) would crash on Android 7.x, which the
            // app still supports. ContextCompat falls back to startService there.
            ContextCompat.startForegroundService(context, intent)
        }
    }
}
