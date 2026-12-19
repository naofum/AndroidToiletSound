package com.naofum.toiletsound.ui

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.naofum.toiletsound.ui.theme.ToiletSoundTheme

@Preview(name = "Main - idle", showBackground = true)
@Composable
private fun MainScreenIdlePreview() {
    ToiletSoundTheme {
        MainScreen(uiState = MainUiState(), onPlayClick = {}, onStopClick = {}, onAboutClick = {})
    }
}

@Preview(name = "Main - playing", showBackground = true)
@Composable
private fun MainScreenPlayingPreview() {
    ToiletSoundTheme {
        MainScreen(
            uiState = MainUiState(status = PlaybackStatus.PLAYING, elapsedMillis = 12_400L),
            onPlayClick = {},
            onStopClick = {},
            onAboutClick = {},
        )
    }
}

@Preview(name = "Main - playing (Japanese)", showBackground = true, locale = "ja")
@Composable
private fun MainScreenPlayingJapanesePreview() {
    ToiletSoundTheme {
        MainScreen(
            uiState = MainUiState(status = PlaybackStatus.PLAYING, elapsedMillis = 12_400L),
            onPlayClick = {},
            onStopClick = {},
            onAboutClick = {},
        )
    }
}

@Preview(name = "Main - error (dark)", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun MainScreenErrorDarkPreview() {
    ToiletSoundTheme {
        MainScreen(
            uiState = MainUiState(status = PlaybackStatus.ERROR),
            onPlayClick = {},
            onStopClick = {},
            onAboutClick = {},
        )
    }
}

@Preview(name = "About (Japanese)", showBackground = true, locale = "ja")
@Composable
private fun AboutScreenJapanesePreview() {
    ToiletSoundTheme {
        AboutScreen(onBack = {})
    }
}
