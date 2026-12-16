package com.jshwangbo.commutelog

import android.app.Application
import com.jshwangbo.commutelog.recording.TripNotifier
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class CommuteLogApp : Application() {

    @Inject lateinit var notifier: TripNotifier

    override fun onCreate() {
        super.onCreate()
        notifier.createChannels()
    }
}
