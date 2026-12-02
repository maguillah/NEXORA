package com.example.ui.screens.series

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.ads.NexoraAdManager
import com.example.core.media.NexoraPlayerManager
import com.example.domain.model.UiState
import com.example.ui.components.NexoraVideoPlayerSurface
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraGold
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodePlayerScreen(
    seriesId: String,
    initialEpisodeId: String,
    viewModel: SeriesViewModel,
    playerManager: NexoraPlayerManager,
    adManager: NexoraAdManager,
    onBack: () -> Unit
) {
    val detailState by viewModel.detailState.collectAsState()
    val isRewardedReady by adManager.isRewardedReady.collectAsState()
    var currentEpisodeId by remember(initialEpisodeId) { mutableStateOf(initialEpisodeId) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val activity = context as? Activity

    LaunchedEffect(seriesId) {
        if (detailState !is UiState.Success || (detailState as UiState.Success).data.series.id != seriesId) {
            viewModel.loadSeriesDetail(seriesId)
        }
    }

    val successData = (detailState as? UiState.Success)?.data
    val episodes = successData?.episodes.orEmpty()
    val currentIndex = episodes.indexOfFirst { it.id == currentEpisodeId }.coerceAtLeast(0)
    val currentEpisode = episodes.getOrNull(currentIndex)
    val prevEpisode = episodes.getOrNull(currentIndex - 1)
    val nextEpisode = episodes.getOrNull(currentIndex + 1)

    // Periodic progress sync while playing episode
    LaunchedEffect(currentEpisode?.id) {
        val ep = currentEpisode ?: return@LaunchedEffect
        while (true) {
            delay(5_000)
            val pos = playerManager.currentPositionMs()
            val dur = playerManager.durationMs().takeIf { it > 0 } ?: (ep.durationSeconds * 1000L)
            if (pos > 0L) {
                viewModel.saveEpisodeProgress(
                    seriesId = seriesId,
                    episodeId = ep.id,
                    progressMs = pos,
                    durationMs = dur,
                    completed = dur > 0L && pos >= (dur * 0.9f)
                )
            }
        }
    }

    DisposableEffect(currentEpisode?.id) {
        onDispose {
            currentEpisode?.let { ep ->
                val pos = playerManager.currentPositionMs()
                val dur = playerManager.durationMs().takeIf { it > 0 } ?: (ep.durationSeconds * 1000L)
                viewModel.saveEpisodeProgress(
                    seriesId = seriesId,
                    episodeId = ep.id,
                    progressMs = pos,
                    durationMs = dur,
                    completed = dur > 0L && pos >= (dur * 0.9f)
                )
            }
            playerManager.pause()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = successData?.series?.title ?: "Episódio",
                        maxLines = 1
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(9f / 12f)
                    .background(Color.Black)
            ) {
                if (currentEpisode != null) {
                    val resumePos = if (successData?.continueEpisodeId == currentEpisode.id) {
                        successData.continuePositionMs
                    } else 0L

                    NexoraVideoPlayerSurface(
                        videoUrl = currentEpisode.videoUrl,
                        coverUrl = currentEpisode.thumbnailUrl,
                        isActive = true,
                        autoPlay = true,
                        repeatOne = false,
                        useBuiltInController = true,
                        fillCrop = false,
                        startPositionMs = resumePos,
                        playerManager = playerManager,
                        onEnded = {
                            viewModel.saveEpisodeProgress(
                                seriesId = seriesId,
                                episodeId = currentEpisode.id,
                                progressMs = currentEpisode.durationSeconds * 1000L,
                                durationMs = currentEpisode.durationSeconds * 1000L,
                                completed = true
                            )
                            nextEpisode?.let { next ->
                                adManager.maybeShowNaturalTransitionAd(activity) {
                                    currentEpisodeId = next.id
                                }
                            }
                        }
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentEpisode != null) {
                    Text(
                        text = "Episódio ${currentEpisode.episodeNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = NexoraCrimson,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = currentEpisode.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (currentEpisode.description.isNotBlank()) {
                        Text(
                            text = currentEpisode.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { prevEpisode?.let { currentEpisodeId = it.id } },
                        enabled = prevEpisode != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.SkipPrevious, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Anterior")
                    }

                    Button(
                        onClick = {
                            nextEpisode?.let { next ->
                                adManager.maybeShowNaturalTransitionAd(activity) {
                                    currentEpisodeId = next.id
                                }
                            }
                        },
                        enabled = nextEpisode != null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Próximo ep.")
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Filled.SkipNext, contentDescription = null)
                    }
                }

                // Espaço opcional de anúncio recompensado (sem gating e sem incentivo artificial)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VolunteerActivism,
                                contentDescription = null,
                                tint = NexoraGold
                            )
                            Text(
                                text = "Apoio opcional ao criador",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Text(
                            text = "O NEXORA é 100% gratuito. Se desejar, você pode assistir a um anúncio opcional para apoiar esta produção.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                adManager.showOptionalRewardedAd(
                                    activity = activity,
                                    onRewardEarned = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Obrigado por apoiar o criador no NEXORA!")
                                        }
                                    },
                                    onUnavailable = {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Anúncio de teste carregando. Tente em alguns segundos.")
                                        }
                                    }
                                )
                            }
                        ) {
                            Text(
                                text = if (isRewardedReady) "Assistir anúncio opcional" else "Carregar anúncio opcional",
                                color = NexoraCyan
                            )
                        }
                    }
                }
            }
        }
    }
}
