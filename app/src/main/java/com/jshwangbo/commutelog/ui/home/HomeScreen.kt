package com.jshwangbo.commutelog.ui.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.jshwangbo.commutelog.R
import com.jshwangbo.commutelog.ui.EmptyState

@Composable
fun HomeScreen() {
    EmptyState(stringResource(R.string.home_empty))
}
