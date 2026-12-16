package com.jshwangbo.commutelog.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.data.db.TripType
import com.jshwangbo.commutelog.stats.Bucket
import com.jshwangbo.commutelog.stats.TripStats
import com.jshwangbo.commutelog.ui.EmptyState
import com.jshwangbo.commutelog.ui.formatDuration
import com.jshwangbo.commutelog.ui.labelRes
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(viewModel: StatsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(TripType.TO_WORK, TripType.TO_HOME).forEach { type ->
                FilterChip(
                    selected = state.type == type,
                    onClick = { viewModel.setType(type) },
                    label = { Text(stringResource(type.labelRes())) },
                )
            }
        }

        val stats = state.stats
        if (stats == null) {
            EmptyState(stringResource(R.string.stats_empty))
        } else {
            StatsContent(stats)
        }
    }
}

@Composable
private fun StatsContent(stats: TripStats) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(R.string.stats_average, stats.summary.averageMillis, Modifier.weight(1f))
            StatTile(R.string.stats_shortest, stats.summary.shortestMillis, Modifier.weight(1f))
            StatTile(R.string.stats_longest, stats.summary.longestMillis, Modifier.weight(1f))
        }
        Text(
            stringResource(R.string.stats_count, stats.summary.count),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )

        BarSection(
            titleRes = R.string.stats_by_weekday,
            buckets = stats.byWeekday,
            label = { it.getDisplayName(TextStyle.SHORT, Locale.KOREAN) },
        )
        BarSection(
            titleRes = R.string.stats_by_departure,
            buckets = stats.byDepartureHour,
            label = { stringResource(R.string.stats_hour_bucket, it) },
        )
    }
}

@Composable
fun StatTile(labelRes: Int, millis: Long?, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(formatDuration(millis), style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** 한 계열의 가로 막대 목록. 막대 길이는 구간 내 최댓값 대비 비율이고, 값은 막대 옆에 적는다. */
@Composable
private fun <K> BarSection(
    titleRes: Int,
    buckets: List<Bucket<K>>,
    label: @Composable (K) -> String,
) {
    val longest = buckets.maxOf { it.averageMillis }.coerceAtLeast(1)
    Text(
        stringResource(titleRes),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
    buckets.forEach { bucket ->
        val name = label(bucket.key)
        val value = formatDuration(bucket.averageMillis)
        val count = stringResource(R.string.stats_bucket_count, bucket.count)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clearAndSetSemantics { contentDescription = "$name $value $count" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(48.dp),
            )
            Box(Modifier.weight(1f).height(12.dp)) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(bucket.averageMillis.toFloat() / longest)
                        .background(
                            MaterialTheme.colorScheme.primary,
                            RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp),
                        ),
                )
            }
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.End,
                modifier = Modifier.width(88.dp),
            )
            Text(
                count,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.End,
                modifier = Modifier.width(36.dp),
            )
        }
    }
}
