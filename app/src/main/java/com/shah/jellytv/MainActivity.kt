package com.shah.jellytv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.shah.jellytv.ui.AppRoot
import com.shah.jellytv.ui.theme.JellyTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JellyTvTheme {
                AppRoot()
            }
        }
    }
}
