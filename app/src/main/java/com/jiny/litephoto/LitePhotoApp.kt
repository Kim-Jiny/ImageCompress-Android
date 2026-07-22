package com.jiny.litephoto

import android.app.Application
import com.jiny.litephoto.di.AppContainer

class LitePhotoApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        // The Mobile Ads SDK is initialized from MainActivity once ConsentManager
        // has gathered consent — initializing here would precede the CMP.
    }
}
