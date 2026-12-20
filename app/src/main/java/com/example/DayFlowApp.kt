package com.example

import android.app.Application
import com.example.data.local.DayFlowDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.DayFlowRepository
import com.example.messaging.LocalNotificationHelper

class DayFlowApp : Application() {
    val database: DayFlowDatabase by lazy { DayFlowDatabase.getInstance(this) }
    val preferencesRepository: UserPreferencesRepository by lazy { UserPreferencesRepository(this) }
    val repository: DayFlowRepository by lazy {
        DayFlowRepository(
            context = this,
            dao = database.dayFlowDao(),
            preferences = preferencesRepository
        )
    }

    override fun onCreate() {
        super.onCreate()
        LocalNotificationHelper.ensureChannel(this)
    }
}
