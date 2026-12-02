package com.example.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.domain.model.UiState
import com.example.domain.model.VideoItem
import com.example.ui.components.NexoraAvatar
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.NexoraErrorState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.formatCount
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.ObsidianBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    creatorId: String? = null,
    viewModel: ProfileViewModel,
    onBack: (() -> Unit)? = null,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAuth: () -> Unit,
    onOpenSeries: (String) -> Unit
) {
    val profileState by viewModel.profileState.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(creatorId) {
        if (creatorId == null) {
            viewModel.loadOwnProfile()
        } else {
            viewModel.loadCreatorProfile(creatorId)
        }
    }

    LaunchedEffect(toastMessage) {
        toastMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearToast()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (creatorId == null) "Meu Perfil" else "Perfil do Criador") },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                        }
                    }
                },
                actions = {
                    if (creatorId == null) {
                        IconButton(onClick = onOpenNotifications, modifier = Modifier.testTag("profile_notifications_button")) {
                            Icon(Icons.Outlined.Notifications, contentDescription = "Notificações")
                        }
                        IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_button")) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Configurações")
                        }
                    } else {
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Outlined.Flag, contentDescription = "Denunciar perfil")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = ObsidianBlack,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = profileState) {
                UiState.Loading -> {
                    CircularProgressIndicator(color = NexoraCrimson, modifier = Modifier.align(Alignment.Center))
                }

                is UiState.Error -> {
                    NexoraErrorState(
                        message = state.message,
                        onRetry = {
                            if (creatorId == null) viewModel.loadOwnProfile() else viewModel.loadCreatorProfile(creatorId)
                        },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is UiState.Success -> {
                    val data = state.data
                    if (data == null) {
                        NexoraEmptyState(
                            title = "Entre na sua conta NEXORA",
                            subtitle = "Gerencie seus vídeos, favoritos, séries e histórico de visualização.",
                            actionLabel = "Entrar ou cadastrar",
                            onAction = onOpenAuth,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        val profile = data.profile
                        val tabs = if (data.isOwnProfile) {
                            listOf("Vídeos (${data.videos.size})", "Favoritos (${data.favorites.size})", "Histórico (${data.history.size})")
                        } else {
                            listOf("Vídeos (${data.videos.size})", "Séries (${data.series.size})")
                        }

                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    NexoraAvatar(
                                        avatarUrl = profile.avatarUrl,
                                        displayName = profile.displayName,
                                        size = 86.dp,
                                        isVerified = profile.isVerified
                                    )
                                    Text(
                                        text = profile.displayName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = NexoraCyan
                                    )
                                    if (profile.bio.isNotBlank()) {
                                        Text(
                                            text = profile.bio,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        StatItem("Seguidores", formatCount(profile.followersCount))
                                        StatItem("Seguindo", formatCount(profile.followingCount))
                                        StatItem("Curtidas", formatCount(profile.likesReceivedCount))
                                    }

                                    if (data.isOwnProfile) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            OutlinedButton(onClick = { showEditDialog = true }) {
                                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Editar perfil", modifier = Modifier.padding(start = 6.dp))
                                            }
                                            OutlinedButton(onClick = { viewModel.signOut(onOpenAuth) }) {
                                                Text("Sair")
                                            }
                                        }
                                    } else {
                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Button(
                                                onClick = {
                                                    viewModel.toggleFollowCreator(profile.id, data.isFollowing)
                                                }
                                            ) {
                                                Text(if (data.isFollowing) "Seguindo" else "Seguir")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.blockUser(profile.id) { onBack?.invoke() }
                                                }
                                            ) {
                                                Icon(Icons.Outlined.PersonOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Text("Bloquear", modifier = Modifier.padding(start = 6.dp))
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                TabRow(
                                    selectedTabIndex = selectedTab.coerceAtMost(tabs.lastIndex),
                                    containerColor = Color.Transparent,
                                    contentColor = NexoraCrimson
                                ) {
                                    tabs.forEachIndexed { index, title ->
                                        Tab(
                                            selected = selectedTab == index,
                                            onClick = { selectedTab = index },
                                            text = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                                        )
                                    }
                                }
                            }

                            when {
                                selectedTab == 0 -> {
                                    if (data.videos.isEmpty()) {
                                        item {
                                            NexoraEmptyState(
                                                title = "Sem vídeos publicados",
                                                subtitle = "Os vídeos publicados por esta conta aparecerão aqui."
                                            )
                                        }
                                    } else {
                                        items(data.videos.chunked(2)) { pair ->
                                            VideoPairRow(pair)
                                        }
                                    }
                                }

                                data.isOwnProfile && selectedTab == 1 -> {
                                    if (data.favorites.isEmpty()) {
                                        item {
                                            NexoraEmptyState(
                                                title = "Nenhum favorito salvo",
                                                subtitle = "Toque no ícone de marcador nos vídeos para salvá-los aqui."
                                            )
                                        }
                                    } else {
                                        items(data.favorites.chunked(2)) { pair ->
                                            VideoPairRow(pair)
                                        }
                                    }
                                }

                                data.isOwnProfile && selectedTab == 2 -> {
                                    if (data.history.isEmpty()) {
                                        item {
                                            NexoraEmptyState(
                                                title = "Histórico vazio",
                                                subtitle = "Vídeos e episódios assistidos serão listados aqui."
                                            )
                                        }
                                    } else {
                                        item {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                TextButton(onClick = viewModel::clearHistory) {
                                                    Icon(Icons.Outlined.DeleteSweep, contentDescription = null)
                                                    Text("Limpar histórico", modifier = Modifier.padding(start = 4.dp))
                                                }
                                            }
                                        }
                                        items(data.history, key = { it.id }) { h ->
                                            Card(
                                                shape = RoundedCornerShape(14.dp),
                                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        h.seriesId?.let { onOpenSeries(it) }
                                                    }
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = h.series?.title ?: h.video?.title ?: "Conteúdo assistido",
                                                        style = MaterialTheme.typography.titleMedium
                                                    )
                                                    h.episode?.let { ep ->
                                                        Text(
                                                            text = "Episódio ${ep.episodeNumber}: ${ep.title}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = NexoraCyan
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    items(data.series, key = { it.id }) { s ->
                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onOpenSeries(s.id) }
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text(s.title, style = MaterialTheme.typography.titleMedium)
                                                Text(
                                                    "${s.formatType} • ${s.totalEpisodes} episódios",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NexoraCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (showEditDialog) {
                            EditProfileDialog(
                                initialDisplayName = profile.displayName,
                                initialBio = profile.bio,
                                onDismiss = { showEditDialog = false },
                                onSave = { name, bio ->
                                    viewModel.updateProfile(name, bio)
                                    showEditDialog = false
                                }
                            )
                        }

                        if (showReportDialog) {
                            ReportContentDialog(
                                targetLabel = "perfil",
                                onDismiss = { showReportDialog = false },
                                onSubmit = { reason, details ->
                                    viewModel.reportUser(profile.id, reason, details)
                                    showReportDialog = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun VideoPairRow(pair: List<VideoItem>) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        pair.forEach { video ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.weight(1f)
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(9f / 12f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (!video.coverUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = video.coverUrl,
                                contentDescription = video.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        }
        if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun EditProfileDialog(
    initialDisplayName: String,
    initialBio: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialDisplayName) }
    var bio by remember { mutableStateOf(initialBio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Editar perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Nome de exibição") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Biografia") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, bio) }) {
                Text("Salvar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
