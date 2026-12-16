package com.jshwangbo.commutelog.ui.trips

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripEntity
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.ui.EmptyState
import java.text.DateFormat
import java.util.Date

@Composable
fun TripsScreen(viewModel: TripsViewModel = hiltViewModel()) {
    val trips by viewModel.trips.collectAsStateWithLifecycle()

    if (trips.isEmpty()) {
        EmptyState(stringResource(R.string.trips_empty))
    } else {
        LazyColumn {
            items(trips, key = TripEntity::id) { trip -> TripRow(trip) }
        }
    }
}

@Composable
private fun TripRow(trip: TripEntity) {
    val typeLabel = stringResource(
        when (trip.type) {
            TripType.TO_WORK -> R.string.trip_to_work
            TripType.TO_HOME -> R.string.trip_to_home
            TripType.UNKNOWN -> R.string.trip_unknown
        },
    )
    val formatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
    ListItem(
        headlineContent = { Text(typeLabel) },
        supportingContent = { Text(formatter.format(Date(trip.startedAt))) },
    )
}
