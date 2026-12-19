package com.naofum.toiletsound

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.naofum.toiletsound.audio.ExoRiverSoundPlayer
import com.naofum.toiletsound.ui.MainViewModel
import com.naofum.toiletsound.ui.ToiletSoundApp
import com.naofum.toiletsound.ui.theme.ToiletSoundTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        viewModelFactory {
            initializer {
                MainViewModel(ExoRiverSoundPlayer(applicationContext))
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ToiletSoundTheme {
                ToiletSoundApp(viewModel = viewModel)
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            // Same behaviour as the original app: the sound never keeps playing in the background.
            viewModel.onAppBackgrounded()
        }
    }
}
