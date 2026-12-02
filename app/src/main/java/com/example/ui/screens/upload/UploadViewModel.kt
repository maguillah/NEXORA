package com.example.ui.screens.upload

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.config.NexoraConfig
import com.example.core.media.MediaValidationHelper
import com.example.data.repository.AuthRepository
import com.example.data.repository.SeriesRepository
import com.example.data.repository.VideoRepository
import com.example.domain.model.MediaValidationResult
import com.example.domain.model.SeriesItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PublishMode {
    SHORT_VIDEO, SERIES_EPISODE
}

data class UploadUiState(
    val mode: PublishMode = PublishMode.SHORT_VIDEO,
    val title: String = "",
    val caption: String = "",
    val hashtagsText: String = "",
    val selectedCategory: String = NexoraConfig.categories.first(),
    val isOriginal: Boolean = false,
    val selectedSeriesId: String? = null,
    val episodeNumberText: String = "1",
    val mySeries: List<SeriesItem> = emptyList(),
    val selectedVideo: MediaValidationResult? = null,
    val selectedCover: MediaValidationResult? = null,
    val isUploading: Boolean = false,
    val uploadProgress: Float = 0f,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isAuthenticated: Boolean = false
)

class UploadViewModel(
    private val videoRepository: VideoRepository,
    private val seriesRepository: SeriesRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(UploadUiState())
    val uiState: StateFlow<UploadUiState> = _uiState.asStateFlow()

    init {
        refreshAuthAndSeries()
    }

    fun refreshAuthAndSeries(preselectedSeriesId: String? = null) {
        viewModelScope.launch {
            val session = authRepository.currentSession()
            val seriesList = if (session != null) {
                seriesRepository.getSeriesList().getOrDefault(emptyList())
                    .filter { it.creatorId == session.userId }
            } else {
                emptyList()
            }
            _uiState.value = _uiState.value.copy(
                isAuthenticated = session != null,
                mySeries = seriesList,
                mode = if (preselectedSeriesId != null) PublishMode.SERIES_EPISODE else _uiState.value.mode,
                selectedSeriesId = preselectedSeriesId ?: _uiState.value.selectedSeriesId ?: seriesList.firstOrNull()?.id
            )
        }
    }

    fun setMode(mode: PublishMode) {
        _uiState.value = _uiState.value.copy(mode = mode, errorMessage = null, successMessage = null)
    }

    fun updateTitle(value: String) {
        _uiState.value = _uiState.value.copy(title = value, errorMessage = null)
    }

    fun updateCaption(value: String) {
        _uiState.value = _uiState.value.copy(caption = value, errorMessage = null)
    }

    fun updateHashtags(value: String) {
        _uiState.value = _uiState.value.copy(hashtagsText = value)
    }

    fun selectCategory(category: String) {
        _uiState.value = _uiState.value.copy(selectedCategory = category)
    }

    fun toggleOriginal(isOriginal: Boolean) {
        _uiState.value = _uiState.value.copy(isOriginal = isOriginal)
    }

    fun selectSeries(seriesId: String) {
        val nextEp = (_uiState.value.mySeries.firstOrNull { it.id == seriesId }?.totalEpisodes ?: 0) + 1
        _uiState.value = _uiState.value.copy(
            selectedSeriesId = seriesId,
            episodeNumberText = nextEp.toString()
        )
    }

    fun updateEpisodeNumber(value: String) {
        _uiState.value = _uiState.value.copy(episodeNumberText = value.filter { it.isDigit() })
    }

    fun onVideoPicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            val isEpisode = _uiState.value.mode == PublishMode.SERIES_EPISODE
            val validation = MediaValidationHelper.validateVideo(context, uri, isEpisode)
            _uiState.value = _uiState.value.copy(
                selectedVideo = validation,
                errorMessage = validation.errorMessage,
                successMessage = null
            )
        }
    }

    fun onCoverPicked(context: Context, uri: Uri) {
        viewModelScope.launch {
            val validation = MediaValidationHelper.validateImage(context, uri)
            _uiState.value = _uiState.value.copy(
                selectedCover = if (validation.isValid) validation else null,
                errorMessage = validation.errorMessage
            )
        }
    }

    fun publish(context: Context, onPublished: () -> Unit) {
        val state = _uiState.value
        val video = state.selectedVideo
        if (!state.isAuthenticated) {
            _uiState.value = state.copy(errorMessage = "Entre na sua conta antes de publicar.")
            return
        }
        if (state.title.trim().length < 2) {
            _uiState.value = state.copy(errorMessage = "Informe um título para a publicação.")
            return
        }
        if (video == null || !video.isValid) {
            _uiState.value = state.copy(errorMessage = video?.errorMessage ?: "Selecione um vídeo válido.")
            return
        }
        if (state.mode == PublishMode.SERIES_EPISODE && state.selectedSeriesId == null) {
            _uiState.value = state.copy(errorMessage = "Crie ou selecione uma série primeiro.")
            return
        }

        viewModelScope.launch {
            _uiState.value = state.copy(isUploading = true, uploadProgress = 0.02f, errorMessage = null, successMessage = null)

            val resolver = context.contentResolver
            var uploadedCoverUrl: String? = null
            val cover = state.selectedCover
            if (cover != null && cover.isValid) {
                val ext = extensionFromMime(cover.mimeType, "jpg")
                val coverUpload = videoRepository.uploadMediaFile(
                    contentResolver = resolver,
                    bucket = "covers",
                    uri = cover.uri,
                    mimeType = cover.mimeType,
                    sizeBytes = cover.sizeBytes,
                    extension = ext,
                    onProgress = { }
                )
                if (coverUpload.isFailure) {
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        errorMessage = coverUpload.exceptionOrNull()?.message ?: "Erro ao enviar capa."
                    )
                    return@launch
                }
                uploadedCoverUrl = coverUpload.getOrNull()
            }

            val videoExt = extensionFromMime(video.mimeType, "mp4")
            val videoUpload = videoRepository.uploadMediaFile(
                contentResolver = resolver,
                bucket = "videos",
                uri = video.uri,
                mimeType = video.mimeType,
                sizeBytes = video.sizeBytes,
                extension = videoExt,
                onProgress = { progress ->
                    _uiState.value = _uiState.value.copy(uploadProgress = progress)
                }
            )

            val videoUrl = videoUpload.getOrNull()
            if (videoUrl == null) {
                _uiState.value = _uiState.value.copy(
                    isUploading = false,
                    errorMessage = videoUpload.exceptionOrNull()?.message ?: "Falha no upload do vídeo."
                )
                return@launch
            }

            if (state.mode == PublishMode.SHORT_VIDEO) {
                val hashtags = state.hashtagsText
                    .split(" ", ",", ";")
                    .map { it.trim().removePrefix("#").lowercase() }
                    .filter { it.isNotBlank() }
                    .distinct()

                videoRepository.publishVideo(
                    title = state.title,
                    caption = state.caption,
                    videoUrl = videoUrl,
                    coverUrl = uploadedCoverUrl,
                    category = state.selectedCategory,
                    hashtags = hashtags,
                    durationSeconds = video.durationSeconds,
                    sizeBytes = video.sizeBytes,
                    isOriginal = state.isOriginal
                ).onSuccess {
                    _uiState.value = UploadUiState(
                        isAuthenticated = true,
                        mySeries = state.mySeries,
                        successMessage = "Vídeo publicado com sucesso no feed NEXORA!"
                    )
                    onPublished()
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        errorMessage = err.message ?: "Erro ao salvar metadados do vídeo."
                    )
                }
            } else {
                val epNum = state.episodeNumberText.toIntOrNull()?.coerceAtLeast(1) ?: 1
                seriesRepository.createEpisode(
                    seriesId = state.selectedSeriesId!!,
                    episodeNumber = epNum,
                    title = state.title,
                    description = state.caption,
                    videoUrl = videoUrl,
                    thumbnailUrl = uploadedCoverUrl,
                    durationSeconds = video.durationSeconds,
                    sizeBytes = video.sizeBytes
                ).onSuccess {
                    _uiState.value = UploadUiState(
                        mode = PublishMode.SERIES_EPISODE,
                        isAuthenticated = true,
                        mySeries = state.mySeries,
                        selectedSeriesId = state.selectedSeriesId,
                        successMessage = "Episódio $epNum publicado com sucesso!"
                    )
                    onPublished()
                }.onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isUploading = false,
                        errorMessage = err.message ?: "Erro ao salvar episódio."
                    )
                }
            }
        }
    }

    private fun extensionFromMime(mime: String, fallback: String): String = when {
        mime.contains("png") -> "png"
        mime.contains("webp") -> "webp"
        mime.contains("jpeg") || mime.contains("jpg") -> "jpg"
        mime.contains("webm") -> "webm"
        mime.contains("quicktime") -> "mov"
        mime.contains("mp4") -> "mp4"
        else -> fallback
    }
}
