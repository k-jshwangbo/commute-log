package com.jshwangbo.commutelog.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.ui.place.PlaceRow

@Composable
fun SettingsScreen(
    onPickCar: () -> Unit,
    onPickPlace: (PlaceType) -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val carDevice by viewModel.carDevice.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()

    Column {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_car)) },
            supportingContent = {
                Text(carDevice?.name ?: stringResource(R.string.settings_car_unset))
            },
            modifier = Modifier.clickable(onClick = onPickCar),
        )
        PlaceType.entries.forEach { type ->
            PlaceRow(
                type = type,
                place = places.firstOrNull { it.type == type },
                onClick = { onPickPlace(type) },
            )
        }
    }
}
