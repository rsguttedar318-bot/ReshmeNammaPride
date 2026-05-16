package com.mindmatrix.reshmenamma

import android.app.Application
import com.mindmatrix.reshmenamma.utils.NotificationHelper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ReshmeNammaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
    }
}
