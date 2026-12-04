package com.cal.app

import android.app.Application
import com.cal.app.data.CalendarRepository
import com.cal.app.data.remote.GoogleAuthManager
import com.cal.app.util.ReminderScheduler

class CalendarApp : Application() {
    lateinit var repository: CalendarRepository
        private set
    lateinit var authManager: GoogleAuthManager
        private set

    override fun onCreate() {
        super.onCreate()
        ReminderScheduler.ensureChannel(this)
        repository = CalendarRepository.create(this)
        authManager = GoogleAuthManager(this)
    }
}
