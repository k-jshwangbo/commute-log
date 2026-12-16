package com.jshwangbo.commutelog.ui.stats

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.ui.EmptyState

@Composable
fun StatsScreen() {
    EmptyState(stringResource(R.string.stats_empty))
}
