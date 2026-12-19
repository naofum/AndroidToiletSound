package com.naofum.toiletsound.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import androidx.lifecycle.compose.collectAsStateWithLifecycle

private const val SCREEN_TRANSITION_MILLIS = 280

@Composable
fun ToiletSoundApp(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAbout by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showAbout) { showAbout = false }

    AnimatedContent(
        targetState = showAbout,
        transitionSpec = {
            val slideSpec = tween<IntOffset>(SCREEN_TRANSITION_MILLIS)
            val fadeSpec = tween<Float>(SCREEN_TRANSITION_MILLIS)
            if (targetState) {
                (slideInHorizontally(slideSpec) { it } + fadeIn(fadeSpec)) togetherWith
                    (slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(fadeSpec))
            } else {
                (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec)) togetherWith
                    (slideOutHorizontally(slideSpec) { it } + fadeOut(fadeSpec))
            }
        },
        label = "screenTransition",
    ) { aboutVisible ->
        if (aboutVisible) {
            AboutScreen(onBack = { showAbout = false })
        } else {
            MainScreen(
                uiState = uiState,
                onPlayClick = viewModel::play,
                onStopClick = viewModel::stop,
                onAboutClick = { showAbout = true },
            )
        }
    }
}
