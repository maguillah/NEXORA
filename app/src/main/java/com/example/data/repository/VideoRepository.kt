package com.example.data.repository

import android.content.ContentResolver
import android.net.Uri
import com.example.core.config.NexoraConfig
import com.example.core.datastore.SessionPreferences
import com.example.core.media.ContentUriRequestBody
import com.example.core.network.CreateCommentDto
import com.example.core.network.CreateFavoriteDto
import com.example.core.network.CreateVideoDto
import com.example.core.network.LikeDto
import com.example.core.network.RpcVideoViewRequest
import com.example.core.network.SupabaseClientFactory
import com.example.domain.model.CommentItem
import com.example.domain.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

class VideoRepository(
    private val clientFactory: SupabaseClientFactory,
    private val sessionPreferences: SessionPreferences
) {
    suspend fun getFeedVideos(limit: Int = 15, offset: Int = 0): Result<List<VideoItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para carregar o feed."))
        }
        return runCatching {
            val response = clientFactory.restApi.getVideos(
                order = "created_at.desc",
                limit = limit,
                offset = offset
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response, "Erro ao carregar vídeos."))
            }
            val rawVideos = response.body().orEmpty()
            enrichWithUserInteractions(rawVideos.map { it.toDomain() })
        }
    }

    suspend fun getTrendingVideos(limit: Int = 20): Result<List<VideoItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para explorar tendências."))
        }
        return runCatching {
            val response = clientFactory.restApi.getVideos(
                order = "views_count.desc,likes_count.desc",
                limit = limit
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            enrichWithUserInteractions(response.body().orEmpty().map { it.toDomain() })
        }
    }

    suspend fun searchVideos(query: String, category: String? = null, hashtag: String? = null): Result<List<VideoItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para pesquisar."))
        }
        return runCatching {
            val cleanQuery = query.trim().replace(Regex("[(),.*]"), "")
            val orFilter = if (cleanQuery.isNotBlank()) {
                "(title.ilike.*$cleanQuery*,caption.ilike.*$cleanQuery*,category.ilike.*$cleanQuery*)"
            } else {
                null
            }
            val categoryFilter = category?.takeIf { it.isNotBlank() && it != "Todos" }?.let { "eq.$it" }
            val hashtagFilter = hashtag?.takeIf { it.isNotBlank() }?.let { "cs.{$it}" }

            val response = clientFactory.restApi.getVideos(
                category = categoryFilter,
                orFilter = orFilter,
                hashtagsFilter = hashtagFilter,
                order = "created_at.desc",
                limit = 30
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            enrichWithUserInteractions(response.body().orEmpty().map { it.toDomain() })
        }
    }

    suspend fun getCreatorVideos(creatorId: String): Result<List<VideoItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val response = clientFactory.restApi.getVideos(
                creatorId = "eq.$creatorId",
                order = "created_at.desc",
                limit = 50
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            enrichWithUserInteractions(response.body().orEmpty().map { it.toDomain() })
        }
    }

    suspend fun getFavoriteVideos(): Result<List<VideoItem>> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Faça login para ver seus favoritos."))
        return runCatching {
            val response = clientFactory.restApi.getFavorites(userIdFilter = "eq.${session.userId}")
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            response.body().orEmpty()
                .mapNotNull { it.videos?.toDomain(isFavorited = true) }
        }
    }

    suspend fun toggleLike(videoId: String, currentlyLiked: Boolean): Result<Boolean> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para curtir."))
        return runCatching {
            if (currentlyLiked) {
                val res = clientFactory.restApi.unlikeVideo(
                    userIdFilter = "eq.${session.userId}",
                    videoIdFilter = "eq.$videoId"
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                false
            } else {
                val res = clientFactory.restApi.likeVideo(LikeDto(userId = session.userId, videoId = videoId))
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                true
            }
        }
    }

    suspend fun toggleFavoriteVideo(videoId: String, currentlyFavorited: Boolean): Result<Boolean> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para favoritar."))
        return runCatching {
            if (currentlyFavorited) {
                val res = clientFactory.restApi.removeVideoFavorite(
                    userIdFilter = "eq.${session.userId}",
                    videoIdFilter = "eq.$videoId"
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                false
            } else {
                val res = clientFactory.restApi.addFavorite(
                    CreateFavoriteDto(userId = session.userId, videoId = videoId)
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                true
            }
        }
    }

    suspend fun getComments(videoId: String): Result<List<CommentItem>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val res = clientFactory.restApi.getComments(videoIdFilter = "eq.$videoId")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun addComment(videoId: String, content: String): Result<CommentItem> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para comentar."))
        return runCatching {
            val res = clientFactory.restApi.addComment(
                CreateCommentDto(
                    videoId = videoId,
                    userId = session.userId,
                    content = content.trim()
                )
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body()?.firstOrNull()?.toDomain()
                ?: CommentItem(
                    id = UUID.randomUUID().toString(),
                    videoId = videoId,
                    userId = session.userId,
                    content = content.trim(),
                    createdAt = ""
                )
        }
    }

    suspend fun registerView(videoId: String) {
        if (!NexoraConfig.isSupabaseConfigured) return
        runCatching {
            clientFactory.restApi.incrementVideoView(RpcVideoViewRequest(videoId))
        }
    }

    suspend fun uploadMediaFile(
        contentResolver: ContentResolver,
        bucket: String,
        uri: Uri,
        mimeType: String,
        sizeBytes: Long,
        extension: String,
        onProgress: (Float) -> Unit
    ): Result<String> = withContext(Dispatchers.IO) {
        val session = sessionPreferences.getCurrentSession()
            ?: return@withContext Result.failure(IllegalStateException("Entre na sua conta para enviar arquivos."))
        runCatching {
            val objectPath = "${session.userId}/${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}.$extension"
            val body = ContentUriRequestBody(
                contentResolver = contentResolver,
                uri = uri,
                mimeType = mimeType,
                totalBytes = sizeBytes,
                onProgress = onProgress
            )
            val response = clientFactory.storageApi.uploadObject(
                bucket = bucket,
                path = objectPath,
                contentType = mimeType,
                fileBody = body
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response, "Falha ao enviar mídia."))
            }
            clientFactory.publicStorageUrl(bucket, objectPath)
        }
    }

    suspend fun publishVideo(
        title: String,
        caption: String,
        videoUrl: String,
        coverUrl: String?,
        category: String,
        hashtags: List<String>,
        durationSeconds: Int,
        sizeBytes: Long,
        isOriginal: Boolean
    ): Result<VideoItem> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para publicar."))
        return runCatching {
            val res = clientFactory.restApi.createVideo(
                CreateVideoDto(
                    creatorId = session.userId,
                    title = title.trim(),
                    caption = caption.trim(),
                    videoUrl = videoUrl,
                    coverUrl = coverUrl,
                    category = category,
                    hashtags = hashtags.map { it.trim().removePrefix("#").lowercase() }.filter { it.isNotBlank() },
                    durationSeconds = durationSeconds,
                    sizeBytes = sizeBytes,
                    isOriginal = isOriginal
                )
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Vídeo publicado, mas sem retorno do servidor.")
        }
    }

    private suspend fun enrichWithUserInteractions(videos: List<VideoItem>): List<VideoItem> {
        val session = sessionPreferences.getCurrentSession() ?: return videos
        if (videos.isEmpty()) return videos

        val likedIds = runCatching {
            clientFactory.restApi.getLikes(userIdFilter = "eq.${session.userId}")
                .body().orEmpty().map { it.videoId }.toSet()
        }.getOrDefault(emptySet())

        val favoritedIds = runCatching {
            clientFactory.restApi.getFavorites(userIdFilter = "eq.${session.userId}")
                .body().orEmpty().mapNotNull { it.videoId }.toSet()
        }.getOrDefault(emptySet())

        val followingIds = runCatching {
            clientFactory.restApi.getFollowing(followerIdFilter = "eq.${session.userId}")
                .body().orEmpty().map { it.followingId }.toSet()
        }.getOrDefault(emptySet())

        return videos.map { video ->
            video.copy(
                isLiked = video.id in likedIds,
                isFavorited = video.id in favoritedIds,
                isFollowingCreator = video.creatorId in followingIds
            )
        }
    }
}
