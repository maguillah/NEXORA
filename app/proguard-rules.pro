# NEXORA ProGuard / R8 Rules

# Keep Moshi & Supabase DTOs
-keep class com.example.core.network.** { *; }
-keep class com.example.domain.model.** { *; }
-keep @com.squareup.moshi.JsonClass class * { *; }

# Retrofit
-dontwarn retrofit2.**
-keep class retrofit2.** { *; }
-keepattributes Signature
-keepattributes Exceptions

# OkHttp
-dontwarn okhttp3.**
-dontwarn okio.**

# Media3 / ExoPlayer
-keep class androidx.media3.** { *; }
-dontwarn androidx.media3.**
