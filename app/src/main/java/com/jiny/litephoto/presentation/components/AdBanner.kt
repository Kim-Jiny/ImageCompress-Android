package com.jiny.litephoto.presentation.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.jiny.litephoto.data.ads.AdmobManager

@Composable
fun AdBanner(
    adUnitId: String,
    modifier: Modifier = Modifier
) {
    // Nothing is requested until the consent flow has run, otherwise the very
    // first banner would bypass the CMP.
    val adsAllowed by AdmobManager.adsAllowed.collectAsStateWithLifecycle()
    if (!adsAllowed) return

    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                this.adUnitId = adUnitId
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() }
    )
}
