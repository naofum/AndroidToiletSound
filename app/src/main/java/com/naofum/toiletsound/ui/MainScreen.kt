package com.naofum.toiletsound.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.naofum.toiletsound.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    uiState: MainUiState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    onAboutClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_title)) },
                actions = {
                    IconButton(onClick = onAboutClick) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.about_action),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        },
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
        ) {
            if (maxWidth > maxHeight) {
                LandscapeContent(
                    uiState = uiState,
                    onPlayClick = onPlayClick,
                    onStopClick = onStopClick,
                    maxHeight = maxHeight.value,
                )
            } else {
                PortraitContent(
                    uiState = uiState,
                    onPlayClick = onPlayClick,
                    onStopClick = onStopClick,
                    maxHeight = maxHeight.value,
                )
            }
        }
    }
}

@Composable
private fun PortraitContent(
    uiState: MainUiState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    maxHeight: Float,
) {
    val ringSize = (maxHeight - 304f).coerceIn(120f, 240f).dp
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            InstructionText()
            Spacer(Modifier.height(28.dp))
            SoundRing(uiState = uiState, modifier = Modifier.size(ringSize))
            Spacer(Modifier.height(16.dp))
            StatusText(status = uiState.status)
        }
        ActionButtons(
            uiState = uiState,
            onPlayClick = onPlayClick,
            onStopClick = onStopClick,
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        )
    }
}

@Composable
private fun LandscapeContent(
    uiState: MainUiState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    maxHeight: Float,
) {
    val ringSize = (maxHeight - 8f).coerceIn(104f, 232f).dp
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
    ) {
        SoundRing(uiState = uiState, modifier = Modifier.size(ringSize))
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .widthIn(max = 400.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            InstructionText()
            Spacer(Modifier.height(8.dp))
            StatusText(status = uiState.status)
            Spacer(Modifier.height(16.dp))
            ActionButtons(
                uiState = uiState,
                onPlayClick = onPlayClick,
                onStopClick = onStopClick,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun InstructionText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.main_instruction),
        modifier = modifier,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun StatusText(status: PlaybackStatus, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(32.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = status,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "statusText",
        ) { current ->
            when (current) {
                PlaybackStatus.IDLE -> Unit

                PlaybackStatus.PLAYING -> Text(
                    text = stringResource(R.string.status_playing),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )

                PlaybackStatus.ERROR -> Text(
                    text = stringResource(R.string.status_error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun ActionButtons(
    uiState: MainUiState,
    onPlayClick: () -> Unit,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Button(
            onClick = onPlayClick,
            enabled = !uiState.isPlaying,
            modifier = Modifier
                .weight(1f)
                .height(64.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_play),
                style = MaterialTheme.typography.titleMedium,
            )
        }
        OutlinedButton(
            onClick = onStopClick,
            enabled = uiState.isPlaying,
            modifier = Modifier
                .weight(1f)
                .height(64.dp),
            shape = RoundedCornerShape(20.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_stop),
                contentDescription = null,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.action_stop),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}
