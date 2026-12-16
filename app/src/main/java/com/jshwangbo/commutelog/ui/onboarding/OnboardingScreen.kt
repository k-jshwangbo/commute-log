package com.jshwangbo.commutelog.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.PlaceType
import com.jshwangbo.commutelog.ui.car.CarPickerList
import com.jshwangbo.commutelog.ui.place.PlaceRow

private const val STEP_PERMISSIONS = 0
private const val STEP_CAR = 1
private const val STEP_PLACES = 2
private const val STEP_COUNT = 3

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onPickPlace: (PlaceType) -> Unit,
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableIntStateOf(STEP_PERMISSIONS) }
    var requiredPermissionsGranted by remember { mutableStateOf(false) }
    val carDevice by viewModel.carDevice.collectAsStateWithLifecycle()
    val places by viewModel.places.collectAsStateWithLifecycle()

    val canProceed = when (step) {
        STEP_PERMISSIONS -> requiredPermissionsGranted
        STEP_CAR -> carDevice != null
        else -> PlaceType.entries.all { type -> places.any { it.type == type } }
    }

    BackHandler(enabled = step > STEP_PERMISSIONS) { step-- }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.onboarding_title, step + 1, STEP_COUNT)) },
            )
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = { step-- }, enabled = step > STEP_PERMISSIONS) {
                    Text(stringResource(R.string.action_back))
                }
                Button(
                    onClick = {
                        if (step == STEP_PLACES) viewModel.finish(onFinished) else step++
                    },
                    enabled = canProceed,
                ) {
                    Text(
                        stringResource(
                            if (step == STEP_PLACES) R.string.action_done else R.string.action_next,
                        ),
                    )
                }
            }
        },
    ) { innerPadding ->
        Column(
            Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
        ) {
            when (step) {
                STEP_PERMISSIONS -> {
                    StepHeader(
                        R.string.onboarding_permissions_heading,
                        R.string.onboarding_permissions_body,
                    )
                    PermissionStep(onRequiredGrantedChange = { requiredPermissionsGranted = it })
                }
                STEP_CAR -> {
                    StepHeader(R.string.onboarding_car_heading, R.string.onboarding_car_body)
                    CarPickerList()
                }
                else -> {
                    StepHeader(R.string.onboarding_places_heading, R.string.onboarding_places_body)
                    PlaceType.entries.forEach { type ->
                        PlaceRow(
                            type = type,
                            place = places.firstOrNull { it.type == type },
                            onClick = { onPickPlace(type) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepHeader(headingRes: Int, bodyRes: Int) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
        Text(stringResource(headingRes), style = MaterialTheme.typography.headlineSmall)
        Text(
            stringResource(bodyRes),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}
