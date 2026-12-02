package com.example.core.config

import com.example.BuildConfig

data class UploadLimits(
    val maxShortVideoSizeBytes: Long = 100L * 1024L * 1024L, // 100 MB
    val maxEpisodeSizeBytes: Long = 200L * 1024L * 1024L,    // 200 MB
    val maxShortVideoDurationSeconds: Int = 180,             // 3 min
    val maxEpisodeDurationSeconds: Int = 1800,               // 30 min
    val maxImageSizeBytes: Long = 5L * 1024L * 1024L         // 5 MB
)

object NexoraConfig {
    val supabaseUrl: String
        get() = BuildConfig.SUPABASE_URL.trimEnd('/')

    val supabaseAnonKey: String
        get() = BuildConfig.SUPABASE_ANON_KEY

    val isSupabaseConfigured: Boolean
        get() = supabaseUrl.startsWith("https://") &&
            supabaseAnonKey.isNotBlank() &&
            supabaseAnonKey != "YOUR_SUPABASE_ANON_KEY"

    val admobBannerUnitId: String
        get() = BuildConfig.ADMOB_BANNER_AD_UNIT_ID

    val admobNativeUnitId: String
        get() = BuildConfig.ADMOB_NATIVE_AD_UNIT_ID

    val admobInterstitialUnitId: String
        get() = BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID

    val admobRewardedUnitId: String
        get() = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID

    val defaultUploadLimits = UploadLimits()

    val categories = listOf(
        "Entretenimento",
        "Cinema",
        "Dorama",
        "Suspense",
        "Romance",
        "Comédia",
        "Música",
        "Tecnologia",
        "Bastidores"
    )
}
