package com.example.ui.screens.feed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import com.example.data.repository.SeriesRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.VideoRepository
import com.example.domain.model.CommentItem
import com.example.domain.model.UiState
import com.example.domain.model.UserSettings
import com.example.domain.model.VideoItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface FeedEntry {
    data class VideoEntry(val video: VideoItem) : FeedEntry
    data class NativeAdEntry(val slotId: String) : FeedEntry
}

class FeedViewModel(
    private val videoRepository: VideoRepository,
    private val socialRepository: SocialRepository,
    private val seriesRepository: SeriesRepository,
    authRepository: AuthRepository
) : ViewModel() {

    private val _feedState = MutableStateFlow<UiState<List<FeedEntry>>>(UiState.Loading)
    val feedState: StateFlow<UiState<List<FeedEntry>>> = _feedState.asStateFlow()

    private val _onlyFollowing = MutableStateFlow(false)
    val onlyFollowing: StateFlow<Boolean> = _onlyFollowing.asStateFlow()

    private val _comments = MutableStateFlow<UiState<List<CommentItem>>>(UiState.Loading)
    val comments: StateFlow<UiState<List<CommentItem>>> = _comments.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val userSettings: StateFlow<UserSettings> = authRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettings())

    private var loadedVideos: List<VideoItem> = emptyList()
    private var isLoadingMore = false
    private var hasMore = true

    init {
        loadFeed(refresh = true)
    }

    fun toggleFeedFilter(followingOnly: Boolean) {
        if (_onlyFollowing.value != followingOnly) {
            _onlyFollowing.value = followingOnly
            publishEntries()
        }
    }

    fun loadFeed(refresh: Boolean = false) {
        viewModelScope.launch {
            if (refresh) {
                _feedState.value = UiState.Loading
                hasMore = true
            }
            val offset = if (refresh) 0 else loadedVideos.size
            videoRepository.getFeedVideos(limit = 15, offset = offset)
                .onSuccess { fetched ->
                    loadedVideos = if (refresh) fetched else (loadedVideos + fetched).distinctBy { it.id }
                    hasMore = fetched.size >= 15
                    publishEntries()
                }
                .onFailure { err ->
                    if (loadedVideos.isEmpty()) {
                        _feedState.value = UiState.Error(err.message ?: "Erro ao carregar o feed.")
                    } else {
                        _toastMessage.value = err.message
                    }
                }
        }
    }

    fun loadMoreIfNeeded(currentIndex: Int, totalCount: Int) {
        if (isLoadingMore || !hasMore || currentIndex < totalCount - 3) return
        isLoadingMore = true
        viewModelScope.launch {
            videoRepository.getFeedVideos(limit = 15, offset = loadedVideos.size)
                .onSuccess { fetched ->
                    if (fetched.isNotEmpty()) {
                        loadedVideos = (loadedVideos + fetched).distinctBy { it.id }
                        hasMore = fetched.size >= 15
                        publishEntries()
                    } else {
                        hasMore = false
                    }
                }
            isLoadingMore = false
        }
    }

    fun onVideoWatched(video: VideoItem, progressMs: Long, durationMs: Long) {
        viewModelScope.launch {
            videoRepository.registerView(video.id)
            seriesRepository.saveWatchProgress(
                videoId = video.id,
                progressMs = progressMs,
                durationMs = durationMs,
                completed = durationMs > 0 && progressMs >= (durationMs * 0.85f)
            )
        }
    }

    fun toggleLike(video: VideoItem, forceLikeOnly: Boolean = false) {
        if (forceLikeOnly && video.isLiked) return
        viewModelScope.launch {
            videoRepository.toggleLike(video.id, video.isLiked)
                .onSuccess { nowLiked ->
                    val delta = if (nowLiked) 1 else -1
                    loadedVideos = loadedVideos.map {
                        if (it.id == video.id) {
                            it.copy(
                                isLiked = nowLiked,
                                likesCount = (it.likesCount + delta).coerceAtLeast(0)
                            )
                        } else it
                    }
                    publishEntries()
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun toggleFavorite(video: VideoItem) {
        viewModelScope.launch {
            videoRepository.toggleFavoriteVideo(video.id, video.isFavorited)
                .onSuccess { nowFav ->
                    val delta = if (nowFav) 1 else -1
                    loadedVideos = loadedVideos.map {
                        if (it.id == video.id) {
                            it.copy(
                                isFavorited = nowFav,
                                favoritesCount = (it.favoritesCount + delta).coerceAtLeast(0)
                            )
                        } else it
                    }
                    publishEntries()
                    _toastMessage.value = if (nowFav) "Salvo nos favoritos." else "Removido dos favoritos."
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun toggleFollow(creatorId: String, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            socialRepository.toggleFollow(creatorId, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    loadedVideos = loadedVideos.map {
                        if (it.creatorId == creatorId) it.copy(isFollowingCreator = nowFollowing) else it
                    }
                    publishEntries()
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun openComments(videoId: String) {
        viewModelScope.launch {
            _comments.value = UiState.Loading
            videoRepository.getComments(videoId)
                .onSuccess { _comments.value = UiState.Success(it) }
                .onFailure { _comments.value = UiState.Error(it.message ?: "Erro ao carregar comentários.") }
        }
    }

    fun postComment(videoId: String, content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            videoRepository.addComment(videoId, content)
                .onSuccess { newComment ->
                    val current = (_comments.value as? UiState.Success)?.data.orEmpty()
                    _comments.value = UiState.Success(listOf(newComment) + current)
                    loadedVideos = loadedVideos.map {
                        if (it.id == videoId) it.copy(commentsCount = it.commentsCount + 1) else it
                    }
                    publishEntries()
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun reportVideo(videoId: String, reason: String, details: String) {
        viewModelScope.launch {
            socialRepository.submitReport("video", videoId, reason, details)
                .onSuccess { _toastMessage.value = "Denúncia enviada para análise. Obrigado por ajudar a comunidade." }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun blockCreator(creatorId: String) {
        viewModelScope.launch {
            socialRepository.blockUser(creatorId)
                .onSuccess {
                    loadedVideos = loadedVideos.filterNot { it.creatorId == creatorId }
                    publishEntries()
                    _toastMessage.value = "Criador bloqueado. Você não verá mais vídeos desta conta."
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    private fun publishEntries() {
        val filtered = if (_onlyFollowing.value) {
            loadedVideos.filter { it.isFollowingCreator }
        } else {
            loadedVideos
        }
        val entries = buildList {
            filtered.forEachIndexed { index, video ->
                add(FeedEntry.VideoEntry(video))
                // Espaço natural para anúncio a cada 5 vídeos
                if ((index + 1) % 5 == 0) {
                    add(FeedEntry.NativeAdEntry("feed_ad_$index"))
                }
            }
        }
        _feedState.value = UiState.Success(entries)
    }
}
