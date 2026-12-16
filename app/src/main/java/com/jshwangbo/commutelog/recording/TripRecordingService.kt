package com.jshwangbo.commutelog.recording

import android.annotation.SuppressLint
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * 출퇴근 한 건을 기록하는 포그라운드 서비스.
 *
 * 지금은 기록의 시작과 수동 종료만 다룬다. GPS 수집과 도착 판정은 이후 단계에서 추가한다.
 */
@AndroidEntryPoint
class TripRecordingService : Service() {

    @Inject lateinit var tripRepository: TripRepository
    @Inject lateinit var notifier: TripNotifier

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mutex = Mutex()
    private var tripId: Long? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent.getLongExtra(EXTRA_CONNECTED_AT, System.currentTimeMillis()))
            ACTION_STOP -> stop()
            // 시스템이 인텐트 없이 되살린 경우 등. 이어서 기록할 정보가 없으므로 끝낸다.
            else -> if (!isRunning) stopSelf()
        }
        return START_NOT_STICKY
    }

    // 타입 상수는 API 29부터지만 ServiceCompat이 그 미만에서는 무시한다.
    @SuppressLint("InlinedApi")
    private fun start(connectedAt: Long) {
        notifier.cancelPrompt()
        if (isRunning) return

        // startForegroundService로 시작됐으므로 곧바로 포그라운드로 올라가야 한다.
        try {
            ServiceCompat.startForeground(
                this,
                TripNotifier.ID_RECORDING,
                notifier.buildRecording(connectedAt),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
            )
        } catch (e: Exception) {
            // 위치 권한이 회수됐거나 시스템이 포그라운드 시작을 허용하지 않은 경우.
            Log.w(TAG, "Cannot start recording in foreground", e)
            stopSelf()
            return
        }
        isRunning = true

        scope.launch {
            mutex.withLock {
                tripRepository.closeDanglingRecordings()
                tripId = tripRepository.createTrip(
                    TripEntity(
                        type = TripType.UNKNOWN,
                        status = TripStatus.RECORDING,
                        startedAt = connectedAt,
                        recordingStartedAt = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    /** 사용자가 [기록 종료]를 누른 경우. */
    private fun stop() {
        if (!isRunning) {
            stopSelf()
            return
        }
        isRunning = false
        scope.launch {
            mutex.withLock {
                tripId?.let { id ->
                    tripRepository.getTrip(id)?.let {
                        tripRepository.updateTrip(it.copy(status = TripStatus.CANCELLED))
                    }
                }
                tripId = null
            }
            ServiceCompat.stopForeground(this@TripRecordingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    override fun onDestroy() {
        isRunning = false
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "TripRecordingService"
        private const val ACTION_START = "com.jshwangbo.commutelog.action.START_RECORDING"
        private const val ACTION_STOP = "com.jshwangbo.commutelog.action.STOP_RECORDING"
        private const val EXTRA_CONNECTED_AT = "connected_at"

        /** 기록이 진행 중인지. 같은 프로세스 안에서만 의미가 있다. */
        @Volatile
        var isRunning: Boolean = false
            private set

        fun startIntent(context: Context, connectedAt: Long): Intent =
            Intent(context, TripRecordingService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_CONNECTED_AT, connectedAt)

        fun stopIntent(context: Context): Intent =
            Intent(context, TripRecordingService::class.java).setAction(ACTION_STOP)
    }
}
