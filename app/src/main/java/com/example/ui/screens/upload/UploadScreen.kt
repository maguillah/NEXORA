package com.example.ui.screens.upload

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.config.NexoraConfig
import com.example.core.media.MediaValidationHelper
import com.example.ui.components.NexoraEmptyState
import com.example.ui.components.formatDuration
import com.example.ui.theme.NexoraCrimson
import com.example.ui.theme.NexoraCyan
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.SuccessMint

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UploadScreen(
    viewModel: UploadViewModel,
    preselectedSeriesId: String? = null,
    onRequireAuth: () -> Unit,
    onPublished: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(preselectedSeriesId) {
        viewModel.refreshAuthAndSeries(preselectedSeriesId)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onVideoPicked(context, it) }
    }

    val coverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.onCoverPicked(context, it) }
    }

    Scaffold(containerColor = ObsidianBlack) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(bottom = innerPadding.calculateBottomPadding())
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Estúdio NEXORA",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            if (!state.isAuthenticated) {
                NexoraEmptyState(
                    title = "Conecte-se para publicar",
                    subtitle = "Envie vídeos curtos, capas e episódios das suas séries verticais diretamente para o Supabase Storage.",
                    actionLabel = "Entrar ou criar conta",
                    onAction = onRequireAuth
                )
            } else {
                TabRow(
                    selectedTabIndex = if (state.mode == PublishMode.SHORT_VIDEO) 0 else 1,
                    containerColor = Color.Transparent,
                    contentColor = NexoraCrimson
                ) {
                    Tab(
                        selected = state.mode == PublishMode.SHORT_VIDEO,
                        onClick = { viewModel.setMode(PublishMode.SHORT_VIDEO) },
                        text = { Text("Vídeo Curto") }
                    )
                    Tab(
                        selected = state.mode == PublishMode.SERIES_EPISODE,
                        onClick = { viewModel.setMode(PublishMode.SERIES_EPISODE) },
                        text = { Text("Episódio de Série") }
                    )
                }

                // Limits info card
                val limits = NexoraConfig.defaultUploadLimits
                val maxMb = if (state.mode == PublishMode.SHORT_VIDEO) {
                    limits.maxShortVideoSizeBytes / (1024 * 1024)
                } else {
                    limits.maxEpisodeSizeBytes / (1024 * 1024)
                }
                val maxSec = if (state.mode == PublishMode.SHORT_VIDEO) {
                    limits.maxShortVideoDurationSeconds
                } else {
                    limits.maxEpisodeDurationSeconds
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = "Limites configurados: até $maxMb MB e ${formatDuration(maxSec)} (MP4, MOV ou WebM).",
                        style = MaterialTheme.typography.bodySmall,
                        color = NexoraCyan,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                // Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        enabled = !state.isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Outlined.VideoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.selectedVideo != null) "Trocar vídeo" else "Selecionar vídeo")
                    }

                    OutlinedButton(
                        onClick = {
                            coverPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !state.isUploading,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("pick_cover_button")
                    ) {
                        Icon(Icons.Outlined.Image, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (state.selectedCover != null) "Trocar capa" else "Capa (opcional)")
                    }
                }

                state.selectedVideo?.let { video ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Vídeo selecionado: ${video.fileName}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Tamanho: ${MediaValidationHelper.formatFileSizeMb(video.sizeBytes)} • Duração: ${formatDuration(video.durationSeconds)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (video.isValid) SuccessMint else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                state.selectedCover?.let { cover ->
                    Text(
                        text = "Capa: ${cover.fileName} (${MediaValidationHelper.formatFileSizeMb(cover.sizeBytes)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessMint
                    )
                }

                if (state.mode == PublishMode.SERIES_EPISODE) {
                    if (state.mySeries.isEmpty()) {
                        Text(
                            text = "Você ainda não criou nenhuma série. Crie uma série na aba Séries para publicar episódios.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    } else {
                        Text("Selecione a série", style = MaterialTheme.typography.labelLarge)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            state.mySeries.forEach { s ->
                                FilterChip(
                                    selected = state.selectedSeriesId == s.id,
                                    onClick = { viewModel.selectSeries(s.id) },
                                    label = { Text(s.title) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = state.episodeNumberText,
                            onValueChange = viewModel::updateEpisodeNumber,
                            label = { Text("Número do episódio") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = state.title,
                    onValueChange = viewModel::updateTitle,
                    label = {
                        Text(if (state.mode == PublishMode.SHORT_VIDEO) "Título do vídeo" else "Título do episódio")
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input")
                )

                OutlinedTextField(
                    value = state.caption,
                    onValueChange = viewModel::updateCaption,
                    label = {
                        Text(if (state.mode == PublishMode.SHORT_VIDEO) "Legenda / descrição" else "Sinopse do episódio")
                    },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_caption_input")
                )

                if (state.mode == PublishMode.SHORT_VIDEO) {
                    OutlinedTextField(
                        value = state.hashtagsText,
                        onValueChange = viewModel::updateHashtags,
                        label = { Text("Hashtags (ex: dorama, suspense, bastidores)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("Categoria", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        NexoraConfig.categories.forEach { cat ->
                            FilterChip(
                                selected = state.selectedCategory == cat,
                                onClick = { viewModel.selectCategory(cat) },
                                label = { Text(cat) }
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { viewModel.toggleOriginal(!state.isOriginal) }
                    ) {
                        Checkbox(
                            checked = state.isOriginal,
                            onCheckedChange = viewModel::toggleOriginal
                        )
                        Text("Marcar como Produção Original NEXORA")
                    }
                }

                if (state.isUploading) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.uploadProgress },
                            color = NexoraCrimson,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                        )
                        Text(
                            text = "Enviando para o Supabase Storage (${(state.uploadProgress * 100).toInt()}%)...",
                            style = MaterialTheme.typography.bodySmall,
                            color = NexoraCyan
                        )
                    }
                }

                state.errorMessage?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                state.successMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessMint
                    )
                }

                Button(
                    onClick = { viewModel.publish(context, onPublished) },
                    enabled = !state.isUploading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("upload_publish_button")
                ) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.isUploading) "Publicando..." else "Publicar no NEXORA",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
