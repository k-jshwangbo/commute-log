package com.jshwangbo.commutelog.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

private val DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy년 M월 d일 (E)", Locale.KOREAN)
private val TIME_FORMAT = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

fun Long.toLocalDate(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDate()

fun LocalDate.formatDate(): String = format(DATE_FORMAT)

fun Long.formatTime(): String =
    Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).format(TIME_FORMAT)

/** 출발(블루투스 연결)부터 도착까지 걸린 시간(ms). 도착하지 못한 기록은 null. */
val TripEntity.durationMillis: Long?
    get() = arrivedAt?.let { it - startedAt }

@StringRes
fun TripType.labelRes(): Int = when (this) {
    TripType.TO_WORK -> R.string.trip_to_work
    TripType.TO_HOME -> R.string.trip_to_home
    TripType.UNKNOWN -> R.string.trip_unknown
}

@Composable
fun formatDuration(millis: Long?): String {
    if (millis == null) return stringResource(R.string.value_none)
    val totalMinutes = (millis / 60_000).toInt()
    return if (totalMinutes < 60) {
        stringResource(R.string.duration_minutes, totalMinutes)
    } else {
        stringResource(R.string.duration_hours_minutes, totalMinutes / 60, totalMinutes % 60)
    }
}

@Composable
fun formatDistance(meters: Double): String = stringResource(R.string.distance_km, meters / 1000)
