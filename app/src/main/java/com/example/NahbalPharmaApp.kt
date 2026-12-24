package com.example

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import com.example.alerts.ExpiryNotificationManager
import com.example.data.local.NahbalDatabase
import com.example.data.local.ReferenceDataSeed
import com.example.data.repository.NahbalRepository
import com.example.media.MediaStorageManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NahbalPharmaApp : Application(), Configuration.Provider {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: NahbalDatabase by lazy { NahbalDatabase.getInstance(this) }
    val mediaStorage: MediaStorageManager by lazy { MediaStorageManager(this) }
    val repository: NahbalRepository by lazy { NahbalRepository(this, database, mediaStorage) }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        ExpiryNotificationManager.ensureChannels(this)
        ExpiryNotificationManager.schedulePeriodicMonitoring(this)

        appScope.launch {
            ReferenceDataSeed.ensureSeeded(this@NahbalPharmaApp, database)
            // Catch up on any missed alerts (including after app restart / Force Stop reopen)
            ExpiryNotificationManager.evaluateAndDispatchAlerts(this@NahbalPharmaApp)
        }
    }
}
