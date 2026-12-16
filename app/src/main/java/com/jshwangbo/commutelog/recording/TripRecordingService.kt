package com.jshwangbo.commutelog.recording

import android.annotation.SuppressLint
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.location.Location
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.jshwangbo.commutelog.data.PlaceRepository
import com.jshwangbo.commutelog.data.SettingsStore
import com.jshwangbo.commutelog.data.TripRepository
import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.data.db.TrackPointEntity
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.hasFineLocationPermission
import com.jshwangbo.commutelog.location.GeoPoint
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * 출퇴근 한 건을 기록하는 포그라운드 서비스.
 *
 * GPS 경로를 저장하다가 등록 장소에 도착하면 완료 처리한다. 도착하지 못한 채 차량 블루투스가
 * 끊긴 뒤 일정 시간이 지나거나 기록이 너무 길어지면 미완료로 끝낸다.
 */
@AndroidEntryPoint
class TripRecordingService : Service() {

    @Inject lateinit var tripRepository: TripRepository
    @Inject lateinit var placeRepository: PlaceRepository
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var notifier: TripNotifier

    private sealed interface Event {
        data class Start(val connectedAt: Long) : Event
        data class Fix(val location: Location) : Event
        data class CarDisconnected(val at: Long) : Event
        data class End(val status: TripStatus) : Event
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** 모든 상태 변경은 이 채널을 읽는 코루틴 하나에서 순서대로 처리한다. */
    private val events = Channel<Event>(Channel.UNLIMITED)

    // 아래 상태는 이벤트 처리 코루틴에서만 건드린다.
    private var trip: TripEntity? = null
    private var places: List<PlaceEntity> = emptyList()
    private var arrivalDetector = ArrivalDetector(emptyList())
    private var origin: PlaceType? = null
    private var lastPoint: GeoPoint? = null

