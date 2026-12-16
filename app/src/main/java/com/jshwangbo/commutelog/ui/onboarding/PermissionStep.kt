package com.jshwangbo.commutelog.ui.onboarding

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.hasPermission

private data class PermissionItem(
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    /** 한 번에 요청할 권한들. */
    val request: List<String>,
    /** 이 권한이 있어야 허용된 것으로 본다. */
    val check: String,
    val required: Boolean,
    /** 먼저 허용되어 있어야 요청할 수 있는 권한. */
    val dependsOn: String? = null,
)

private fun permissionItems(): List<PermissionItem> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(
            PermissionItem(
                titleRes = R.string.permission_bluetooth_title,
                descRes = R.string.permission_bluetooth_desc,
                request = listOf(Manifest.permission.BLUETOOTH_CONNECT),
                check = Manifest.permission.BLUETOOTH_CONNECT,
                required = true,
            ),
        )
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(
            PermissionItem(
                titleRes = R.string.permission_notification_title,
                descRes = R.string.permission_notification_desc,
                request = listOf(Manifest.permission.POST_NOTIFICATIONS),
                check = Manifest.permission.POST_NOTIFICATIONS,
                required = true,
            ),
        )
    }
    add(
        PermissionItem(
            titleRes = R.string.permission_location_title,
            descRes = R.string.permission_location_desc,
            request = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ),
            check = Manifest.permission.ACCESS_FINE_LOCATION,
            required = true,
        ),
    )
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        add(
            PermissionItem(
                titleRes = R.string.permission_background_location_title,
                descRes = R.string.permission_background_location_desc,
                request = listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION),
                check = Manifest.permission.ACCESS_BACKGROUND_LOCATION,
                required = false,
                dependsOn = Manifest.permission.ACCESS_FINE_LOCATION,
            ),
        )
    }
}

/**
 * 권한 요청 단계. 필수 권한이 모두 허용되면 [onRequiredGrantedChange]에 true를 전달한다.
 */
@Composable
fun PermissionStep(onRequiredGrantedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val items = remember { permissionItems() }

    // 권한 상태는 시스템이 들고 있으므로, 요청 결과가 오거나 화면에 돌아올 때 다시 읽는다.
    var refresh by remember { mutableIntStateOf(0) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { refresh++ }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose {}
    }

    val granted = remember(refresh) { items.associateWith { context.hasPermission(it.check) } }
    val requiredGranted = items.filter { it.required }.all { granted.getValue(it) }
    LaunchedEffect(requiredGranted) { onRequiredGrantedChange(requiredGranted) }

    Column(modifier) {
        items.forEach { item ->
            val isGranted = granted.getValue(item)
            val canRequest = item.dependsOn?.let(context::hasPermission) ?: true
            ListItem(
                headlineContent = { Text(stringResource(item.titleRes)) },
                overlineContent = if (item.required) {
                    null
                } else {
                    { Text(stringResource(R.string.permission_recommended)) }
                },
                supportingContent = { Text(stringResource(item.descRes)) },
                trailingContent = {
                    if (isGranted) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = stringResource(R.string.permission_granted),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        FilledTonalButton(
                            onClick = { launcher.launch(item.request.toTypedArray()) },
                            enabled = canRequest,
                        ) {
                            Text(stringResource(R.string.action_allow))
                        }
                    }
                },
            )
        }
        Text(
            stringResource(R.string.onboarding_permissions_denied_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
        TextButton(
            onClick = { context.openAppSettings() },
            modifier = Modifier.padding(horizontal = 8.dp),
        ) {
            Text(stringResource(R.string.action_open_app_settings))
        }
    }
}

private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
}
