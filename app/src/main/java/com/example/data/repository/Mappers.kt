package com.example.data.repository

import com.example.core.network.BlockedUserDto
import com.example.core.network.CommentDto
import com.example.core.network.EpisodeDto
import com.example.core.network.NotificationDto
import com.example.core.network.ProfileDto
import com.example.core.network.SeriesDto
import com.example.core.network.VideoDto
import com.example.core.network.WatchHistoryDto
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.CommentItem
import com.example.domain.model.EpisodeItem
import com.example.domain.model.NotificationItem
import com.example.domain.model.SeriesItem
import com.example.domain.model.UserProfile
import com.example.domain.model.VideoItem
import com.example.domain.model.WatchHistoryItem

fun ProfileDto.toDomain(): UserProfile = UserProfile(
    id = id,
    username = username,
    displayName = displayName,
    bio = bio,
    avatarUrl = avatarUrl,
    bannerUrl = bannerUrl,
    isCreator = isCreator,
    isVerified = isVerified,
    followersCount = followersCount,
    followingCount = followingCount,
    likesReceivedCount = likesReceivedCount
)

fun VideoDto.toDomain(
    isLiked: Boolean = false,
    isFavorited: Boolean = false,
    isFollowingCreator: Boolean = false
): VideoItem = VideoItem(
    id = id,
    creatorId = creatorId,
    title = title,
    caption = caption,
    videoUrl = videoUrl,
    coverUrl = coverUrl,
    category = category,
    hashtags = hashtags,
    durationSeconds = durationSeconds,
    sizeBytes = sizeBytes,
    isOriginal = isOriginal,
    likesCount = likesCount,
    commentsCount = commentsCount,
    favoritesCount = favoritesCount,
    viewsCount = viewsCount,
    createdAt = createdAt,
    creator = profiles?.toDomain(),
    isLiked = isLiked,
    isFavorited = isFavorited,
    isFollowingCreator = isFollowingCreator
)

fun CommentDto.toDomain(): CommentItem = CommentItem(
    id = id,
    videoId = videoId,
    userId = userId,
    content = content,
    createdAt = createdAt,
    author = profiles?.toDomain()
)

fun SeriesDto.toDomain(isFavorited: Boolean = false): SeriesItem = SeriesItem(
    id = id,
    creatorId = creatorId,
    title = title,
    synopsis = synopsis,
    coverUrl = coverUrl,
    bannerUrl = bannerUrl,
    genre = genre,
    formatType = formatType,
    isOriginal = isOriginal,
    totalEpisodes = totalEpisodes,
    viewsCount = viewsCount,
    createdAt = createdAt,
    creator = profiles?.toDomain(),
    isFavorited = isFavorited
)

fun EpisodeDto.toDomain(): EpisodeItem = EpisodeItem(
    id = id,
    seriesId = seriesId,
    episodeNumber = episodeNumber,
    title = title,
    description = description,
    videoUrl = videoUrl,
    thumbnailUrl = thumbnailUrl,
    durationSeconds = durationSeconds,
    sizeBytes = sizeBytes,
    createdAt = createdAt
)

fun WatchHistoryDto.toDomain(): WatchHistoryItem = WatchHistoryItem(
    id = id,
    userId = userId,
    videoId = videoId,
    seriesId = seriesId,
    episodeId = episodeId,
    progressMs = progressMs,
    durationMs = durationMs,
    completed = completed,
    lastWatchedAt = lastWatchedAt,
    video = videos?.toDomain(),
    series = series?.toDomain(),
    episode = episodes?.toDomain()
)

fun NotificationDto.toDomain(): NotificationItem = NotificationItem(
    id = id,
    userId = userId,
    actorId = actorId,
    type = type,
    referenceId = referenceId,
    message = message,
    isRead = isRead,
    createdAt = createdAt,
    actor = actor?.toDomain()
)

fun BlockedUserDto.toDomain(): BlockedUserItem = BlockedUserItem(
    id = id,
    blockedId = blockedId,
    createdAt = createdAt,
    blockedProfile = blocked?.toDomain()
)
