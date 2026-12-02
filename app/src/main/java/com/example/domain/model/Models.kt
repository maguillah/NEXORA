package com.example.domain.model

import android.net.Uri

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val email: String
)

data class UserSettings(
    val autoPlay: Boolean = true,
    val dataSaverMode: Boolean = false,
    val cacheLimitMb: Int = 150
)

data class UserProfile(
    val id: String,
    val username: String,
    val displayName: String,
    val bio: String = "",
    val avatarUrl: String? = null,
    val bannerUrl: String? = null,
    val isCreator: Boolean = true,
    val isVerified: Boolean = false,
    val followersCount: Int = 0,
    val followingCount: Int = 0,
    val likesReceivedCount: Int = 0
)

data class VideoItem(
    val id: String,
    val creatorId: String,
    val title: String,
    val caption: String,
    val videoUrl: String,
    val coverUrl: String?,
    val category: String,
    val hashtags: List<String>,
    val durationSeconds: Int,
    val sizeBytes: Long,
    val isOriginal: Boolean,
    val likesCount: Int,
    val commentsCount: Int,
    val favoritesCount: Int,
    val viewsCount: Int,
    val createdAt: String,
    val creator: UserProfile? = null,
    val isLiked: Boolean = false,
    val isFavorited: Boolean = false,
    val isFollowingCreator: Boolean = false
)

data class CommentItem(
    val id: String,
    val videoId: String,
    val userId: String,
    val content: String,
    val createdAt: String,
    val author: UserProfile? = null
)

data class SeriesItem(
    val id: String,
    val creatorId: String,
    val title: String,
    val synopsis: String,
    val coverUrl: String?,
    val bannerUrl: String?,
    val genre: String,
    val formatType: String,
    val isOriginal: Boolean,
    val totalEpisodes: Int,
    val viewsCount: Int,
    val createdAt: String,
    val creator: UserProfile? = null,
    val isFavorited: Boolean = false
)

data class EpisodeItem(
    val id: String,
    val seriesId: String,
    val episodeNumber: Int,
    val title: String,
    val description: String,
    val videoUrl: String,
    val thumbnailUrl: String?,
    val durationSeconds: Int,
    val sizeBytes: Long,
    val createdAt: String
)

data class WatchHistoryItem(
    val id: String,
    val userId: String,
    val videoId: String?,
    val seriesId: String?,
    val episodeId: String?,
    val progressMs: Long,
    val durationMs: Long,
    val completed: Boolean,
    val lastWatchedAt: String,
    val video: VideoItem? = null,
    val series: SeriesItem? = null,
    val episode: EpisodeItem? = null
)

data class NotificationItem(
    val id: String,
    val userId: String,
    val actorId: String?,
    val type: String,
    val referenceId: String?,
    val message: String,
    val isRead: Boolean,
    val createdAt: String,
    val actor: UserProfile? = null
)

data class BlockedUserItem(
    val id: String,
    val blockedId: String,
    val createdAt: String,
    val blockedProfile: UserProfile? = null
)

data class MediaValidationResult(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationSeconds: Int,
    val isValid: Boolean,
    val errorMessage: String? = null
)
