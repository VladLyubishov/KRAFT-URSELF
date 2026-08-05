package com.example.nothingtotrain

import android.app.Application
import com.example.nothingtotrain.service.WorkoutNotificationHelper
import com.example.nothingtotrain.util.ServiceLocator

class NothingToTrainApp : Application() {

    lateinit var serviceLocator: ServiceLocator
        private set

    override fun onCreate() {
        super.onCreate()
        serviceLocator = ServiceLocator(this)
        WorkoutNotificationHelper.ensureChannel(this)
    }
}
