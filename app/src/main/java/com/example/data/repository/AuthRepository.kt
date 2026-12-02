package com.example.data.repository

import com.example.core.config.NexoraConfig
import com.example.core.datastore.SessionPreferences
import com.example.core.network.ProfileUpdateDto
import com.example.core.network.RecoverPasswordRequest
import com.example.core.network.SignInRequest
import com.example.core.network.SignUpRequest
import com.example.core.network.SignUpUserMetadata
import com.example.core.network.SupabaseClientFactory
import com.example.domain.model.AuthSession
import com.example.domain.model.UserProfile
import com.example.domain.model.UserSettings
import kotlinx.coroutines.flow.Flow

class AuthRepository(
    private val clientFactory: SupabaseClientFactory,
    private val sessionPreferences: SessionPreferences
) {
    val sessionFlow: Flow<AuthSession?> = sessionPreferences.sessionFlow
    val settingsFlow: Flow<UserSettings> = sessionPreferences.settingsFlow

    suspend fun currentSession(): AuthSession? = sessionPreferences.getCurrentSession()

    suspend fun signIn(email: String, password: String): Result<AuthSession> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para autenticar."))
        }
        return runCatching {
            val response = clientFactory.authApi.signIn(SignInRequest(email.trim(), password))
            val body = response.body()
            if (response.isSuccessful && body?.accessToken != null && body.refreshToken != null && body.user != null) {
                val session = AuthSession(
                    accessToken = body.accessToken,
                    refreshToken = body.refreshToken,
                    userId = body.user.id,
                    email = body.user.email ?: email.trim()
                )
                sessionPreferences.saveSession(session)
                session
            } else {
                throw IllegalStateException(
                    clientFactory.parseErrorMessage(response, "Não foi possível fazer login.")
                )
            }
        }
    }

    suspend fun signUp(
        email: String,
        password: String,
        username: String,
        displayName: String
    ): Result<Boolean> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para criar conta."))
        }
        return runCatching {
            val cleanUsername = username.trim().lowercase().replace(Regex("[^a-z0-9_]"), "_")
            val response = clientFactory.authApi.signUp(
                SignUpRequest(
                    email = email.trim(),
                    password = password,
                    data = SignUpUserMetadata(
                        username = cleanUsername,
                        displayName = displayName.trim()
                    )
                )
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    clientFactory.parseErrorMessage(response, "Não foi possível concluir o cadastro.")
                )
            }
            val body = response.body()
            if (body?.accessToken != null && body.refreshToken != null && body.user != null) {
                sessionPreferences.saveSession(
                    AuthSession(
                        accessToken = body.accessToken,
                        refreshToken = body.refreshToken,
                        userId = body.user.id,
                        email = body.user.email ?: email.trim()
                    )
                )
                true // Logged in immediately
            } else {
                false // Email confirmation required
            }
        }
    }

    suspend fun recoverPassword(email: String): Result<Unit> {
        if (!NexoraConfig.isSupabaseConfigured) {
            return Result.failure(IllegalStateException("Configure SUPABASE_ANON_KEY para recuperar acesso."))
        }
        return runCatching {
            val response = clientFactory.authApi.recoverPassword(RecoverPasswordRequest(email.trim()))
            if (!response.isSuccessful) {
                throw IllegalStateException(
                    clientFactory.parseErrorMessage(response, "Não foi possível enviar o e-mail de recuperação.")
                )
            }
        }
    }

    suspend fun signOut() {
        runCatching { clientFactory.authApi.logout() }
        sessionPreferences.clearSession()
    }

    suspend fun fetchMyProfile(): Result<UserProfile> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Usuário não autenticado."))
        return runCatching {
            val response = clientFactory.restApi.getProfiles(idFilter = "eq.${session.userId}")
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            response.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Perfil não encontrado.")
        }
    }

    suspend fun updateMyProfile(displayName: String, bio: String, avatarUrl: String? = null): Result<UserProfile> {
        val session = sessionPreferences.getCurrentSession()
            ?: return Result.failure(IllegalStateException("Usuário não autenticado."))
        return runCatching {
            val response = clientFactory.restApi.updateProfile(
                idFilter = "eq.${session.userId}",
                body = ProfileUpdateDto(
                    displayName = displayName.trim(),
                    bio = bio.trim(),
                    avatarUrl = avatarUrl
                )
            )
            if (!response.isSuccessful) {
                throw IllegalStateException(clientFactory.parseErrorMessage(response))
            }
            response.body()?.firstOrNull()?.toDomain()
                ?: throw IllegalStateException("Erro ao atualizar perfil.")
        }
    }

    suspend fun updateSettings(autoPlay: Boolean, dataSaverMode: Boolean, cacheLimitMb: Int) {
        sessionPreferences.updateSettings(autoPlay, dataSaverMode, cacheLimitMb)
    }
}
