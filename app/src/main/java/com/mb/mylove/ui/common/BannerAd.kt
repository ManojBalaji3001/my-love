package com.mb.mylove.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.mb.mylove.services.AdUnits
import com.mb.mylove.services.Ads

/**
 * A banner for the bottom of a browsing screen. It takes no space until ads are ready, and it
 * must never be placed on a screen listed as intimate in AdRules.
 */
@Composable
fun BannerAd(ads: Ads, modifier: Modifier = Modifier) {
    val ready by ads.ready.collectAsStateWithLifecycle()
    if (!ready) return
    val context = LocalContext.current
    val widthDp = LocalConfiguration.current.screenWidthDp
    val size = remember(widthDp) { AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp) }
    AndroidView(
        modifier = modifier.fillMaxWidth().navigationBarsPadding(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(size)
                adUnitId = AdUnits.banner
                loadAd(ads.request())
            }
        },
        onRelease = { it.destroy() },
    )
}
