package com.example.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import com.example.data.repository.SeriesRepository
import com.example.data.repository.SocialRepository
import com.example.data.repository.VideoRepository
import com.example.domain.model.SeriesItem
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.domain.model.VideoItem
import com.example.domain.model.WatchHistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class ProfileData(
    val profile: UserProfile,
    val videos: List<VideoItem> = emptyList(),
    val series: List<SeriesItem> = emptyList(),
    val favorites: List<VideoItem> = emptyList(),
    val history: List<WatchHistoryItem> = emptyList(),
    val isOwnProfile: Boolean = true,
    val isFollowing: Boolean = false
)

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val videoRepository: VideoRepository,
    private val seriesRepository: SeriesRepository,
    private val socialRepository: SocialRepository
) : ViewModel() {

    private val _profileState = MutableStateFlow<UiState<ProfileData?>>(UiState.Loading)
    val profileState: StateFlow<UiState<ProfileData?>> = _profileState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun loadOwnProfile() {
        viewModelScope.launch {
            _profileState.value = UiState.Loading
            val session = authRepository.currentSession()
            if (session == null) {
                _profileState.value = UiState.Success(null)
                return@launch
            }
            authRepository.fetchMyProfile()
                .onSuccess { profile ->
                    val videos = videoRepository.getCreatorVideos(profile.id).getOrDefault(emptyList())
                    val favorites = videoRepository.getFavoriteVideos().getOrDefault(emptyList())
                    val history = seriesRepository.getWatchHistory().getOrDefault(emptyList())
                    val series = seriesRepository.getSeriesList().getOrDefault(emptyList())
                        .filter { it.creatorId == profile.id }
                    _profileState.value = UiState.Success(
                        ProfileData(
                            profile = profile,
                            videos = videos,
                            series = series,
                            favorites = favorites,
                            history = history,
                            isOwnProfile = true
                        )
                    )
                }
                .onFailure { err ->
                    _profileState.value = UiState.Error(err.message ?: "Erro ao carregar perfil.")
                }
        }
    }

    fun loadCreatorProfile(creatorId: String) {
        viewModelScope.launch {
            _profileState.value = UiState.Loading
            val session = authRepository.currentSession()
            if (session?.userId == creatorId) {
                loadOwnProfile()
                return@launch
            }
            socialRepository.getCreatorProfile(creatorId)
                .onSuccess { profile ->
                    val videos = videoRepository.getCreatorVideos(creatorId).getOrDefault(emptyList())
                    val series = seriesRepository.getSeriesList().getOrDefault(emptyList())
                        .filter { it.creatorId == creatorId }
                    val following = socialRepository.isFollowing(creatorId)
                    _profileState.value = UiState.Success(
                        ProfileData(
                            profile = profile,
                            videos = videos,
                            series = series,
                            isOwnProfile = false,
                            isFollowing = following
                        )
                    )
                }
                .onFailure { err ->
                    _profileState.value = UiState.Error(err.message ?: "Erro ao carregar criador.")
                }
        }
    }

    fun updateProfile(displayName: String, bio: String) {
        viewModelScope.launch {
            authRepository.updateMyProfile(displayName, bio)
                .onSuccess { updated ->
                    val current = (_profileState.value as? UiState.Success)?.data
                    if (current != null) {
                        _profileState.value = UiState.Success(current.copy(profile = updated))
                    }
                    _toastMessage.value = "Perfil atualizado."
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun toggleFollowCreator(creatorId: String, currentlyFollowing: Boolean) {
        viewModelScope.launch {
            socialRepository.toggleFollow(creatorId, currentlyFollowing)
                .onSuccess { nowFollowing ->
                    val current = (_profileState.value as? UiState.Success)?.data ?: return@onSuccess
                    val delta = if (nowFollowing) 1 else -1
                    _profileState.value = UiState.Success(
                        current.copy(
                            isFollowing = nowFollowing,
                            profile = current.profile.copy(
                                followersCount = (current.profile.followersCount + delta).coerceAtLeast(0)
                            )
                        )
                    )
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            seriesRepository.clearWatchHistory()
                .onSuccess {
                    val current = (_profileState.value as? UiState.Success)?.data
                    if (current != null) {
                        _profileState.value = UiState.Success(current.copy(history = emptyList()))
                    }
                    _toastMessage.value = "Histórico de visualização limpo."
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun blockUser(creatorId: String, onBlocked: () -> Unit) {
        viewModelScope.launch {
            socialRepository.blockUser(creatorId)
                .onSuccess {
                    _toastMessage.value = "Usuário bloqueado."
                    onBlocked()
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun reportUser(creatorId: String, reason: String, details: String) {
        viewModelScope.launch {
            socialRepository.submitReport("profile", creatorId, reason, details)
                .onSuccess { _toastMessage.value = "Denúncia enviada." }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        viewModelScope.launch {
            authRepository.signOut()
            onSignedOut()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
