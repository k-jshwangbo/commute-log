package com.jshwangbo.commutelog.ui.trips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripStatus
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.ui.EmptyState
import com.jshwangbo.commutelog.ui.durationMillis
import com.jshwangbo.commutelog.ui.formatDate
import com.jshwangbo.commutelog.ui.formatDistance
import com.jshwangbo.commutelog.ui.formatDuration
import com.jshwangbo.commutelog.ui.formatTime
import com.jshwangbo.commutelog.ui.labelRes

@Composable
fun TripsScreen(onOpenTrip: (Long) -> Unit, viewModel: TripsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(null, TripType.TO_WORK, TripType.TO_HOME).forEach { type ->
                FilterChip(
                    selected = state.filter == type,
                    onClick = { viewModel.setFilter(type) },
                    label = {
                        Text(stringResource(type?.labelRes() ?: R.string.filter_all))
                    },
                )
            }
        }

        if (state.days.isEmpty()) {
            EmptyState(stringResource(R.string.trips_empty))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                state.days.forEach { (date, trips) ->
                    item(key = date.toEpochDay(), contentType = "header") {
                        Text(
                            text = date.formatDate(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                        )
                    }
                    items(trips, key = { "trip-${it.id}" }, contentType = { "trip" }) { trip ->
                        TripRow(trip, onClick = { onOpenTrip(trip.id) })
                    }
                }
            }
        }
    }
}

/** 기록 한 줄. 기록 탭과 홈의 최근 기록에서 함께 쓴다. */
@Composable
fun TripRow(trip: TripEntity, onClick: () -> Unit) {
    val arrivedAt = trip.arrivedAt
    ListItem(
        headlineContent = { Text(stringResource(trip.type.labelRes())) },
        supportingContent = {
            Text(
                if (arrivedAt != null) {
                    stringResource(
                        R.string.trip_time_range,
                        trip.startedAt.formatTime(),
                        arrivedAt.formatTime(),
                    ) + " · " + formatDistance(trip.distanceMeters)
                } else {
                    stringResource(R.string.trip_time_open, trip.startedAt.formatTime()) +
                        " · " + formatDistance(trip.distanceMeters)
                },
            )
        },
        trailingContent = {
            if (trip.status == TripStatus.COMPLETED) {
                Text(
                    formatDuration(trip.durationMillis),
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Text(
                    stringResource(R.string.trip_incomplete),
                    color = MaterialTheme.colorScheme.error,
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
