package com.mb.mylove.domain

/** When an ad may be shown. Kept free of Android so the rules can be tested. Times are milliseconds. */
object AdRules {
    /** At least this long between two interstitials. A post or comment made sooner shows no ad. */
    const val INTERSTITIAL_GAP_MS = 60_000L

    /** Coming back from a quick trip to the photo picker or a share sheet is not "opening the app". */
    const val MIN_BACKGROUND_MS = 10_000L
    const val APP_OPEN_GAP_MS = 60_000L

    /** An app open ad older than this is thrown away rather than shown, as AdMob requires. */
    const val APP_OPEN_MAX_AGE_MS = 4 * 60 * 60 * 1000L

    fun canShowInterstitial(now: Long, lastShown: Long?): Boolean =
        lastShown == null || now - lastShown >= INTERSTITIAL_GAP_MS

    /**
     * An app open ad shows only when the app was really reopened: not on the first ever launch,
     * not when a notification opened it, not on an intimate screen, and not again within a minute.
     */
    fun canShowAppOpen(
        now: Long,
        firstLaunch: Boolean,
        openedFromNotification: Boolean,
        onIntimateScreen: Boolean,
        backgroundedFor: Long?,
        lastShown: Long?,
    ): Boolean = !firstLaunch &&
        !openedFromNotification &&
        !onIntimateScreen &&
        (backgroundedFor == null || backgroundedFor >= MIN_BACKGROUND_MS) &&
        (lastShown == null || now - lastShown >= APP_OPEN_GAP_MS)

    /**
     * Screens that never carry an ad of any kind. Routes are matched by prefix. Add the Respect,
     * Treasured, Our Story and surprise screens here when they are built.
     */
    private val intimateRoutes = listOf("journal", "checkin", "signin")

    fun isIntimate(route: String?): Boolean = route != null && intimateRoutes.any { route.startsWith(it) }
}
