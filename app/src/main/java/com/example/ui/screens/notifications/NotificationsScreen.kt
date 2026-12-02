package com.example.ui.screens.notifications

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.repository.SocialRepository
import com.example.domain.model.NotificationItem
import com.example.domain.model.UiState
import com.example.ui.components.NexoraAvatar
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.NexoraErrorState
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(
    socialRepository: SocialRepository,
    onBack: () -> Unit
) {
    var state by remember { mutableStateOf<UiState<List<NotificationItem>>>(UiState.Loading) }
    val scope = rememberCoroutineScope()

    fun load() {
        scope.launch {
            state = UiState.Loading
            socialRepository.getNotifications()
                .onSuccess { state = UiState.Success(it) }
                .onFailure { state = UiState.Error(it.message ?: "Erro ao carregar notificações.") }
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        containerColor = ObsidianBlack,
        topBar = {
            TopAppBar(
                title = { Text("Notificações") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Voltar")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            socialRepository.markAllNotificationsRead()
                            val current = (state as? UiState.Success)?.data.orEmpty()
                            state = UiState.Success(current.map { it.copy(isRead = true) })
                        }
                    }) {
                        Icon(Icons.Outlined.DoneAll, contentDescription = "Marcar todas como lidas")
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
            when (val current = state) {
                UiState.Loading -> {
                    CircularProgressIndicator(color = NexoraCrimson, modifier = Modifier.align(Alignment.Center))
                }

                is UiState.Error -> {
                    NexoraErrorState(
                        message = current.message,
                        onRetry = { load() },
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is UiState.Success -> {
                    if (current.data.isEmpty()) {
                        NexoraEmptyState(
                            title = "Tudo em dia",
                            subtitle = "Curtidas, comentários, novos seguidores e episódios aparecem aqui.",
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(current.data, key = { it.id }) { item ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (item.isRead) {
                                            MaterialTheme.colorScheme.surface
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            scope.launch {
                                                socialRepository.markNotificationRead(item.id)
                                                val list = (state as? UiState.Success)?.data.orEmpty()
                                                state = UiState.Success(
                                                    list.map { if (it.id == item.id) it.copy(isRead = true) else it }
                                                )
                                            }
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        NexoraAvatar(
                                            avatarUrl = item.actor?.avatarUrl,
                                            displayName = item.actor?.displayName ?: "NEXORA",
                                            size = 40.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "@${item.actor?.username ?: "nexora"} ${item.message}",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            if (!item.isRead) {
                                                Text(
                                                    text = "Nova",
                                                    style = MaterialTheme.typography.labelSmall,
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
}
