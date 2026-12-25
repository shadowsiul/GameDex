package com.gamedex.learnset

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.gamedex.learnset.ui.DexViewModel
import com.gamedex.learnset.ui.GameDexNav
import com.gamedex.learnset.ui.theme.GameDexTheme
import com.gamedex.learnset.update.Updater

class MainActivity : ComponentActivity() {
    private val viewModel: DexViewModel by viewModels()
    private val updater by lazy { Updater(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GameDexTheme {
                GameDexNav(viewModel, onCheckForUpdates = { updater.checkNow() })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        updater.checkQuietly()
    }
}
