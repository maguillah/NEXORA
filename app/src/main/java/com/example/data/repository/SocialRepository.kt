package com.example.data.repository

import com.example.core.config.NexoraConfig
import com.example.core.datastore.SessionPreferences
import com.example.core.network.CreateBlockDto
import com.example.core.network.CreateReportDto
import com.example.core.network.FollowerDto
import com.example.core.network.MarkNotificationReadDto
import com.example.core.network.SupabaseClientFactory
import com.example.domain.model.BlockedUserItem
import com.example.domain.model.NotificationItem
import com.example.domain.model.UserProfile

class SocialRepository(
    private val clientFactory: SupabaseClientFactory,
    private val sessionPreferences: SessionPreferences
) {
    suspend fun getCreatorProfile(userId: String): Result<UserProfile> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val res = clientFactory.restApi.getProfiles(idFilter = "eq.$userId")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Criador não encontrado.")
        }
    }

    suspend fun searchCreators(query: String): Result<List<UserProfile>> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Supabase não configurado."))
        }
        return runCatching {
            val q = query.trim().replace(Regex("[(),.*]"), "")
            val orFilter = if (q.isNotBlank()) "(username.ilike.*$q*,display_name.ilike.*$q*)" else null
            val res = clientFactory.restApi.getProfiles(
                orFilter = orFilter,
                order = "followers_count.desc",
                limit = 20
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun isFollowing(targetUserId: String): Boolean {
        val session = sessionPreferences.getCurrentSession() ?: return false
        return runCatching {
            val res = clientFactory.restApi.getFollowing(
                followerIdFilter = "eq.${session.userId}",
                followingIdFilter = "eq.$targetUserId"
            )
            res.isSuccessful && res.body()?.isNotEmpty() == true
        }.getOrDefault(false)
    }

    suspend fun toggleFollow(targetUserId: String, currentlyFollowing: Boolean): Result<Boolean> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para seguir criadores."))
        if (session.userId == targetUserId) {
            return Result.failure(IllegalStateException("Você não pode seguir o próprio perfil."))
        }
        return runCatching {
            if (currentlyFollowing) {
                val res = clientFactory.restApi.unfollowUser(
                    followerIdFilter = "eq.${session.userId}",
                    followingIdFilter = "eq.$targetUserId"
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                false
            } else {
                val res = clientFactory.restApi.followUser(
                    FollowerDto(followerId = session.userId, followingId = targetUserId)
                )
                if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
                true
            }
        }
    }

    suspend fun getNotifications(): Result<List<NotificationItem>> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para ver notificações."))
        return runCatching {
            val res = clientFactory.restApi.getNotifications(userIdFilter = "eq.${session.userId}")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun markNotificationRead(notificationId: String) {
        runCatching {
            clientFactory.restApi.markNotificationRead(
                idFilter = "eq.$notificationId",
                body = MarkNotificationReadDto(true)
            )
        }
    }

    suspend fun markAllNotificationsRead() {
        val session = sessionPreferences.getCurrentSession() ?: return
        runCatching {
            clientFactory.restApi.markAllNotificationsRead(
                userIdFilter = "eq.${session.userId}",
                body = MarkNotificationReadDto(true)
            )
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para enviar uma denúncia."))
        return runCatching {
            val res = clientFactory.restApi.submitReport(
                CreateReportDto(
                    reporterId = session.userId,
                    targetType = targetType,
                    targetId = targetId,
                    reason = reason.trim(),
                    details = details.trim()
                )
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
        }
    }

    suspend fun getBlockedUsers(): Result<List<BlockedUserItem>> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.success(emptyList())
        return runCatching {
            val res = clientFactory.restApi.getBlockedUsers(blockerIdFilter = "eq.${session.userId}")
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
            res.body().orEmpty().map { it.toDomain() }
        }
    }

    suspend fun blockUser(blockedUserId: String): Result<Unit> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Entre na sua conta para bloquear usuários."))
        if (session.userId == blockedUserId) {
            return Result.failure(IllegalStateException("Não é possível bloquear a si mesmo."))
        }
        return runCatching {
            val res = clientFactory.restApi.blockUser(
                CreateBlockDto(blockerId = session.userId, blockedId = blockedUserId)
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
        }
    }

    suspend fun unblockUser(blockedUserId: String): Result<Unit> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Usuário não autenticado."))
        return runCatching {
            val res = clientFactory.restApi.unblockUser(
                blockerIdFilter = "eq.${session.userId}",
                blockedIdFilter = "eq.$blockedUserId"
            )
            if (!res.isSuccessful) throw IllegalStateException(clientFactory.parseErrorMessage(res))
        }
    }
}
