package com.example.ui.components

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.core.media.NexoraPlayerManager
import com.example.ui.theme.NexoraCrimson
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun NexoraVideoPlayerSurface(
    videoUrl: String,
    coverUrl: String?,
    isActive: Boolean,
    autoPlay: Boolean,
    repeatOne: Boolean = true,
    useBuiltInController: Boolean = false,
    fillCrop: Boolean = true,
    startPositionMs: Long = 0L,
    playerManager: NexoraPlayerManager,
    onDoubleTapLike: (() -> Unit)? = null,
    onEnded: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val playbackState by playerManager.playbackState.collectAsState()
    var activePlayer by remember { mutableStateOf<Player?>(null) }
    var showDoubleTapHeart by remember { mutableStateOf(false) }

    val heartScale by animateFloatAsState(
        targetValue = if (showDoubleTapHeart) 1.25f else 0.2f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "double_tap_heart"
    )

    LaunchedEffect(showDoubleTapHeart) {
        if (showDoubleTapHeart) {
            delay(650)
            showDoubleTapHeart = false
        }
    }

    LaunchedEffect(isActive, videoUrl, autoPlay) {
        if (isActive && videoUrl.isNotBlank()) {
            activePlayer = playerManager.playVideo(
                url = videoUrl,
                autoPlay = autoPlay,
                repeatOne = repeatOne,
                startPositionMs = startPositionMs
            )
        } else {
            activePlayer = null
        }
    }

    DisposableEffect(activePlayer, onEnded) {
        val player = activePlayer
        val listener = if (player != null && onEnded != null) {
            object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        onEnded()
                    }
                }
            }
        } else {
            null
        }
        if (player != null && listener != null) {
            player.addListener(listener)
        }
        onDispose {
            if (player != null && listener != null) {
                player.removeListener(listener)
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(
                if (!useBuiltInController) {
                    Modifier.pointerInput(isActive) {
                        detectTapGestures(
                            onTap = {
                                if (isActive) {
                                    playerManager.togglePlayPause()
                                }
                            },
                            onDoubleTap = {
                                showDoubleTapHeart = true
                                onDoubleTapLike?.invoke()
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (!coverUrl.isNullOrBlank()) {
            AsyncImage(
                model = coverUrl,
                contentDescription = null,
                contentScale = if (fillCrop) ContentScale.Crop else ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isActive && activePlayer != null) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        useController = useBuiltInController
                        resizeMode = if (fillCrop) {
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        } else {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                    }
                },
                update = { playerView ->
                    playerView.player = activePlayer
                    playerView.useController = useBuiltInController
                }
            )
        }

        // Buffering indicator
        if (isActive && playbackState.isBuffering && playbackState.errorMessage == null) {
            CircularProgressIndicator(
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(40.dp)
            )
        }

        // Paused indicator (only when custom tap controls are used)
        if (isActive && !useBuiltInController && !playbackState.isPlaying && !playbackState.isBuffering && playbackState.errorMessage == null) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "Reproduzir",
                        tint = Color.White,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }
        }

        // Playback error overlay with retry
        val errorMsg = playbackState.errorMessage
        if (isActive && !errorMsg.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = errorMsg,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = { playerManager.retryCurrent() }) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null)
                    Text("Tentar novamente", modifier = Modifier.padding(start = 6.dp))
                }
            }
        }

        // Double-tap heart animation
        AnimatedVisibility(
            visible = showDoubleTapHeart,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = NexoraCrimson,
                modifier = Modifier
                    .size(96.dp)
                    .scale(heartScale)
            )
        }
    }
}
