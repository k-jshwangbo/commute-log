package com.jshwangbo.commutelog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jshwangbo.commutelog.ui.CommuteLogNavHost
import com.jshwangbo.commutelog.ui.theme.CommuteLogTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CommuteLogTheme {
                CommuteLogNavHost()
            }
        }
    }
}
