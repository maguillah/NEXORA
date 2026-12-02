package com.example.core.network

import com.example.core.config.NexoraConfig
import com.example.core.datastore.SessionPreferences
import com.example.domain.model.AuthSession
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class SupabaseClientFactory(
    private val sessionPreferences: SessionPreferences,
    baseUrl: String = NexoraConfig.supabaseUrl,
    private val anonKey: String = NexoraConfig.supabaseAnonKey
) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val refreshMutex = Mutex()
    private val normalizedBaseUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    private val authClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(supabaseHeaderInterceptor(includeSessionToken = false))
            .addInterceptor(loggingInterceptor())
            .build()
    }

    val authApi: SupabaseAuthApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(authClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseAuthApi::class.java)
    }

    private val authenticatedClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .addInterceptor(supabaseHeaderInterceptor(includeSessionToken = true))
            .authenticator(tokenAuthenticator())
            .addInterceptor(loggingInterceptor())
            .build()
    }

    val restApi: SupabaseRestApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(authenticatedClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseRestApi::class.java)
    }

    val storageApi: SupabaseStorageApi by lazy {
        Retrofit.Builder()
            .baseUrl(normalizedBaseUrl)
            .client(authenticatedClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(SupabaseStorageApi::class.java)
    }

    fun publicStorageUrl(bucket: String, path: String): String {
        return "${normalizedBaseUrl}storage/v1/object/public/$bucket/$path"
    }

    private fun supabaseHeaderInterceptor(includeSessionToken: Boolean): Interceptor = Interceptor { chain ->
        val original = chain.request()
        val builder = original.newBuilder()
            .header("apikey", anonKey)
            .header("Accept", "application/json")

        if (includeSessionToken) {
            val session = runBlocking { sessionPreferences.getCurrentSession() }
            val bearer = session?.accessToken?.takeIf { it.isNotBlank() } ?: anonKey
            builder.header("Authorization", "Bearer $bearer")
        } else {
            builder.header("Authorization", "Bearer $anonKey")
        }

        chain.proceed(builder.build())
    }

    private fun tokenAuthenticator(): Authenticator = Authenticator { _: Route?, response ->
        if (responseCount(response) >= 2) return@Authenticator null
        val currentSession = runBlocking { sessionPreferences.getCurrentSession() } ?: return@Authenticator null

        val refreshed: AuthSession? = runBlocking {
            refreshMutex.withLock {
                val latest = sessionPreferences.getCurrentSession() ?: return@withLock null
                if (latest.accessToken != currentSession.accessToken) {
                    return@withLock latest
                }
                val refreshResponse = runCatching {
                    authApi.refreshToken(RefreshTokenRequest(latest.refreshToken))
                }.getOrNull()

                val body = refreshResponse?.body()
                if (refreshResponse?.isSuccessful == true &&
                    !body?.accessToken.isNullOrBlank() &&
                    !body?.refreshToken.isNullOrBlank()
                ) {
                    val updated = AuthSession(
                        accessToken = body!!.accessToken!!,
                        refreshToken = body.refreshToken!!,
                        userId = body.user?.id ?: latest.userId,
                        email = body.user?.email ?: latest.email
                    )
                    sessionPreferences.saveSession(updated)
                    updated
                } else {
                    sessionPreferences.clearSession()
                    null
                }
            }
        }

        refreshed?.let {
            response.request.newBuilder()
                .header("Authorization", "Bearer ${it.accessToken}")
                .build()
        }
    }

    private fun responseCount(response: okhttp3.Response): Int {
        var result = 1
        var prior = response.priorResponse
        while (prior != null) {
            result++
            prior = prior.priorResponse
        }
        return result
    }

    private fun loggingInterceptor(): HttpLoggingInterceptor {
        return HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
            redactHeader("Authorization")
            redactHeader("apikey")
        }
    }

    fun <T> parseErrorMessage(response: Response<T>, fallback: String = "Erro ao comunicar com o servidor."): String {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        if (raw.isNullOrBlank()) return fallback
        val parsed = runCatching {
            moshi.adapter(SupabaseErrorDto::class.java).fromJson(raw)
        }.getOrNull()
        val rawMsg = parsed?.errorDescription ?: parsed?.message ?: parsed?.msg ?: parsed?.error
        return mapSupabaseError(rawMsg ?: raw, fallback)
    }

    companion object {
        fun mapSupabaseError(raw: String, fallback: String): String {
            val lower = raw.lowercase()
            return when {
                "invalid login credentials" in lower -> "E-mail ou senha incorretos."
                "email not confirmed" in lower -> "Confirme seu e-mail antes de entrar."
                "user already registered" in lower -> "Este e-mail já está cadastrado."
                "password should be at least" in lower -> "A senha deve ter pelo menos 6 caracteres."
                "duplicate key" in lower -> "Este nome de usuário ou registro já existe."
                "row-level security" in lower || "permission denied" in lower ->
                    "Você precisa estar conectado para realizar esta ação."
                "payload too large" in lower || "maximum allowed size" in lower ->
                    "O arquivo excede o tamanho máximo permitido pelo servidor."
                "failed to connect" in lower || "unable to resolve host" in lower || "timeout" in lower ->
                    "Sem conexão estável com o servidor NEXORA. Verifique sua internet."
                raw.isNotBlank() && raw.length < 140 -> raw
                else -> fallback
            }
        }
    }
}
