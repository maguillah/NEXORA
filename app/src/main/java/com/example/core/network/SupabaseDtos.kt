package com.example.core.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- Auth DTOs ---

@JsonClass(generateAdapter = true)
data class SignUpRequest(
    val email: String,
    val password: String,
    val data: SignUpUserMetadata
)

@JsonClass(generateAdapter = true)
data class SignUpUserMetadata(
    val username: String,
    @Json(name = "display_name") val displayName: String
)

@JsonClass(generateAdapter = true)
data class SignInRequest(
    val email: String,
    val password: String
)

@JsonClass(generateAdapter = true)
data class RefreshTokenRequest(
    @Json(name = "refresh_token") val refreshToken: String
)

@JsonClass(generateAdapter = true)
data class RecoverPasswordRequest(
    val email: String
)

@JsonClass(generateAdapter = true)
data class AuthResponseDto(
    @Json(name = "access_token") val accessToken: String? = null,
    @Json(name = "refresh_token") val refreshToken: String? = null,
    @Json(name = "token_type") val tokenType: String? = null,
    @Json(name = "expires_in") val expiresIn: Long? = null,
    val user: AuthUserDto? = null
)

@JsonClass(generateAdapter = true)
data class AuthUserDto(
    val id: String,
    val email: String? = null
)

// --- Profile DTOs ---

@JsonClass(generateAdapter = true)
data class ProfileDto(
    val id: String,
    val username: String,
    @Json(name = "display_name") val displayName: String,
    val bio: String = "",
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    @Json(name = "banner_url") val bannerUrl: String? = null,
    @Json(name = "is_creator") val isCreator: Boolean = true,
    @Json(name = "is_verified") val isVerified: Boolean = false,
    @Json(name = "followers_count") val followersCount: Int = 0,
    @Json(name = "following_count") val followingCount: Int = 0,
    @Json(name = "likes_received_count") val likesReceivedCount: Int = 0,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class ProfileUpdateDto(
    @Json(name = "display_name") val displayName: String? = null,
    val bio: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null
)

// --- Video DTOs ---

@JsonClass(generateAdapter = true)
data class VideoDto(
    val id: String,
    @Json(name = "creator_id") val creatorId: String,
    val title: String,
    val caption: String = "",
    @Json(name = "video_url") val videoUrl: String,
    @Json(name = "cover_url") val coverUrl: String? = null,
    val category: String = "Entretenimento",
    val hashtags: List<String> = emptyList(),
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    @Json(name = "size_bytes") val sizeBytes: Long = 0L,
    @Json(name = "is_original") val isOriginal: Boolean = false,
    @Json(name = "likes_count") val likesCount: Int = 0,
    @Json(name = "comments_count") val commentsCount: Int = 0,
    @Json(name = "favorites_count") val favoritesCount: Int = 0,
    @Json(name = "views_count") val viewsCount: Int = 0,
    @Json(name = "created_at") val createdAt: String = "",
    val profiles: ProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateVideoDto(
    @Json(name = "creator_id") val creatorId: String,
    val title: String,
    val caption: String,
    @Json(name = "video_url") val videoUrl: String,
    @Json(name = "cover_url") val coverUrl: String? = null,
    val category: String,
    val hashtags: List<String>,
    @Json(name = "duration_seconds") val durationSeconds: Int,
    @Json(name = "size_bytes") val sizeBytes: Long,
    @Json(name = "is_original") val isOriginal: Boolean = false
)

// --- Interactions DTOs ---

@JsonClass(generateAdapter = true)
data class LikeDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "video_id") val videoId: String
)

@JsonClass(generateAdapter = true)
data class CommentDto(
    val id: String,
    @Json(name = "video_id") val videoId: String,
    @Json(name = "user_id") val userId: String,
    val content: String,
    @Json(name = "created_at") val createdAt: String = "",
    val profiles: ProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateCommentDto(
    @Json(name = "video_id") val videoId: String,
    @Json(name = "user_id") val userId: String,
    val content: String
)

@JsonClass(generateAdapter = true)
data class FollowerDto(
    val id: String? = null,
    @Json(name = "follower_id") val followerId: String,
    @Json(name = "following_id") val followingId: String
)

@JsonClass(generateAdapter = true)
data class FavoriteDto(
    val id: String? = null,
    @Json(name = "user_id") val userId: String,
    @Json(name = "video_id") val videoId: String? = null,
    @Json(name = "series_id") val seriesId: String? = null,
    val videos: VideoDto? = null,
    val series: SeriesDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateFavoriteDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "video_id") val videoId: String? = null,
    @Json(name = "series_id") val seriesId: String? = null
)

// --- Series & Episodes DTOs ---

