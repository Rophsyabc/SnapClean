package com.Biyisam.snapclean.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AdManager {
    private const val TAG = "SnapClean_AdManager"

    // â”€â”€â”€ Production AdMob Ad Unit IDs â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    private const val REWARDED_AD_UNIT_ID = "ca-app-pub-8347952847217732/6583818001"
    private const val INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-8347952847217732/7624281988"

    // â”€â”€â”€ Cooldown: max 1 interstitial per 3 minutes â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    private const val INTERSTITIAL_COOLDOWN_MS = 180_000L
    private var lastInterstitialShownTime = 0L

    private var isMobileAdsInitialized = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady

    private val _lastAdError = MutableStateFlow<String?>(null)
    val lastAdError: StateFlow<String?> = _lastAdError

    fun initialize(context: Context, isPro: Boolean = false) {
        if (isPro) {
            Log.d(TAG, "Skipping AdMob initialization/preload â€” user is Pro")
            return
        }

        val appContext = context.applicationContext
        Log.d(TAG, "Initializing MobileAds with production Ad Unit IDs")
        MobileAds.initialize(appContext) { status ->
            isMobileAdsInitialized = true
            Log.d(TAG, "MobileAds.initialize complete. Adapter statuses: ${status.adapterStatusMap}")
            loadRewardedAd(appContext)
            loadInterstitialAd(appContext)
        }
    }

    // â”€â”€â”€ REWARDED ADS â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    fun loadRewardedAd(context: Context) {
        if (isLoadingRewarded || rewardedAd != null) return
        val appContext = context.applicationContext
        if (!isMobileAdsInitialized) {
            MobileAds.initialize(appContext) {
                isMobileAdsInitialized = true
                loadRewardedAdInternal(appContext)
            }
            return
        }
        loadRewardedAdInternal(appContext)
    }

    private fun loadRewardedAdInternal(appContext: Context) {
        if (isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        Log.d(TAG, "Loading production rewarded ad: $REWARDED_AD_UNIT_ID")

        RewardedAd.load(
            appContext,
            REWARDED_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    Log.d(TAG, "Rewarded ad loaded successfully")
                    rewardedAd = ad
                    isLoadingRewarded = false
                    _isRewardedReady.value = true
                    _lastAdError.value = null
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    val detail = "Rewarded load failed (code=${error.code}): ${error.message}"
                    Log.e(TAG, detail)
                    rewardedAd = null
                    isLoadingRewarded = false
                    _isRewardedReady.value = false
                    _lastAdError.value = detail
                }
            }
        )
    }

    fun showRewardedAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdClosedOrUnavailable: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            Log.w(TAG, "showRewardedAd called but no ad loaded â€” triggering reload")
            loadRewardedAd(activity)
            onAdClosedOrUnavailable()
            return
        }

        var rewardEarned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Rewarded ad dismissed (rewardEarned=$rewardEarned)")
                rewardedAd = null
                _isRewardedReady.value = false
                loadRewardedAd(activity)
                if (rewardEarned) {
                    onRewardEarned()
                } else {
                    onAdClosedOrUnavailable()
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.e(TAG, "Rewarded ad failed to show (code=${error.code}): ${error.message}")
                rewardedAd = null
                _isRewardedReady.value = false
                _lastAdError.value = "Rewarded show failed (code=${error.code}): ${error.message}"
                loadRewardedAd(activity)
                onAdClosedOrUnavailable()
            }
        }

        ad.show(activity) {
            Log.d(TAG, "Rewarded ad reward earned")
            rewardEarned = true
        }
    }

    // â”€â”€â”€ INTERSTITIAL ADS â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    fun loadInterstitialAd(context: Context) {
        if (isLoadingInterstitial || interstitialAd != null) return
        val appContext = context.applicationContext
        if (!isMobileAdsInitialized) {
            MobileAds.initialize(appContext) {
                isMobileAdsInitialized = true
                loadInterstitialAdInternal(appContext)
            }
            return
        }
        loadInterstitialAdInternal(appContext)
    }

    private fun loadInterstitialAdInternal(appContext: Context) {
        if (isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        Log.d(TAG, "Loading production interstitial ad: $INTERSTITIAL_AD_UNIT_ID")

        InterstitialAd.load(
            appContext,
            INTERSTITIAL_AD_UNIT_ID,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    Log.d(TAG, "Interstitial ad loaded successfully")
                    interstitialAd = ad
                    isLoadingInterstitial = false
                    _lastAdError.value = null
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    val detail = "Interstitial load failed (code=${error.code}): ${error.message}"
                    Log.e(TAG, detail)
                    interstitialAd = null
                    isLoadingInterstitial = false
                    _lastAdError.value = detail
                }
            }
        )
    }

    fun showInterstitialIfEligible(
        activity: Activity,
        isPro: Boolean,
        onAfterAd: () -> Unit
    ) {
        if (isPro) {
            Log.d(TAG, "Skipping interstitial â€” user is Pro")
            onAfterAd()
            return
        }

        val now = System.currentTimeMillis()
        val cooldownPassed = (now - lastInterstitialShownTime) >= INTERSTITIAL_COOLDOWN_MS
        val ad = interstitialAd

        if (ad == null) {
            Log.w(TAG, "Interstitial not ready â€” triggering reload")
            loadInterstitialAd(activity)
            onAfterAd()
            return
        }

        if (!cooldownPassed) {
            val remainingS = (INTERSTITIAL_COOLDOWN_MS - (now - lastInterstitialShownTime)) / 1000
            Log.d(TAG, "Interstitial on cooldown â€” ${remainingS}s remaining")
            onAfterAd()
            return
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Log.d(TAG, "Interstitial dismissed")
                interstitialAd = null
                lastInterstitialShownTime = System.currentTimeMillis()
                loadInterstitialAd(activity)
                onAfterAd()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.e(TAG, "Interstitial failed to show (code=${error.code}): ${error.message}")
                interstitialAd = null
                _lastAdError.value = "Interstitial show failed (code=${error.code}): ${error.message}"
                loadInterstitialAd(activity)
                onAfterAd()
            }
        }

        Log.d(TAG, "Showing production interstitial ad")
        ad.show(activity)
    }
}
