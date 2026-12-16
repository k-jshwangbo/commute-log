package com.jshwangbo.commutelog.ui.place

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.PlaceEntity
import com.jshwangbo.commutelog.data.db.PlaceType

/** 집/회사 한 줄. 누르면 위치 지정 화면으로 이동한다. */
@Composable
fun PlaceRow(type: PlaceType, place: PlaceEntity?, onClick: () -> Unit) {
    ListItem(
        headlineContent = {
            Text(
                stringResource(
                    when (type) {
                        PlaceType.HOME -> R.string.place_home
                        PlaceType.WORK -> R.string.place_work
                    },
                ),
            )
        },
        supportingContent = {
            Text(
                when {
                    place == null -> stringResource(R.string.place_unset)
                    place.address != null -> place.address
                    else -> stringResource(
                        R.string.place_coordinates,
                        place.latitude,
                        place.longitude,
                    )
                },
            )
        },
        trailingContent = {
            if (place != null) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
