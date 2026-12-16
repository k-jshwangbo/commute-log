package com.jshwangbo.commutelog.bluetooth

import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.IntentCompat
import com.jshwangbo.commutelog.data.SettingsStore
import com.jshwangbo.commutelog.recording.TripNotifier
import com.jshwangbo.commutelog.recording.TripRecordingService
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 등록된 차량의 블루투스 연결을 받아 기록 여부를 묻는 알림을 띄운다. */
@AndroidEntryPoint
class CarBluetoothReceiver : BroadcastReceiver() {

    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var notifier: TripNotifier

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        // 이 시각이 출발 시간이 된다.
        val connectedAt = System.currentTimeMillis()
        val connectedAddress = IntentCompat
            .getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
            ?.address

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val car = settingsStore.carDevice.first()
                val shouldPrompt = PromptPolicy.shouldPrompt(
                    onboardingDone = settingsStore.onboardingDone.first(),
                    carAddress = car?.address,
                    connectedAddress = connectedAddress,
                    isRecording = TripRecordingService.isRunning,
                    lastPromptAt = settingsStore.lastPromptAt.first(),
                    now = connectedAt,
                )
                if (shouldPrompt && car != null && notifier.showPrompt(car.name, connectedAt)) {
                    settingsStore.setLastPromptAt(connectedAt)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
