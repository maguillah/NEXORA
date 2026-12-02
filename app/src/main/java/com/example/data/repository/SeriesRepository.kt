package com.example.data.repository

import com.example.core.config.NexoraConfig
import com.example.core.datastore.SessionPreferences
import com.example.core.network.CreateEpisodeDto
import com.example.core.network.CreateFavoriteDto
import com.example.core.network.CreateSeriesDto
import com.example.core.network.RpcSeriesViewRequest
import com.example.core.network.SupabaseClientFactory
import com.example.core.network.UpsertWatchHistoryDto
import com.example.domain.model.EpisodeItem
import com.example.domain.model.SeriesItem
import com.example.domain.model.WatchHistoryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SeriesRepository(
    private val clientFactory: SupabaseClientFactory,
    private val sessionPreferences: SessionPreferences
) {
    suspend fun getSeriesList(
        formatType: String? = null,
        onlyOriginals: Boolean = false,
        searchQuery: String? = null
    ): Result<List<SeriesItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para ver séries e doramas."))
        }
        return runCatching {
            val cleanQuery = (searchQuery ?: "").trim().replace(Regex("[(),.*]"), "")
            val orFilter = if (cleanQuery.isNotBlank()) {
                "(title.ilike.*$cleanQuery*,synopsis.ilike.*$cleanQuery*,genre.ilike.*$cleanQuery*)"
            } else {
                null
            }
            val res = clientFactory.restApi.getSeries(
                formatType = formatType?.takeIf { it != "Todas" }?.let { "eq.$it" },
                isOriginal = if (onlyOriginals) "eq.true" else null,
                orFilter = orFilter
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            val session = sessionPreferences.getCurrentSession()
            val favSeriesIds = if (session != null) {
                runCatching {
                    clientFactory.restApi.getFavorites(userIdFilter = "eq.${session.userId}")
                        .body().orEmpty().mapNotNull { it.seriesId }.toSet()
                }.getOrDefault(emptySet())
            } else {
                emptySet()
            }
            res.body().orEmpty().map { it.toDomain(isFavorited = it.id in favSeriesIds) }
        }
    }

    suspend fun getSeriesDetail(seriesId: String): Result<SeriesItem> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val res = clientFactory.restApi.getSeries(idFilter = "eq.$seriesId")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            val item = res.body()?.firstOrNull()
                ?: throw IllegalStateException("Série não encontrada.")
            val session = sessionPreferences.getCurrentSession()
            val isFav = if (session != null) {
                runCatching {
                    clientFactory.restApi.getFavorites(userIdFilter = "eq.${session.userId}")
                        .body().orEmpty().any { it.seriesId == seriesId }
                }.getOrDefault(false)
            } else {
                false
            }
            item.toDomain(isFavorited = isFav)
        }
    }

    suspend fun getEpisodes(seriesId: String): Result<List<EpisodeItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val res = clientFactory.restApi.getEpisodes(seriesIdFilter = "eq.$seriesId")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun toggleFavoriteSeries(seriesId: String, currentlyFavorited: Boolean): Result<Boolean> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para salvar séries."))
        return runCatching {
            if (currentlyFavorited) {
                val res = clientFactory.restApi.removeSeriesFavorite(
                    userIdFilter = "eq.${session.userId}",
                    seriesIdFilter = "eq.$seriesId"
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                false
            } else {
                val res = clientFactory.restApi.addFavorite(
                    CreateFavoriteDto(userId = session.userId, seriesId = seriesId)
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                true
            }
        }
    }

    suspend fun createSeries(
        title: String,
        synopsis: String,
        coverUrl: String?,
        genre: String,
        formatType: String,
        isOriginal: Boolean
    ): Result<SeriesItem> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para criar uma série."))
        return runCatching {
            val res = clientFactory.restApi.createSeries(
                CreateSeriesDto(
                    creatorId = session.userId,
                    title = title.trim(),
                    synopsis = synopsis.trim(),
                    coverUrl = coverUrl,
                    genre = genre,
                    formatType = formatType,
                    isOriginal = isOriginal
                )
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Série criada sem retorno.")
        }
    }

    suspend fun createEpisode(
        seriesId: String,
        episodeNumber: Int,
        title: String,
        description: String,
        videoUrl: String,
        thumbnailUrl: String?,
        durationSeconds: Int,
        sizeBytes: Long
    ): Result<EpisodeItem> {
        sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para publicar episódio."))
        return runCatching {
            val res = clientFactory.restApi.createEpisode(
                CreateEpisodeDto(
                    seriesId = seriesId,
                    episodeNumber = episodeNumber,
                    title = title.trim(),
                    description = description.trim(),
                    videoUrl = videoUrl,
                    thumbnailUrl = thumbnailUrl,
                    durationSeconds = durationSeconds,
                    sizeBytes = sizeBytes
                )
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Episódio publicado sem retorno.")
        }
    }

    suspend fun getWatchHistory(): Result<List<WatchHistoryItem>> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.success(emptyList())
        return runCatching {
            val res = clientFactory.restApi.getWatchHistory(userIdFilter = "eq.${session.userId}")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun saveWatchProgress(
        videoId: String? = null,
        seriesId: String? = null,
        episodeId: String? = null,
        progressMs: Long,
        durationMs: Long,
        completed: Boolean
    ) {
        val session = sessionPreferences.getCurrentSession() ?: return
        val onConflict = when {
            episodeId != null -> "user_id,episode_id"
            videoId != null -> "user_id,video_id"
            else -> return
        }
        runCatching {
            clientFactory.restApi.upsertWatchHistory(
                body = UpsertWatchHistoryDto(
                    userId = session.userId,
                    videoId = videoId,
                    seriesId = seriesId,
                    episodeId = episodeId,
                    progressMs = progressMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(0L),
                    completed = completed,
                    lastWatchedAt = isoNow()
                ),
                onConflict = onConflict
            )
        }
    }

    suspend fun clearWatchHistory(): Result<Unit> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Usuário não autenticado."))
        return runCatching {
            val res = clientFactory.restApi.clearWatchHistory(userIdFilter = "eq.${session.userId}")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
        }
    }

    suspend fun registerSeriesView(seriesId: String) {
        if (!NexoraConfig.isSupabaseConfigured) return
        runCatching { clientFactory.restApi.incrementSeriesView(RpcSeriesViewRequest(seriesId)) }
    }

    private fun isoNow(): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        fmt.timeZone = TimeZone.getTimeZone("UTC")
        return fmt.format(Date())
    }
}
