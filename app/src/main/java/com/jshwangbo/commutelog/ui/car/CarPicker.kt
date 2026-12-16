package com.jshwangbo.commutelog.ui.car

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.CarDevice

/** 설정에서 차량을 바꿀 때 쓰는 전체 화면. 선택하면 바로 닫힌다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarPickerScreen(onDone: () -> Unit, viewModel: CarPickerViewModel = hiltViewModel()) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.car_picker_title)) },
                navigationIcon = {
                    IconButton(onClick = onDone) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.navigate_up),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        CarPickerList(
            modifier = Modifier.padding(innerPadding),
            onSelected = onDone,
            viewModel = viewModel,
        )
    }
}

/** 페어링된 기기 목록. 온보딩 단계와 [CarPickerScreen]에서 함께 쓴다. */
@Composable
fun CarPickerList(
    modifier: Modifier = Modifier,
    onSelected: () -> Unit = {},
    viewModel: CarPickerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selected by viewModel.selected.collectAsStateWithLifecycle()

    // 블루투스 설정에서 페어링하고 돌아온 경우를 반영한다.
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }

    Column(modifier.fillMaxWidth()) {
        if (state.devices.isEmpty()) {
            Text(
                text = stringResource(
                    if (state.hasPermission) R.string.car_picker_empty
                    else R.string.car_picker_no_permission,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
        state.devices.forEach { device ->
            DeviceRow(
                device = device,
                selected = device.address == selected?.address,
                onClick = {
                    viewModel.select(device)
                    onSelected()
                },
            )
        }
        TextButton(
            onClick = viewModel::refresh,
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Text(
                stringResource(R.string.action_refresh),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun DeviceRow(device: CarDevice, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        headlineContent = { Text(device.name) },
        supportingContent = { Text(device.address) },
        leadingContent = { RadioButton(selected = selected, onClick = null) },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
