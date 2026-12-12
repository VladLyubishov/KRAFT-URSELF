package com.vladlyubishov.kraft

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.vladlyubishov.kraft.service.WorkoutTimerService
import com.vladlyubishov.kraft.ui.navigation.KraftNavGraph
import com.vladlyubishov.kraft.ui.theme.KraftTheme
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val requestNotificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    private val notificationWorkoutId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        if (savedInstanceState == null) {
            readWorkoutFromIntent(intent)
        }

        val serviceLocator = (application as KraftApp).serviceLocator

        setContent {
            val pendingWorkoutId by notificationWorkoutId.collectAsState()
            KraftTheme {
                KraftNavGraph(
                    serviceLocator = serviceLocator,
                    modifier = Modifier.fillMaxSize(),
                    notificationWorkoutId = pendingWorkoutId,
                    onNotificationHandled = { notificationWorkoutId.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readWorkoutFromIntent(intent)
    }

    private fun readWorkoutFromIntent(intent: Intent?) {
        val id = intent?.getLongExtra(WorkoutTimerService.EXTRA_WORKOUT_ID, -1L) ?: -1L
        intent?.removeExtra(WorkoutTimerService.EXTRA_WORKOUT_ID)
        notificationWorkoutId.value = id.takeIf { it > 0 }
    }
}
