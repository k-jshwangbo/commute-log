package com.jshwangbo.commutelog.ui.home

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.location.GeoPoint
import com.jshwangbo.commutelog.recording.TripRecordingService
import com.jshwangbo.commutelog.ui.formatDistance
import com.jshwangbo.commutelog.ui.labelRes
import com.jshwangbo.commutelog.ui.stats.StatTile
import com.jshwangbo.commutelog.ui.trips.RouteMap
import com.jshwangbo.commutelog.ui.trips.TripRow
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(onOpenTrip: (Long) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val recording by viewModel.recording.collectAsStateWithLifecycle()
    val route by viewModel.recordingRoute.collectAsStateWithLifecycle()
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val current = recording
    if (current != null) {
        RecordingContent(
            trip = current,
            route = route,
            onStop = { context.startService(TripRecordingService.stopIntent(context)) },
        )
    } else {
        IdleContent(
            summary = summary,
            onOpenTrip = onOpenTrip,
            onStart = {
                ContextCompat.startForegroundService(
                    context,
                    TripRecordingService.startIntent(context, System.currentTimeMillis()),
                )
            },
        )
    }
}

@Composable
private fun RecordingContent(trip: TripEntity, route: List<GeoPoint>, onStop: () -> Unit) {
    val elapsedSeconds by produceState(0L, trip.startedAt) {
        while (true) {
            value = ((System.currentTimeMillis() - trip.startedAt) / 1000).coerceAtLeast(0)
            delay(1_000)
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (route.isEmpty()) {
                Text(
                    stringResource(R.string.home_waiting_gps),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                RouteMap(route, followLatest = true)
            }
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text(
                if (trip.type == TripType.UNKNOWN) {
                    stringResource(R.string.recording_title)
                } else {
                    stringResource(
                        R.string.recording_title_typed,
                        stringResource(trip.type.labelRes()),
                    )
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                DateUtils.formatElapsedTime(elapsedSeconds),
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                stringResource(
                    R.string.home_recording_distance,
                    formatDistance(trip.distanceMeters),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onStop,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            ) {
                Text(stringResource(R.string.recording_stop))
            }
        }
    }
}

@Composable
private fun IdleContent(summary: HomeSummary, onOpenTrip: (Long) -> Unit, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(
                stringResource(R.string.home_this_week),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(R.string.trip_to_work, summary.weekToWorkMillis, Modifier.weight(1f))
                StatTile(R.string.trip_to_home, summary.weekToHomeMillis, Modifier.weight(1f))
            }
            Button(onClick = onStart, modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
                Text(stringResource(R.string.home_start_manually))
            }
            Text(
                stringResource(R.string.home_recent),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 24.dp),
            )
        }
        if (summary.recent.isEmpty()) {
            Text(
                stringResource(R.string.home_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        } else {
            summary.recent.forEach { trip ->
                TripRow(trip, onClick = { onOpenTrip(trip.id) })
            }
        }
    }
}