    private var carAddress: String? = null
    private var disconnectJob: Job? = null
    private var timeoutJob: Job? = null
    private var receiverRegistered = false
    private lateinit var locationClient: FusedLocationProviderClient

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            result.locations.forEach { events.trySend(Event.Fix(it)) }
        }
    }

    /** 기록 중 차량 블루투스가 끊겼다가 돌아오지 않으면 다른 곳에 주차한 것으로 본다. */
    private val carConnectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val address = IntentCompat
                .getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                ?.address
            if (!address.equals(carAddress, ignoreCase = true)) return
            disconnectJob?.cancel()
            if (intent.action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                events.trySend(Event.CarDisconnected(System.currentTimeMillis()))
                disconnectJob = scope.launch {
                    delay(DISCONNECT_GRACE_MS)
                    events.send(Event.End(TripStatus.INCOMPLETE))
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        locationClient = LocationServices.getFusedLocationProviderClient(this)
        scope.launch {
            for (event in events) {
                when (event) {
                    is Event.Start -> onStart(event.connectedAt)
                    is Event.Fix -> onFix(event.location)
                    is Event.CarDisconnected -> onCarDisconnected(event.at)
                    is Event.End -> finish(event.status, arrivedAt = null)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START ->
                start(intent.getLongExtra(EXTRA_CONNECTED_AT, System.currentTimeMillis()))
            ACTION_STOP ->
                if (isRunning) events.trySend(Event.End(TripStatus.CANCELLED)) else stopSelf()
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
        if (!hasFineLocationPermission()) {
            Log.w(TAG, "No fine location permission; not recording")
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        isRunning = true
        events.trySend(Event.Start(connectedAt))
    }

    @SuppressLint("MissingPermission")
    private suspend fun onStart(connectedAt: Long) {
        tripRepository.closeDanglingRecordings()
        places = placeRepository.getPlaces()
        arrivalDetector = ArrivalDetector(places)
        origin = null
        lastPoint = null
        carAddress = settingsStore.carDevice.first()?.address

        val newTrip = TripEntity(
            type = TripType.UNKNOWN,
            status = TripStatus.RECORDING,
            startedAt = connectedAt,
            recordingStartedAt = System.currentTimeMillis(),
        )
        trip = newTrip.copy(id = tripRepository.createTrip(newTrip))

        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, LOCATION_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_DISPLACEMENT_METERS)
            .build()
        try {
            locationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            Log.w(TAG, "Location permission lost", e)
            finish(TripStatus.INCOMPLETE, arrivedAt = null)
            return
        }

        if (!receiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                carConnectionReceiver,
                IntentFilter().apply {
                    addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                    addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
                },
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
            receiverRegistered = true
        }

        timeoutJob = scope.launch {
            delay(MAX_DURATION_MS)
            events.send(Event.End(TripStatus.INCOMPLETE))
        }
    }

    private suspend fun onFix(location: Location) {
        var current = trip ?: return
        if (!location.hasAccuracy() || location.accuracy > MAX_ACCURACY_METERS) return
        val point = GeoPoint(location.latitude, location.longitude)

        val previous = lastPoint
        if (previous == null) {
            origin = TripClassifier.origin(point, places)
            current = current.copy(type = TripClassifier.provisional(origin))
            notifier.updateRecording(current.startedAt, current.type)
        } else {
            current = current.copy(
                distanceMeters = current.distanceMeters + previous.distanceTo(point),
            )
        }
        lastPoint = point
        trip = current

        tripRepository.addTrackPoint(
            TrackPointEntity(
                tripId = current.id,
                latitude = point.latitude,
                longitude = point.longitude,
                accuracy = location.accuracy,
                speed = if (location.hasSpeed()) location.speed else null,
                recordedAt = location.time,
            ),
        )
        tripRepository.updateTrip(current)

        val place = arrivalDetector.onLocation(point) ?: return
        complete(place, arrivedAt = location.time)
    }

    /**
     * 시동을 끈 시점. GPS가 닿지 않는 주차장에 들어온 경우를 위해, 마지막 좌표가 등록 장소
     * 근처면 지금을 도착 시각으로 삼아 완료한다. 아니면 재연결을 기다리는 타이머에 맡긴다.
     */
    private suspend fun onCarDisconnected(at: Long) {
        if (trip == null) return
        val place = lastPoint?.let(arrivalDetector::onCarDisconnected) ?: return
        complete(place, arrivedAt = at)
    }

    private suspend fun complete(place: PlaceType, arrivedAt: Long) {
        trip = trip?.copy(type = TripClassifier.onArrival(place, origin))
        finish(TripStatus.COMPLETED, arrivedAt)
    }

    /** 기록을 끝내고 서비스를 내린다. 이미 끝났으면 아무 것도 하지 않는다. */
    private suspend fun finish(status: TripStatus, arrivedAt: Long?) {
        val finished = trip?.copy(status = status, arrivedAt = arrivedAt)
        trip = null
        isRunning = false
        // 서비스가 내려가기 전에 다음 기록이 시작돼도 이전 기록의 타이머가 끼어들지 않게 한다.
        timeoutJob?.cancel()
        disconnectJob?.cancel()
        locationClient.removeLocationUpdates(locationCallback)
        if (finished != null) {
            tripRepository.updateTrip(finished)
            notifier.showResult(finished)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        isRunning = false
        locationClient.removeLocationUpdates(locationCallback)
        if (receiverRegistered) unregisterReceiver(carConnectionReceiver)
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "TripRecordingService"
        private const val ACTION_START = "com.jshwangbo.commutelog.action.START_RECORDING"
        private const val ACTION_STOP = "com.jshwangbo.commutelog.action.STOP_RECORDING"
        private const val EXTRA_CONNECTED_AT = "connected_at"

        private const val LOCATION_INTERVAL_MS = 3_000L
        private const val MIN_DISPLACEMENT_METERS = 10f

        /** 이보다 부정확한 좌표는 저장하지도, 도착 판정에 쓰지도 않는다. */
        private const val MAX_ACCURACY_METERS = 30f

        /** 차량 블루투스가 끊긴 뒤 재연결을 기다리는 시간. */
        private const val DISCONNECT_GRACE_MS = 5 * 60_000L

        /** 한 건의 기록이 이보다 길어지면 미완료로 끝낸다. */
        private const val MAX_DURATION_MS = 3 * 60 * 60_000L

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
