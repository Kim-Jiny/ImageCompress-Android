package com.jiny.litephoto.data.ads

import android.content.Context
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.jiny.litephoto.BuildConfig

object AdmobManager {

    private const val BANNER_COMPRESS = "ca-app-pub-2707874353926722/8134156830"
    private const val BANNER_HEIC = "ca-app-pub-2707874353926722/2498686773"
    private const val BANNER_SETTINGS = "ca-app-pub-2707874353926722/5450247191"

    private const val TEST_BANNER = "ca-app-pub-3940256099942544/9214589741"

    fun initialize(context: Context) {
        MobileAds.initialize(context)
    }

    fun getCompressBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_COMPRESS

    fun getHeicBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_HEIC

    fun getSettingsBannerAdUnitId(): String =
        if (BuildConfig.DEBUG) TEST_BANNER else BANNER_SETTINGS

    fun createBannerAdView(context: Context, adUnitId: String): AdView {
        return AdView(context).apply {
            setAdSize(AdSize.BANNER)
            this.adUnitId = adUnitId
            loadAd(AdRequest.Builder().build())
        }
    }
}
