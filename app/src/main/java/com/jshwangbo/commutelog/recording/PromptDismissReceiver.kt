package com.jshwangbo.commutelog.recording

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/** 기록 여부 알림의 "아니오". 알림만 닫는다. */
@AndroidEntryPoint
class PromptDismissReceiver : BroadcastReceiver() {

    @Inject lateinit var notifier: TripNotifier

    override fun onReceive(context: Context, intent: Intent) {
        notifier.cancelPrompt()
    }
}
