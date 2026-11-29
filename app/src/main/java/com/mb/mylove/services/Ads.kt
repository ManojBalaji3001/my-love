package com.mb.mylove.services

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.mb.mylove.BuildConfig
import com.mb.mylove.domain.AdRules
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Ad unit IDs. Debug builds use Google's public test units, so development never loads or taps a
 * real ad, which can get an AdMob account suspended. The real IDs are listed in docs/ad-keys.md.
 */
object AdUnits {
    val banner = if (BuildConfig.DEBUG) "ca-app-pub-3940256099942544/9214589741" else "ca-app-pub-7672847823751511/1922035766"
    val interstitial = if (BuildConfig.DEBUG) "ca-app-pub-3940256099942544/1033173712" else "ca-app-pub-7672847823751511/5094994016"
    val appOpen = if (BuildConfig.DEBUG) "ca-app-pub-3940256099942544/9257395921" else "ca-app-pub-7672847823751511/2277258986"
}

/**
 * Everything to do with ads: asking for consent where the law requires it, the rules for young
 * users, and the app open and interstitial ads. Banners are drawn by `BannerAd` once [ready] is true.
 * When an ad may show is decided by [AdRules].
 */
@Singleton
class Ads @Inject constructor(@ApplicationContext private val context: Context) : DefaultLifecycleObserver {

    private val _ready = MutableStateFlow(false)
    /** True once consent is settled and the ads SDK has started. No ad is requested before that. */
    val ready: StateFlow<Boolean> = _ready

    private val _foregrounds = MutableStateFlow(0)
    /** Goes up each time the app comes to the front; the screen uses it to offer an app open ad. */
    val foregrounds: StateFlow<Int> = _foregrounds

    private val started = AtomicBoolean(false)
    private var under18 = true
    private var stoppedAt: Long? = null
    private var backgroundedFor: Long? = null

    private var appOpenAd: AppOpenAd? = null
    private var appOpenLoadedAt = 0L
    private var appOpenLoading = false
    private var appOpenLastShown: Long? = null
    private var showingFullScreen = false

    private var interstitial: InterstitialAd? = null
    private var interstitialLoading = false
    private var interstitialLastShown: Long? = null

    fun observeAppLifecycle() = ProcessLifecycleOwner.get().lifecycle.addObserver(this)

    override fun onStart(owner: LifecycleOwner) {
        backgroundedFor = stoppedAt?.let { SystemClock.elapsedRealtime() - it }
        _foregrounds.value += 1
    }

    override fun onStop(owner: LifecycleOwner) {
        stoppedAt = SystemClock.elapsedRealtime()
    }

    /**
     * Asks for consent if the user is somewhere that requires it, then starts the SDK.
     * Anyone under 18 gets non-personalised ads limited to general-audience content.
     */
    fun start(activity: Activity, isUnder18: Boolean) {
        under18 = isUnder18
        val consent = UserMessagingPlatform.getConsentInformation(context)
        val params = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(isUnder18).build()
        consent.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    if (consent.canRequestAds()) initialise()
                }
            },
            { error ->
                Log.w(TAG, "Consent check failed (${error.errorCode}): ${error.message}")
                if (consent.canRequestAds()) initialise()
            },
        )
        // A returning user's earlier answer still stands, so there is no need to wait for the check.
        if (consent.canRequestAds()) initialise()
    }

    private fun initialise() {
        if (!started.compareAndSet(false, true)) return
        val config = RequestConfiguration.Builder()
        if (under18) {
            config.setTagForUnderAgeOfConsent(RequestConfiguration.TAG_FOR_UNDER_AGE_OF_CONSENT_TRUE)
            config.setMaxAdContentRating(RequestConfiguration.MAX_AD_CONTENT_RATING_G)
        }
        MobileAds.setRequestConfiguration(config.build())
        CoroutineScope(Dispatchers.IO).launch {
            MobileAds.initialize(context) {
                _ready.value = true
                CoroutineScope(Dispatchers.Main).launch {
                    loadAppOpen()
                    loadInterstitial()
                }
            }
        }
    }

    /** The request every ad uses. Under 18, it asks for non-personalised ads. */
    fun request(): AdRequest {
        val builder = AdRequest.Builder()
        if (under18) builder.addNetworkExtrasBundle(AdMobAdapter::class.java, Bundle().apply { putString("npa", "1") })
        return builder.build()
    }

    // ---- App open ----

    private fun loadAppOpen() {
        if (!_ready.value || appOpenLoading || appOpenAd != null) return
        appOpenLoading = true
        AppOpenAd.load(
            context,
            AdUnits.appOpen,
            request(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    appOpenAd = ad
                    appOpenLoadedAt = SystemClock.elapsedRealtime()
                    appOpenLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    appOpenLoading = false
                }
            },
        )
    }

    /** Shows an app open ad if one is loaded and [AdRules] allow it now. Otherwise does nothing. */
    fun showAppOpenIfAllowed(activity: Activity, firstLaunch: Boolean, openedFromNotification: Boolean, route: String?) {
        val now = SystemClock.elapsedRealtime()
        val ad = appOpenAd?.takeIf { now - appOpenLoadedAt < AdRules.APP_OPEN_MAX_AGE_MS }
        if (ad == null) {
            appOpenAd = null
            loadAppOpen()
            return
        }
        if (showingFullScreen) return
        val allowed = AdRules.canShowAppOpen(now, firstLaunch, openedFromNotification, AdRules.isIntimate(route), backgroundedFor, appOpenLastShown)
        if (!allowed) return
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                appOpenLastShown = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() = done()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = done()

            private fun done() {
                showingFullScreen = false
                appOpenAd = null
                loadAppOpen()
            }
        }
        showingFullScreen = true
        ad.show(activity)
    }

    // ---- Interstitial ----

    private fun loadInterstitial() {
        if (!_ready.value || interstitialLoading || interstitial != null) return
        interstitialLoading = true
        InterstitialAd.load(
            context,
            AdUnits.interstitial,
            request(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                    interstitialLoading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialLoading = false
                }
            },
        )
    }

    /**
     * Call after a Stories post or comment has been published. Shows an interstitial unless one
     * was shown in the last 60 seconds, in which case no ad is shown at all. [onDone] always runs.
     */
    fun showInterstitialAfterPosting(activity: Activity, onDone: () -> Unit = {}) {
        val ad = interstitial
        if (ad == null || showingFullScreen || !AdRules.canShowInterstitial(SystemClock.elapsedRealtime(), interstitialLastShown)) {
            loadInterstitial()
            onDone()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                interstitialLastShown = SystemClock.elapsedRealtime()
            }

            override fun onAdDismissedFullScreenContent() = done()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = done()

            private fun done() {
                showingFullScreen = false
                interstitial = null
                loadInterstitial()
                onDone()
            }
        }
        showingFullScreen = true
        ad.show(activity)
    }

    private companion object {
        const val TAG = "Ads"
    }
}
