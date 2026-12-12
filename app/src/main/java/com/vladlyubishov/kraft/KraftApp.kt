package com.vladlyubishov.kraft

import android.app.Application
import com.vladlyubishov.kraft.service.WorkoutNotificationHelper
import com.vladlyubishov.kraft.util.ServiceLocator

class KraftApp : Application() {

    lateinit var serviceLocator: ServiceLocator
        private set

    override fun onCreate() {
        super.onCreate()
        serviceLocator = ServiceLocator(this)
        WorkoutNotificationHelper.ensureChannel(this)
    }
}