@JsonClass(generateAdapter = true)
data class SeriesDto(
    val id: String,
    @Json(name = "creator_id") val creatorId: String,
    val title: String,
    val synopsis: String = "",
    @Json(name = "cover_url") val coverUrl: String? = null,
    @Json(name = "banner_url") val bannerUrl: String? = null,
    val genre: String = "Drama",
    @Json(name = "format_type") val formatType: String = "Série",
    @Json(name = "is_original") val isOriginal: Boolean = false,
    @Json(name = "total_episodes") val totalEpisodes: Int = 0,
    @Json(name = "views_count") val viewsCount: Int = 0,
    @Json(name = "created_at") val createdAt: String = "",
    val profiles: ProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateSeriesDto(
    @Json(name = "creator_id") val creatorId: String,
    val title: String,
    val synopsis: String,
    @Json(name = "cover_url") val coverUrl: String? = null,
    val genre: String,
    @Json(name = "format_type") val formatType: String,
    @Json(name = "is_original") val isOriginal: Boolean = false
)

@JsonClass(generateAdapter = true)
data class EpisodeDto(
    val id: String,
    @Json(name = "series_id") val seriesId: String,
    @Json(name = "episode_number") val episodeNumber: Int,
    val title: String,
    val description: String = "",
    @Json(name = "video_url") val videoUrl: String,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "duration_seconds") val durationSeconds: Int = 0,
    @Json(name = "size_bytes") val sizeBytes: Long = 0L,
    @Json(name = "created_at") val createdAt: String = ""
)

@JsonClass(generateAdapter = true)
data class CreateEpisodeDto(
    @Json(name = "series_id") val seriesId: String,
    @Json(name = "episode_number") val episodeNumber: Int,
    val title: String,
    val description: String,
    @Json(name = "video_url") val videoUrl: String,
    @Json(name = "thumbnail_url") val thumbnailUrl: String? = null,
    @Json(name = "duration_seconds") val durationSeconds: Int,
    @Json(name = "size_bytes") val sizeBytes: Long
)

// --- History, Notifications, Moderation ---

@JsonClass(generateAdapter = true)
data class WatchHistoryDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "video_id") val videoId: String? = null,
    @Json(name = "series_id") val seriesId: String? = null,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "progress_ms") val progressMs: Long = 0L,
    @Json(name = "duration_ms") val durationMs: Long = 0L,
    val completed: Boolean = false,
    @Json(name = "last_watched_at") val lastWatchedAt: String = "",
    val videos: VideoDto? = null,
    val series: SeriesDto? = null,
    val episodes: EpisodeDto? = null
)

@JsonClass(generateAdapter = true)
data class UpsertWatchHistoryDto(
    @Json(name = "user_id") val userId: String,
    @Json(name = "video_id") val videoId: String? = null,
    @Json(name = "series_id") val seriesId: String? = null,
    @Json(name = "episode_id") val episodeId: String? = null,
    @Json(name = "progress_ms") val progressMs: Long,
    @Json(name = "duration_ms") val durationMs: Long,
    val completed: Boolean,
    @Json(name = "last_watched_at") val lastWatchedAt: String
)

@JsonClass(generateAdapter = true)
data class NotificationDto(
    val id: String,
    @Json(name = "user_id") val userId: String,
    @Json(name = "actor_id") val actorId: String? = null,
    val type: String,
    @Json(name = "reference_id") val referenceId: String? = null,
    val message: String,
    @Json(name = "is_read") val isRead: Boolean = false,
    @Json(name = "created_at") val createdAt: String = "",
    @Json(name = "actor") val actor: ProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class MarkNotificationReadDto(
    @Json(name = "is_read") val isRead: Boolean = true
)

@JsonClass(generateAdapter = true)
data class CreateReportDto(
    @Json(name = "reporter_id") val reporterId: String,
    @Json(name = "target_type") val targetType: String,
    @Json(name = "target_id") val targetId: String,
    val reason: String,
    val details: String
)

@JsonClass(generateAdapter = true)
data class BlockedUserDto(
    val id: String,
    @Json(name = "blocker_id") val blockerId: String,
    @Json(name = "blocked_id") val blockedId: String,
    @Json(name = "created_at") val createdAt: String = "",
    val blocked: ProfileDto? = null
)

@JsonClass(generateAdapter = true)
data class CreateBlockDto(
    @Json(name = "blocker_id") val blockerId: String,
    @Json(name = "blocked_id") val blockedId: String
)

@JsonClass(generateAdapter = true)
data class RpcVideoViewRequest(
    @Json(name = "p_video_id") val videoId: String
)

@JsonClass(generateAdapter = true)
data class RpcSeriesViewRequest(
    @Json(name = "p_series_id") val seriesId: String
)

@JsonClass(generateAdapter = true)
data class StorageUploadResponseDto(
    @Json(name = "Key") val key: String? = null,
    @Json(name = "Id") val id: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseErrorDto(
    val message: String? = null,
    val msg: String? = null,
    @Json(name = "error_description") val errorDescription: String? = null,
    val error: String? = null,
    val hint: String? = null
)
