package com.example.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.config.NexoraConfig
import com.example.core.media.NexoraPlayerManager
import com.example.data.repository.AuthRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.UserSettings
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.ObsidianBlack
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    authRepository: AuthRepository,
    socialRepository: SocialRepository,
    playerManager: NexoraPlayerManager,
    onBack: () -> Unit,
    onOpenAuth: () -> Unit
) {
    val settings by authRepository.settingsFlow.collectAsState(initial = UserSettings())
    val session by authRepository.sessionFlow.collectAsState(initial = null)
    var blockedUsers by remember { mutableStateOf<List<BlockedUserItem>>(emptyList()) }
    var cacheUsageMb by remember { mutableFloatStateOf(playerManager.getCacheUsageMb()) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        blockedUsers = socialRepository.getBlockedUsers().getOrDefault(emptyList())
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Configurações") },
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Reprodução e Desempenho
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Reprodução e Memória", style = MaterialTheme.typography.titleMedium)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reprodução automática no feed", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Inicia o vídeo ativo automaticamente ao rolar.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoPlay,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    authRepository.updateSettings(enabled, settings.dataSaverMode, settings.cacheLimitMb)
                                }
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo economia de dados & RAM", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Reduz pré-carregamento em aparelhos com memória limitada.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.dataSaverMode,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    authRepository.updateSettings(settings.autoPlay, enabled, settings.cacheLimitMb)
                                    playerManager.configureSettings(settings.cacheLimitMb, enabled)
                                }
                            }
                        )
                    }

                    Text("Limite do cache de vídeo (LRU)", style = MaterialTheme.typography.bodyMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(50, 150, 300).forEach { limitMb ->
                            FilterChip(
                                selected = settings.cacheLimitMb == limitMb,
                                onClick = {
                                    scope.launch {
                                        authRepository.updateSettings(settings.autoPlay, settings.dataSaverMode, limitMb)
                                        playerManager.configureSettings(limitMb, settings.dataSaverMode)
                                    }
                                },
                                label = { Text("$limitMb MB") }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = String.format("Uso atual do cache: %.1f MB", cacheUsageMb),
                            style = MaterialTheme.typography.bodySmall,
                            color = NexoraCyan
                        )
                        OutlinedButton(
                            onClick = {
                                playerManager.clearCache()
                                cacheUsageMb = playerManager.getCacheUsageMb()
                                scope.launch { snackbarHostState.showSnackbar("Cache de vídeos limpo.") }
                            }
                        ) {
                            Text("Limpar cache")
                        }
                    }
                }
            }

            // Moderação & Contas Bloqueadas
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Usuários Bloqueados", style = MaterialTheme.typography.titleMedium)
                    if (blockedUsers.isEmpty()) {
                        Text(
                            text = "Nenhuma conta bloqueada no momento.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        blockedUsers.forEach { blocked ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "@${blocked.blockedProfile?.username ?: blocked.blockedId.take(8)}",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(
                                    onClick = {
                                        scope.launch {
                                            socialRepository.unblockUser(blocked.blockedId)
                                                .onSuccess {
                                                    blockedUsers = blockedUsers.filterNot { it.blockedId == blocked.blockedId }
                                                    snackbarHostState.showSnackbar("Usuário desbloqueado.")
                                                }
                                        }
                                    }
                                ) {
                                    Text("Desbloquear")
                                }
                            }
                        }
                    }
                }
            }

            // Conta e Integração
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Conta e Backend", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (session != null) "Conectado como ${session?.email}" else "Navegando sem conta conectada",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Supabase: ${NexoraConfig.supabaseUrl} (${if (NexoraConfig.isSupabaseConfigured) "Chave pública configurada" else "Aguardando SUPABASE_ANON_KEY"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexoraCyan
                    )
                    Text(
                        text = "Monetização gratuita: AdMob em modo de teste para desenvolvimento.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (session != null) {
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    authRepository.signOut()
                                    onOpenAuth()
                                }
                            }
                        ) {
                            Text("Encerrar sessão")
                        }
                    } else {
                        OutlinedButton(onClick = onOpenAuth) {
                            Text("Entrar / Cadastrar")
                        }
                    }
                }
            }
        }
    }
}
