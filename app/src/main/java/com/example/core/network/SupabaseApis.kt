package com.example.core.network

import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface SupabaseAuthApi {

    @POST("auth/v1/signup")
    suspend fun signUp(@Body body: SignUpRequest): Response<AuthResponseDto>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signIn(@Body body: SignInRequest): Response<AuthResponseDto>

    @POST("auth/v1/token?grant_type=refresh_token")
    suspend fun refreshToken(@Body body: RefreshTokenRequest): Response<AuthResponseDto>

    @POST("auth/v1/recover")
    suspend fun recoverPassword(@Body body: RecoverPasswordRequest): Response<Unit>

    @POST("auth/v1/logout")
    suspend fun logout(): Response<Unit>
}

interface SupabaseRestApi {

    // --- Profiles ---
    @GET("rest/v1/profiles")
    suspend fun getProfiles(
        @Query("select") select: String = "*",
        @Query("id") idFilter: String? = null,
        @Query("or") orFilter: String? = null,
        @Query("order") order: String? = null,
        @Query("limit") limit: Int? = null
    ): Response<List<ProfileDto>>

    @PATCH("rest/v1/profiles")
    suspend fun updateProfile(
        @Query("id") idFilter: String,
        @Body body: ProfileUpdateDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<ProfileDto>>

    // --- Videos ---
    @GET("rest/v1/videos")
    suspend fun getVideos(
        @Query("select") select: String = "*,profiles!videos_creator_id_fkey(*)",
        @Query("status") status: String = "eq.published",
        @Query("creator_id") creatorId: String? = null,
        @Query("category") category: String? = null,
        @Query("is_original") isOriginal: String? = null,
        @Query("or") orFilter: String? = null,
        @Query("hashtags") hashtagsFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 20,
        @Query("offset") offset: Int = 0
    ): Response<List<VideoDto>>

    @POST("rest/v1/videos")
    suspend fun createVideo(
        @Body body: CreateVideoDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<VideoDto>>

    @DELETE("rest/v1/videos")
    suspend fun deleteVideo(
        @Query("id") idFilter: String
    ): Response<Unit>

    @POST("rest/v1/rpc/increment_video_view")
    suspend fun incrementVideoView(@Body body: RpcVideoViewRequest): Response<Unit>

    // --- Likes ---
    @GET("rest/v1/likes")
    suspend fun getLikes(
        @Query("select") select: String = "*",
        @Query("user_id") userIdFilter: String,
        @Query("video_id") videoIdFilter: String? = null
    ): Response<List<LikeDto>>

    @POST("rest/v1/likes")
    suspend fun likeVideo(
        @Body body: LikeDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<LikeDto>>

    @DELETE("rest/v1/likes")
    suspend fun unlikeVideo(
        @Query("user_id") userIdFilter: String,
        @Query("video_id") videoIdFilter: String
    ): Response<Unit>

    // --- Comments ---
    @GET("rest/v1/comments")
    suspend fun getComments(
        @Query("select") select: String = "*,profiles!comments_user_id_fkey(*)",
        @Query("video_id") videoIdFilter: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): Response<List<CommentDto>>

    @POST("rest/v1/comments")
    suspend fun addComment(
        @Body body: CreateCommentDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<CommentDto>>

    // --- Followers ---
    @GET("rest/v1/followers")
    suspend fun getFollowing(
        @Query("select") select: String = "*",
        @Query("follower_id") followerIdFilter: String,
        @Query("following_id") followingIdFilter: String? = null
    ): Response<List<FollowerDto>>

    @POST("rest/v1/followers")
    suspend fun followUser(
        @Body body: FollowerDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<FollowerDto>>

    @DELETE("rest/v1/followers")
    suspend fun unfollowUser(
        @Query("follower_id") followerIdFilter: String,
        @Query("following_id") followingIdFilter: String
    ): Response<Unit>

    // --- Favorites ---
    @GET("rest/v1/favorites")
    suspend fun getFavorites(
        @Query("select") select: String = "*,videos(*,profiles!videos_creator_id_fkey(*)),series(*,profiles!series_creator_id_fkey(*))",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<FavoriteDto>>

    @POST("rest/v1/favorites")
    suspend fun addFavorite(
        @Body body: CreateFavoriteDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<FavoriteDto>>

    @DELETE("rest/v1/favorites")
    suspend fun removeVideoFavorite(
        @Query("user_id") userIdFilter: String,
        @Query("video_id") videoIdFilter: String
    ): Response<Unit>

    @DELETE("rest/v1/favorites")
    suspend fun removeSeriesFavorite(
        @Query("user_id") userIdFilter: String,
        @Query("series_id") seriesIdFilter: String
    ): Response<Unit>

    // --- Series & Episodes ---
    @GET("rest/v1/series")
    suspend fun getSeries(
        @Query("select") select: String = "*,profiles!series_creator_id_fkey(*)",
        @Query("status") status: String = "eq.published",
        @Query("id") idFilter: String? = null,
        @Query("format_type") formatType: String? = null,
        @Query("is_original") isOriginal: String? = null,
        @Query("creator_id") creatorId: String? = null,
        @Query("or") orFilter: String? = null,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 30
    ): Response<List<SeriesDto>>

    @POST("rest/v1/series")
    suspend fun createSeries(
        @Body body: CreateSeriesDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<SeriesDto>>

    @POST("rest/v1/rpc/increment_series_view")
    suspend fun incrementSeriesView(@Body body: RpcSeriesViewRequest): Response<Unit>

    @GET("rest/v1/episodes")
    suspend fun getEpisodes(
        @Query("select") select: String = "*",
        @Query("series_id") seriesIdFilter: String,
        @Query("order") order: String = "episode_number.asc"
    ): Response<List<EpisodeDto>>

    @POST("rest/v1/episodes")
    suspend fun createEpisode(
        @Body body: CreateEpisodeDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<EpisodeDto>>

    // --- Watch History ---
    @GET("rest/v1/watch_history")
    suspend fun getWatchHistory(
        @Query("select") select: String = "*,videos(*,profiles!videos_creator_id_fkey(*)),series(*,profiles!series_creator_id_fkey(*)),episodes(*)",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "last_watched_at.desc",
        @Query("limit") limit: Int = 40
    ): Response<List<WatchHistoryDto>>

    @POST("rest/v1/watch_history")
    suspend fun upsertWatchHistory(
        @Body body: UpsertWatchHistoryDto,
        @Query("on_conflict") onConflict: String,
        @Header("Prefer") prefer: String = "resolution=merge-duplicates,return=representation"
    ): Response<List<WatchHistoryDto>>

    @DELETE("rest/v1/watch_history")
    suspend fun clearWatchHistory(
        @Query("user_id") userIdFilter: String
    ): Response<Unit>

    // --- Notifications ---
    @GET("rest/v1/notifications")
    suspend fun getNotifications(
        @Query("select") select: String = "*,actor:profiles!notifications_actor_id_fkey(*)",
        @Query("user_id") userIdFilter: String,
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 50
    ): Response<List<NotificationDto>>

    @PATCH("rest/v1/notifications")
    suspend fun markNotificationRead(
        @Query("id") idFilter: String,
        @Body body: MarkNotificationReadDto
    ): Response<Unit>

    @PATCH("rest/v1/notifications")
    suspend fun markAllNotificationsRead(
        @Query("user_id") userIdFilter: String,
        @Body body: MarkNotificationReadDto
    ): Response<Unit>

    // --- Reports & Blocked Users ---
    @POST("rest/v1/reports")
    suspend fun submitReport(
        @Body body: CreateReportDto,
        @Header("Prefer") prefer: String = "return=minimal"
    ): Response<Unit>

    @GET("rest/v1/blocked_users")
    suspend fun getBlockedUsers(
        @Query("select") select: String = "*,blocked:profiles!blocked_users_blocked_id_fkey(*)",
        @Query("blocker_id") blockerIdFilter: String,
        @Query("order") order: String = "created_at.desc"
    ): Response<List<BlockedUserDto>>

    @POST("rest/v1/blocked_users")
    suspend fun blockUser(
        @Body body: CreateBlockDto,
        @Header("Prefer") prefer: String = "return=representation"
    ): Response<List<BlockedUserDto>>

    @DELETE("rest/v1/blocked_users")
    suspend fun unblockUser(
        @Query("blocker_id") blockerIdFilter: String,
        @Query("blocked_id") blockedIdFilter: String
    ): Response<Unit>
}

interface SupabaseStorageApi {

    @POST("storage/v1/object/{bucket}/{path}")
    suspend fun uploadObject(
        @Path("bucket") bucket: String,
        @Path(value = "path", encoded = true) path: String,
        @Header("Content-Type") contentType: String,
        @Header("x-upsert") upsert: String = "true",
        @Body fileBody: RequestBody
    ): Response<StorageUploadResponseDto>
}
