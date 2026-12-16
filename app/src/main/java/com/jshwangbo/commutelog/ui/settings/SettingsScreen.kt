package com.jshwangbo.commutelog.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val carDevice by viewModel.carDevice.collectAsStateWithLifecycle()

    Column {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_car)) },
            supportingContent = {
                Text(carDevice?.name ?: stringResource(R.string.settings_car_unset))
            },
        )
    }
}
