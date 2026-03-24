package com.jiny.litephoto

import android.app.Application
import com.jiny.litephoto.data.ads.AdmobManager

class LitePhotoApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AdmobManager.initialize(this)
        AdmobManager.loadRewardedInterstitialAd(this)
    }
}
