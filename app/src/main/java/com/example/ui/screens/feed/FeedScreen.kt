package com.example.ui.screens.feed

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.ads.NexoraAdManager
import com.example.core.ads.NexoraFeedBetweenContentAdSlide
import com.example.core.media.NexoraPlayerManager
import com.example.domain.model.UiState
import com.example.domain.model.VideoItem
import com.example.ui.components.NexoraAvatar
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.NexoraErrorState
import com.example.ui.components.NexoraOriginalBadge
import com.example.ui.components.NexoraVideoPlayerSurface
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.formatCount
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.NexoraGold
import com.example.ui.theme.ObsidianBlack

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedScreen(
    viewModel: FeedViewModel,
    playerManager: NexoraPlayerManager,
    adManager: NexoraAdManager,
    onOpenCreator: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUpload: () -> Unit
) {
    val feedState by viewModel.feedState.collectAsState()
    val onlyFollowing by viewModel.onlyFollowing.collectAsState()
    val settings by viewModel.userSettings.collectAsState()
    val playbackState by playerManager.playbackState.collectAsState()
    val commentsState by viewModel.comments.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var commentSheetVideo by remember { mutableStateOf<VideoItem?>(null) }
    var reportTargetVideo by remember { mutableStateOf<VideoItem?>(null) }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(settings) {
        playerManager.configureSettings(settings.cacheLimitMb, settings.dataSaverMode)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                playerManager.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            playerManager.pause()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (val state = feedState) {
                UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = NexoraCrimson)
                    }
                }

                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        NexoraErrorState(
                            message = state.message,
                            onRetry = { viewModel.loadFeed(refresh = true) }
                        )
                    }
                }

                is UiState.Success -> {
                    val entries = state.data
                    if (entries.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            NexoraEmptyState(
                                title = if (onlyFollowing) "Nenhum vídeo de quem você segue" else "O palco NEXORA está pronto",
                                subtitle = if (onlyFollowing) {
                                    "Siga criadores na aba Para você ou Descobrir para preencher este feed."
                                } else {
                                    "Publique o primeiro vídeo curto ou série vertical na plataforma."
                                },
                                actionLabel = if (onlyFollowing) "Ver Para você" else "Publicar vídeo",
                                onAction = {
                                    if (onlyFollowing) viewModel.toggleFeedFilter(false) else onOpenUpload()
                                }
                            )
                        }
                    } else {
                        val pagerState = rememberPagerState(pageCount = { entries.size })

                        LaunchedEffect(pagerState.settledPage, entries.size) {
                            viewModel.loadMoreIfNeeded(pagerState.settledPage, entries.size)
                            val entry = entries.getOrNull(pagerState.settledPage)
                            if (entry is FeedEntry.VideoEntry) {
                                viewModel.onVideoWatched(
                                    video = entry.video,
                                    progressMs = playerManager.currentPositionMs(),
                                    durationMs = entry.video.durationSeconds * 1000L
                                )
                            } else {
                                playerManager.pause()
                            }
                        }

                        VerticalPager(
                            state = pagerState,
                            beyondViewportPageCount = 0,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("feed_vertical_pager")
                        ) { page ->
                            when (val entry = entries[page]) {
                                is FeedEntry.NativeAdEntry -> {
                                    NexoraFeedBetweenContentAdSlide(adManager = adManager)
                                }

                                is FeedEntry.VideoEntry -> {
                                    val video = entry.video
                                    val isCurrentActive = pagerState.settledPage == page

                                    Box(modifier = Modifier.fillMaxSize()) {
                                        NexoraVideoPlayerSurface(
                                            videoUrl = video.videoUrl,
                                            coverUrl = video.coverUrl,
                                            isActive = isCurrentActive,
                                            autoPlay = settings.autoPlay && !settings.dataSaverMode,
                                            repeatOne = true,
                                            fillCrop = true,
                                            playerManager = playerManager,
                                            onDoubleTapLike = { viewModel.toggleLike(video, forceLikeOnly = true) }
                                        )

                                        // Bottom readability gradient
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(280.dp)
                                                .align(Alignment.BottomCenter)
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))
                                                    )
                                                )
                                        )

                                        // Right Interaction Rail
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 12.dp, bottom = 24.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.BottomCenter) {
                                                NexoraAvatar(
                                                    avatarUrl = video.creator?.avatarUrl,
                                                    displayName = video.creator?.displayName ?: "Criador",
                                                    size = 48.dp,
                                                    isVerified = video.creator?.isVerified == true,
                                                    onClick = { onOpenCreator(video.creatorId) }
                                                )
                                                if (!video.isFollowingCreator) {
                                                    Surface(
                                                        shape = CircleShape,
                                                        color = NexoraCrimson,
                                                        modifier = Modifier
                                                            .size(20.dp)
                                                            .clickable { viewModel.toggleFollow(video.creatorId, false) }
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Add,
                                                            contentDescription = "Seguir criador",
                                                            tint = Color.White,
                                                            modifier = Modifier.padding(2.dp)
                                                        )
                                                    }
                                                }
                                            }

                                            FeedActionIcon(
                                                icon = if (video.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                                label = formatCount(video.likesCount),
                                                tint = if (video.isLiked) NexoraCrimson else Color.White,
                                                tag = "feed_like_button",
                                                onClick = { viewModel.toggleLike(video) }
                                            )

                                            FeedActionIcon(
                                                icon = Icons.Outlined.ChatBubbleOutline,
                                                label = formatCount(video.commentsCount),
                                                tint = Color.White,
                                                tag = "feed_comment_button",
                                                onClick = {
                                                    commentSheetVideo = video
                                                    viewModel.openComments(video.id)
                                                }
                                            )

                                            FeedActionIcon(
                                                icon = if (video.isFavorited) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                                label = formatCount(video.favoritesCount),
                                                tint = if (video.isFavorited) NexoraGold else Color.White,
                                                tag = "feed_favorite_button",
                                                onClick = { viewModel.toggleFavorite(video) }
                                            )

                                            FeedActionIcon(
                                                icon = Icons.Outlined.Share,
                                                label = "Enviar",
                                                tint = Color.White,
                                                tag = "feed_share_button",
                                                onClick = {
                                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "text/plain"
                                                        putExtra(
                                                            Intent.EXTRA_TEXT,
                                                            "Assista \"${video.title}\" no NEXORA: ${video.videoUrl}"
                                                        )
                                                    }
                                                    context.startActivity(Intent.createChooser(sendIntent, "Compartilhar vídeo"))
                                                }
                                            )

                                            var menuExpanded by remember { mutableStateOf(false) }
                                            Box {
                                                IconButton(onClick = { menuExpanded = true }) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.MoreVert,
                                                        contentDescription = "Mais opções",
                                                        tint = Color.White
                                                    )
                                                }
                                                DropdownMenu(
                                                    expanded = menuExpanded,
                                                    onDismissRequest = { menuExpanded = false }
                                                ) {
                                                    DropdownMenuItem(
                                                        text = { Text("Denunciar vídeo") },
                                                        leadingIcon = { Icon(Icons.Outlined.Flag, contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            reportTargetVideo = video
                                                        }
                                                    )
                                                    DropdownMenuItem(
                                                        text = { Text("Bloquear criador") },
                                                        leadingIcon = { Icon(Icons.Outlined.PersonOff, contentDescription = null) },
                                                        onClick = {
                                                            menuExpanded = false
                                                            viewModel.blockCreator(video.creatorId)
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        // Bottom Video Metadata Overlay
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth(0.78f)
                                                .padding(start = 16.dp, bottom = 24.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (video.isOriginal) {
                                                NexoraOriginalBadge()
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = "@${video.creator?.username ?: "criador"}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable { onOpenCreator(video.creatorId) }
                                                )
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = Color.White.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = video.category,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = NexoraCyan,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Text(
                                                text = video.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            if (video.caption.isNotBlank()) {
                                                Text(
                                                    text = video.caption,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.White.copy(alpha = 0.88f),
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            if (video.hashtags.isNotEmpty()) {
                                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    video.hashtags.take(4).forEach { tag ->
                                                        Text(
                                                            text = "#$tag",
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = NexoraCyan
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Floating Top Bar over Feed
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "NEXORA",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(
                        onClick = { viewModel.toggleFeedFilter(false) },
                        modifier = Modifier.testTag("feed_tab_for_you")
                    ) {
                        Text(
                            text = "Para você",
                            color = if (!onlyFollowing) Color.White else Color.White.copy(alpha = 0.55f),
                            fontWeight = if (!onlyFollowing) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                    TextButton(
                        onClick = { viewModel.toggleFeedFilter(true) },
                        modifier = Modifier.testTag("feed_tab_following")
                    ) {
                        Text(
                            text = "Seguindo",
                            color = if (onlyFollowing) Color.White else Color.White.copy(alpha = 0.55f),
                            fontWeight = if (onlyFollowing) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }

                Row {
                    IconButton(
                        onClick = { playerManager.setMuted(!playbackState.isMuted) },
                        modifier = Modifier.testTag("feed_mute_button")
                    ) {
                        Icon(
                            imageVector = if (playbackState.isMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = "Alternar áudio",
                            tint = Color.White
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("feed_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notificações",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }

    // Comments Bottom Sheet
    commentSheetVideo?.let { targetVideo ->
        var newComment by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { commentSheetVideo = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Comentários (${targetVideo.commentsCount})",
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(12.dp))

                when (val cState = commentsState) {
                    UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    is UiState.Error -> {
                        Text(
                            text = cState.message,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = 16.dp)
                        )
                    }

                    is UiState.Success -> {
                        if (cState.data.isEmpty()) {
                            Text(
                                text = "Nenhum comentário ainda. Seja o primeiro a comentar!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(cState.data, key = { it.id }) { comment ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        NexoraAvatar(
                                            avatarUrl = comment.author?.avatarUrl,
                                            displayName = comment.author?.displayName ?: "Usuário",
                                            size = 34.dp
                                        )
                                        Column {
                                            Text(
                                                text = "@${comment.author?.username ?: "usuario"}",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = comment.content,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newComment,
                        onValueChange = { newComment = it },
                        placeholder = { Text("Escreva um comentário...") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    IconButton(
                        onClick = {
                            if (newComment.isNotBlank()) {
                                viewModel.postComment(targetVideo.id, newComment)
                                newComment = ""
                            }
                        },
                        modifier = Modifier.testTag("send_comment_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar comentário",
                            tint = NexoraCrimson
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    reportTargetVideo?.let { targetVideo ->
        ReportContentDialog(
            targetLabel = "vídeo",
            onDismiss = { reportTargetVideo = null },
            onSubmit = { reason, details ->
                viewModel.reportVideo(targetVideo.id, reason, details)
                reportTargetVideo = null
            }
        )
    }
}

@Composable
private fun FeedActionIcon(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag(tag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
