package com.rikchat.temanggungkita

import android.app.Application
import com.rikchat.temanggungkita.notifications.NotifPrefs
import com.rikchat.temanggungkita.notifications.NotificationHelper
import com.rikchat.temanggungkita.notifications.NotifyScheduler
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class TemanggungKitaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        if (NotifPrefs(this).enabled) NotifyScheduler.schedule(this)
    }
}
