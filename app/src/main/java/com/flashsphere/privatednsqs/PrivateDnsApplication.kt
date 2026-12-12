package com.flashsphere.privatednsqs

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composer
import androidx.compose.runtime.tooling.ComposeStackTraceMode
import androidx.core.app.NotificationManagerCompat
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.flashsphere.privatednsqs.PrivateDnsConstants.DNS_SCHEDULE_CHANNEL_ID
import com.jakewharton.processphoenix.ProcessPhoenix
import dagger.hilt.android.HiltAndroidApp
import jakarta.inject.Inject
import timber.log.Timber

@HiltAndroidApp
class PrivateDnsApplication : Application(), SingletonImageLoader.Factory {
    init {
        if (BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
    }

    @Inject lateinit var imageLoader: ImageLoader

    private var toast: Toast? = null

    override fun onCreate() {
        if (ProcessPhoenix.isPhoenixProcess(this)) {
            return
        }
        super.onCreate()
        createNotificationChannel()

        if (BuildConfig.DEBUG) {
            System.setProperty("kotlinx.coroutines.debug", "on")
            Composer.setDiagnosticStackTraceMode(ComposeStackTraceMode.SourceInformation)
        } else {
            Composer.setDiagnosticStackTraceMode(ComposeStackTraceMode.Auto)
        }
    }

    override fun newImageLoader(context: Context): ImageLoader {
        return imageLoader
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            DNS_SCHEDULE_CHANNEL_ID,
            getString(R.string.dns_schedule_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.dns_schedule_channel_desc)
        }
        NotificationManagerCompat.from(this).createNotificationChannel(channel)
    }

    fun showToast(message: String) {
        toast?.cancel()
        toast = Toast.makeText(this, message, Toast.LENGTH_SHORT)
            .apply { show() }
    }
}