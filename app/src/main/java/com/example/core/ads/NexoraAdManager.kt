package com.example.core.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import com.example.core.config.NexoraConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class NexoraAdManager(private val context: Context) {

    private val appContext = context.applicationContext
    private var initialized = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedAd: RewardedAd? = null
    private var lastInterstitialShownMs: Long = 0L

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    fun initialize() {
        if (initialized) return
        initialized = true
        runCatching {
            MobileAds.initialize(appContext) {
                preloadInterstitial()
                preloadRewarded()
            }
        }
    }

    fun preloadInterstitial() {
        runCatching {
            val request = AdRequest.Builder().build()
            InterstitialAd.load(
                appContext,
                NexoraConfig.admobInterstitialUnitId,
                request,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                    }
                }
            )
        }
    }

    fun maybeShowNaturalTransitionAd(activity: Activity?, onContinue: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        val cooldownMs = 180_000L // Mínimo de 3 minutos entre transições
        val ad = interstitialAd
        if (activity == null || ad == null || (now - lastInterstitialShownMs) < cooldownMs) {
            onContinue()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                interstitialAd = null
                lastInterstitialShownMs = SystemClock.elapsedRealtime()
                preloadInterstitial()
                onContinue()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                interstitialAd = null
                preloadInterstitial()
                onContinue()
            }
        }
        ad.show(activity)
    }

    fun preloadRewarded() {
        runCatching {
            val request = AdRequest.Builder().build()
            RewardedAd.load(
                appContext,
                NexoraConfig.admobRewardedUnitId,
                request,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _isRewardedReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _isRewardedReady.value = false
                    }
                }
            )
        }
    }

    fun showOptionalRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || ad == null) {
            preloadRewarded()
            onUnavailable()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isRewardedReady.value = false
                preloadRewarded()
            }
        }

        ad.show(activity) {
            onRewardEarned()
        }
    }

    fun loadNativeAd(onLoaded: (NativeAd?) -> Unit) {
        runCatching {
            val adLoader = AdLoader.Builder(appContext, NexoraConfig.admobNativeUnitId)
                .forNativeAd { nativeAd -> onLoaded(nativeAd) }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            adLoader.loadAd(AdRequest.Builder().build())
        }.onFailure {
            onLoaded(null)
        }
    }
}
