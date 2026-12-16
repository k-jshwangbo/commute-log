package com.jshwangbo.commutelog.recording

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.jshwangbo.commutelog.MainActivity
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.hasPermission
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TripNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val manager = NotificationManagerCompat.from(context)

    fun createChannels() {
        val prompt = NotificationChannel(
            CHANNEL_PROMPT,
            context.getString(R.string.channel_prompt_name),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply { description = context.getString(R.string.channel_prompt_desc) }
        val recording = NotificationChannel(
            CHANNEL_RECORDING,
            context.getString(R.string.channel_recording_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = context.getString(R.string.channel_recording_desc) }
        manager.createNotificationChannels(listOf(prompt, recording))
    }

    /**
     * "출/퇴근을 기록하시겠습니까?" 알림을 띄운다.
     * @param connectedAt 차량 블루투스 연결 시각. "예"를 누르면 출발 시간으로 쓰인다.
     * @return 알림을 띄웠으면 true. 알림 권한이 없으면 false.
     */
    @SuppressLint("MissingPermission")
    fun showPrompt(carName: String, connectedAt: Long): Boolean {
        if (!canNotify()) return false

        val yes = PendingIntent.getForegroundService(
            context,
            REQUEST_YES,
            TripRecordingService.startIntent(context, connectedAt),
            PENDING_FLAGS,
        )
        val no = PendingIntent.getBroadcast(
            context,
            REQUEST_NO,
            Intent(context, PromptDismissReceiver::class.java),
            PENDING_FLAGS,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_PROMPT)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.prompt_title))
            .setContentText(context.getString(R.string.prompt_text, carName))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setWhen(connectedAt)
            .setShowWhen(true)
            .setContentIntent(openAppIntent())
            .setAutoCancel(true)
            .setTimeoutAfter(PROMPT_TIMEOUT_MS)
            .addAction(0, context.getString(R.string.prompt_yes), yes)
            .addAction(0, context.getString(R.string.prompt_no), no)
            .build()
        manager.notify(ID_PROMPT, notification)
        return true
    }

    fun cancelPrompt() = manager.cancel(ID_PROMPT)

    /** 기록 중 상시 알림. 포그라운드 서비스에 붙인다. */
    fun buildRecording(startedAt: Long): Notification {
        val stop = PendingIntent.getService(
            context,
            REQUEST_STOP,
            TripRecordingService.stopIntent(context),
            PENDING_FLAGS,
        )
        return NotificationCompat.Builder(context, CHANNEL_RECORDING)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.recording_title))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setWhen(startedAt)
            .setUsesChronometer(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(openAppIntent())
            .addAction(0, context.getString(R.string.recording_stop), stop)
            .build()
    }

    private fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
        return permitted && manager.areNotificationsEnabled()
    }

    private fun openAppIntent(): PendingIntent = PendingIntent.getActivity(
        context,
        REQUEST_OPEN,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PENDING_FLAGS,
    )

    companion object {
        const val ID_RECORDING = 1
        private const val ID_PROMPT = 2

        private const val CHANNEL_PROMPT = "trip_prompt"
        private const val CHANNEL_RECORDING = "trip_recording"

        private const val REQUEST_OPEN = 0
        private const val REQUEST_YES = 1
        private const val REQUEST_NO = 2
        private const val REQUEST_STOP = 3

        /** 응답이 없으면 알림을 자동으로 거둔다. */
        private const val PROMPT_TIMEOUT_MS = 10 * 60_000L

        private const val PENDING_FLAGS =
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    }
}
