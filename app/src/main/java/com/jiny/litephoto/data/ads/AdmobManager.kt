package com.jiny.litephoto.data.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import com.jiny.litephoto.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object AdmobManager {

    private const val BANNER_COMPRESS = "ca-app-pub-2707874353926722/9214151470"
    private const val BANNER_CONVERT = "ca-app-pub-2707874353926722/1551550777"
    private const val BANNER_SETTINGS = "ca-app-pub-2707874353926722/4010193153"
    private const val REWARDED_INTERSTITIAL = "ca-app-pub-2707874353926722/9700535933"

    private const val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"
    private const val TEST_REWARDED_INTERSTITIAL = "ca-app-pub-3940256099942544/5354046379"

    private var rewardedInterstitialAd: RewardedInterstitialAd? = null

    /**
     * Ads may only be requested once [ConsentManager] has established that the
     * user's consent state allows it.
     */
    private val _adsAllowed = MutableStateFlow(false)
    val adsAllowed: StateFlow<Boolean> = _adsAllowed.asStateFlow()

    fun initialize(context: Context) {
        MobileAds.initialize(context.applicationContext)
        _adsAllowed.value = true
    }

    fun getCompressBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_COMPRESS

    fun getFormatConvertBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_CONVERT

    fun getSettingsBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_SETTINGS

    private fun getRewardedInterstitialAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_REWARDED_INTERSTITIAL else REWARDED_INTERSTITIAL

    fun loadRewardedInterstitialAd(context: Context) {
        if (!_adsAllowed.value) return
        val adUnitId = getRewardedInterstitialAdUnitId()
        RewardedInterstitialAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : RewardedInterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedInterstitialAd) {
                    rewardedInterstitialAd = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedInterstitialAd = null
                }
            }
        )
    }

    fun showRewardedInterstitialAd(activity: Activity, onComplete: () -> Unit) {
        val ad = rewardedInterstitialAd
        if (ad != null) {
            rewardedInterstitialAd = null
            ad.show(activity) { onComplete() }
            loadRewardedInterstitialAd(activity)
        } else {
            onComplete()
            loadRewardedInterstitialAd(activity)
        }
    }

    fun createBannerAdView(context: Context, adUnitId: String): AdView {
        return AdView(context).apply {
            setAdSize(AdSize.BANNER)
            this.adUnitId = adUnitId
            loadAd(AdRequest.Builder().build())
        }
    }
}
