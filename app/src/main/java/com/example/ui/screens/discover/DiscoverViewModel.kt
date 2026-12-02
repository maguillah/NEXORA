package com.example.ui.screens.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.SocialRepository
import com.example.data.repository.VideoRepository
import com.example.domain.model.UiState
import com.example.domain.model.UserProfile
import com.example.domain.model.VideoItem
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DiscoverData(
    val videos: List<VideoItem> = emptyList(),
    val creators: List<UserProfile> = emptyList(),
    val trendingHashtags: List<String> = emptyList()
)

class DiscoverViewModel(
    private val videoRepository: VideoRepository,
    private val socialRepository: SocialRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCategory = MutableStateFlow("Todos")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedHashtag = MutableStateFlow<String?>(null)
    val selectedHashtag: StateFlow<String?> = _selectedHashtag.asStateFlow()

    private val _uiState = MutableStateFlow<UiState<DiscoverData>>(UiState.Loading)
    val uiState: StateFlow<UiState<DiscoverData>> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadDiscover()
    }

    fun updateQuery(newQuery: String) {
        _query.value = newQuery
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(320)
            loadDiscover()
        }
    }

    fun selectCategory(category: String) {
        _selectedCategory.value = category
        loadDiscover()
    }

    fun selectHashtag(tag: String?) {
        _selectedHashtag.value = if (_selectedHashtag.value == tag) null else tag
        loadDiscover()
    }

    fun loadDiscover() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            val q = _query.value.trim()
            val cat = _selectedCategory.value
            val tag = _selectedHashtag.value

            val videosResult = if (q.isBlank() && cat == "Todos" && tag == null) {
                videoRepository.getTrendingVideos(limit = 24)
            } else {
                videoRepository.searchVideos(query = q, category = cat, hashtag = tag)
            }

            val creatorsResult = socialRepository.searchCreators(q)

            videosResult.onSuccess { videos ->
                val creators = creatorsResult.getOrDefault(emptyList())
                val tags = videos
                    .flatMap { it.hashtags }
                    .groupingBy { it }
                    .eachCount()
                    .entries
                    .sortedByDescending { it.value }
                    .take(10)
                    .map { it.key }
                _uiState.value = UiState.Success(
                    DiscoverData(
                        videos = videos,
                        creators = creators,
                        trendingHashtags = tags
                    )
                )
            }.onFailure { err ->
                _uiState.value = UiState.Error(err.message ?: "Erro ao carregar descoberta.")
            }
        }
    }
}
