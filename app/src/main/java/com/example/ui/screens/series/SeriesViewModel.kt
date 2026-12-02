package com.example.ui.screens.series

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.repository.AuthRepository
import com.example.data.repository.SeriesRepository
import com.example.data.repository.SocialRepository
import com.example.domain.model.EpisodeItem
import com.example.domain.model.SeriesItem
import com.example.domain.model.UiState
import com.example.domain.model.WatchHistoryItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SeriesCatalogData(
    val series: List<SeriesItem> = emptyList(),
    val continueWatching: List<WatchHistoryItem> = emptyList()
)

data class SeriesDetailData(
    val series: SeriesItem,
    val episodes: List<EpisodeItem>,
    val continueEpisodeId: String? = null,
    val continuePositionMs: Long = 0L,
    val isCreatorOwner: Boolean = false
)

class SeriesViewModel(
    private val seriesRepository: SeriesRepository,
    private val authRepository: AuthRepository,
    private val socialRepository: SocialRepository
) : ViewModel() {

    private val _selectedFilter = MutableStateFlow("Todas")
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _catalogState = MutableStateFlow<UiState<SeriesCatalogData>>(UiState.Loading)
    val catalogState: StateFlow<UiState<SeriesCatalogData>> = _catalogState.asStateFlow()

    private val _detailState = MutableStateFlow<UiState<SeriesDetailData>>(UiState.Loading)
    val detailState: StateFlow<UiState<SeriesDetailData>> = _detailState.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        loadCatalog()
    }

    fun selectFilter(filter: String) {
        _selectedFilter.value = filter
        loadCatalog()
    }

    fun loadCatalog() {
        viewModelScope.launch {
            _catalogState.value = UiState.Loading
            val filter = _selectedFilter.value
            val onlyOriginals = filter == "Originais NEXORA"
            val formatType = when (filter) {
                "Todas", "Originais NEXORA" -> null
                "Doramas" -> "Dorama"
                "Séries" -> "Série"
                "Histórias" -> "História"
                else -> null
            }

            val seriesRes = seriesRepository.getSeriesList(
                formatType = formatType,
                onlyOriginals = onlyOriginals
            )
            val historyRes = seriesRepository.getWatchHistory()

            seriesRes.onSuccess { list ->
                val continueList = historyRes.getOrDefault(emptyList())
                    .filter { it.seriesId != null && it.episodeId != null && !it.completed }
                _catalogState.value = UiState.Success(
                    SeriesCatalogData(series = list, continueWatching = continueList)
                )
            }.onFailure { err ->
                _catalogState.value = UiState.Error(err.message ?: "Erro ao carregar catálogo de séries.")
            }
        }
    }

    fun loadSeriesDetail(seriesId: String) {
        viewModelScope.launch {
            _detailState.value = UiState.Loading
            seriesRepository.registerSeriesView(seriesId)

            val detailRes = seriesRepository.getSeriesDetail(seriesId)
            val episodesRes = seriesRepository.getEpisodes(seriesId)
            val historyRes = seriesRepository.getWatchHistory()
            val session = authRepository.currentSession()

            detailRes.onSuccess { series ->
                val episodes = episodesRes.getOrDefault(emptyList())
                val recentHistory = historyRes.getOrDefault(emptyList())
                    .firstOrNull { it.seriesId == seriesId && it.episodeId != null }
                _detailState.value = UiState.Success(
                    SeriesDetailData(
                        series = series,
                        episodes = episodes,
                        continueEpisodeId = recentHistory?.episodeId ?: episodes.firstOrNull()?.id,
                        continuePositionMs = recentHistory?.progressMs ?: 0L,
                        isCreatorOwner = session?.userId == series.creatorId
                    )
                )
            }.onFailure { err ->
                _detailState.value = UiState.Error(err.message ?: "Erro ao abrir série.")
            }
        }
    }

    fun toggleFavoriteSeries(series: SeriesItem) {
        viewModelScope.launch {
            seriesRepository.toggleFavoriteSeries(series.id, series.isFavorited)
                .onSuccess { nowFav ->
                    val current = (_detailState.value as? UiState.Success)?.data
                    if (current != null && current.series.id == series.id) {
                        _detailState.value = UiState.Success(
                            current.copy(series = current.series.copy(isFavorited = nowFav))
                        )
                    }
                    _toastMessage.value = if (nowFav) "Série salva nos favoritos." else "Série removida dos favoritos."
                }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun createNewSeries(
        title: String,
        synopsis: String,
        genre: String,
        formatType: String,
        isOriginal: Boolean
    ) {
        if (title.isBlank()) {
            _toastMessage.value = "Informe o título da série."
            return
        }
        viewModelScope.launch {
            seriesRepository.createSeries(
                title = title,
                synopsis = synopsis,
                coverUrl = null,
                genre = genre,
                formatType = formatType,
                isOriginal = isOriginal
            ).onSuccess {
                _toastMessage.value = "Série criada! Agora você pode enviar episódios na aba Publicar."
                loadCatalog()
            }.onFailure { _toastMessage.value = it.message }
        }
    }

    fun saveEpisodeProgress(
        seriesId: String,
        episodeId: String,
        progressMs: Long,
        durationMs: Long,
        completed: Boolean
    ) {
        viewModelScope.launch {
            seriesRepository.saveWatchProgress(
                seriesId = seriesId,
                episodeId = episodeId,
                progressMs = progressMs,
                durationMs = durationMs,
                completed = completed
            )
        }
    }

    fun reportSeries(seriesId: String, reason: String, details: String) {
        viewModelScope.launch {
            socialRepository.submitReport("series", seriesId, reason, details)
                .onSuccess { _toastMessage.value = "Denúncia enviada com sucesso." }
                .onFailure { _toastMessage.value = it.message }
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }
}
