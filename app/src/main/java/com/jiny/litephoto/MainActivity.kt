package com.jiny.litephoto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jiny.litephoto.data.ads.AdmobManager
import com.jiny.litephoto.data.ads.ConsentManager
import com.jiny.litephoto.presentation.navigation.AppNavigation
import com.jiny.litephoto.presentation.theme.LitePhotoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ConsentManager.gatherConsent(this) {
            AdmobManager.loadRewardedInterstitialAd(this)
        }
        setContent {
            LitePhotoTheme {
                AppNavigation()
            }
        }
    }
}
