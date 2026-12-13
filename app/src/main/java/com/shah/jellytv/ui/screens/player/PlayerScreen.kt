package com.shah.jellytv.ui.screens.player

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem as ExoMediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.compose.material3.CircularProgressIndicator
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import com.shah.jellytv.core.data.ContentRepository
import com.shah.jellytv.ui.theme.JellyTvColors
import kotlinx.coroutines.delay
import org.koin.compose.koinInject

/**
 * Плеер на Media3/ExoPlayer.
 *
 * Управление с пульта:
 *  - Влево/вправо — перемотка ±10 сек;
 *  - ОК / Play/Pause — пауза;
 *  - Назад — скрыть контролы, повторное — выход.
 *
 * TODO: выбор аудиодорожек и субтитров, trickplay-превью на сикбаре,
 *       сохранение позиции просмотра на сервер (api.playStateApi).
 */
@Composable
fun PlayerScreen(
    itemId: String,
    onBack: () -> Unit,
    repository: ContentRepository = koinInject(),
) {
    val context = LocalContext.current

    var streamUrl by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(itemId) {
        try {
            streamUrl = repository.streamUrl(itemId)
        } catch (e: Exception) {
            error = e.message ?: "Не удалось получить поток"
        }
    }

    val player = remember(streamUrl) {
        streamUrl?.let { url ->
            ExoPlayer.Builder(context).build().apply {
                setMediaItem(ExoMediaItem.fromUri(url))
                prepare()
                playWhenReady = true
            }
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                error = e.message ?: "Ошибка воспроизведения"
            }
        }
        player?.addListener(listener)
        onDispose {
            // TODO: отправить прогресс на сервер перед release
            player?.removeListener(listener)
            player?.release()
        }
    }

    var controlsVisible by remember { mutableStateOf(true) }
    var interactionTick by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var isBuffering by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    val rootFocus = remember { FocusRequester() }
    val playPauseFocus = remember { FocusRequester() }

    LaunchedEffect(player) {
        while (true) {
            player?.let {
                isPlaying = it.isPlaying
                isBuffering = it.playbackState == Player.STATE_BUFFERING
                positionMs = it.currentPosition.coerceAtLeast(0)
                durationMs = it.duration.coerceAtLeast(0)
            }
            delay(500)
        }
    }

    LaunchedEffect(controlsVisible, player != null) {
        if (controlsVisible && player != null) {
            playPauseFocus.requestFocus()
        } else {
            rootFocus.requestFocus()
        }
    }

    // Автоскрытие контролов через 5 секунд после последнего нажатия
    LaunchedEffect(controlsVisible, interactionTick) {
        if (controlsVisible) {
            delay(5000)
            controlsVisible = false
        }
    }

    BackHandler {
        if (controlsVisible) controlsVisible = false else onBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft -> {
                        controlsVisible = true
                        interactionTick++
                        player?.seekBack()
                        true
                    }

                    Key.DirectionRight -> {
                        controlsVisible = true
                        interactionTick++
                        player?.seekForward()
                        true
                    }

                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        val wasVisible = controlsVisible
                        controlsVisible = true
                        interactionTick++
                        if (wasVisible) {
                            player?.let { if (it.isPlaying) it.pause() else it.play() }
                        }
                        true
                    }

                    Key.MediaPlayPause -> {
                        controlsVisible = true
                        interactionTick++
                        player?.let { if (it.isPlaying) it.pause() else it.play() }
                        true
                    }

                    Key.MediaPlay -> {
                        controlsVisible = true
                        interactionTick++
                        player?.play()
                        true
                    }

                    Key.MediaPause -> {
                        controlsVisible = true
                        interactionTick++
                        player?.pause()
                        true
                    }

                    Key.DirectionUp, Key.DirectionDown -> {
                        controlsVisible = true
                        interactionTick++
                        true
                    }

                    else -> false
                }
            },
    ) {
        player?.let { exo ->
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        this.player = exo
                    }
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (streamUrl == null && error == null) {
            Text(
                text = "Загрузка потока…",
                style = MaterialTheme.typography.titleMedium,
                color = JellyTvColors.TextSecondary,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        if (isBuffering && error == null) {
            CircularProgressIndicator(
                color = JellyTvColors.Accent,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        error?.let {
            Text(
                text = "Ошибка: $it",
                style = MaterialTheme.typography.titleMedium,
                color = JellyTvColors.TextSecondary,
                modifier = Modifier.align(Alignment.Center),
            )
        }

        if (controlsVisible && player != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        ),
                    )
                    .padding(horizontal = 48.dp, vertical = 32.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = { player.let { if (it.isPlaying) it.pause() else it.play() } },
                        modifier = Modifier.focusRequester(playPauseFocus),
                    ) {
                        Icon(
                            if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (isPlaying) "Пауза" else "Играть",
                        )
                    }
                    Spacer(Modifier.width(20.dp))
                    Text(
                        text = "${formatTime(positionMs)} / ${formatTime(durationMs)}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = JellyTvColors.TextPrimary,
                    )
                }

                Spacer(Modifier.height(16.dp))

                val fraction = if (durationMs > 0) {
                    (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .background(Color.White.copy(alpha = 0.25f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(6.dp)
                            .background(JellyTvColors.Accent),
                    )
                }
            }
        }
    }
}

private fun formatTime(ms: Long): String {
    if (ms <= 0) return "--:--"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) {
        "%d:%02d:%02d".format(h, m, s)
    } else {
        "%02d:%02d".format(m, s)
    }
}
