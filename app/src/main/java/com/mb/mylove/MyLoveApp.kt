package com.mb.mylove

import android.app.Application
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.remote.LinkSync
import com.mb.mylove.domain.Languages
import com.mb.mylove.services.Ads
import com.mb.mylove.services.Analytics
import com.mb.mylove.services.AppLock
import com.mb.mylove.services.Events
import com.mb.mylove.services.Notifier
import com.mb.mylove.services.ReminderScheduler
import dagger.hilt.android.HiltAndroidApp
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltAndroidApp
class MyLoveApp : Application() {

    @Inject lateinit var prefs: UserPrefs
    @Inject lateinit var notifier: Notifier
    @Inject lateinit var scheduler: ReminderScheduler
    @Inject lateinit var appLock: AppLock
    @Inject lateinit var analytics: Analytics
    @Inject lateinit var linkSync: LinkSync
    @Inject lateinit var ads: Ads

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        notifier.ensureChannels()
        appLock.start()
        ads.observeAppLifecycle()
        scope.launch { reportUnsupportedLanguageOnce() }
        scope.launch { linkSync.run() }
        // Keep the alarms in step with the settings: this also sets them at every app start.
        scope.launch {
            prefs.settings
                .map { ReminderInputs(it.onboardingDone, it.checkinNotifications, it.dateReminders, it.meetCheckinMinutes, it.loveCheckinMinutes) }
                .distinctUntilChanged()
                .collect { scheduler.apply(prefs.current()) }
        }
    }

    /**
     * The app follows the phone's language. When that language is not one we ship, the app shows
     * English and tells analytics which language was wanted, once, so we know what to add next.
     */
    private suspend fun reportUnsupportedLanguageOnce() {
        if (prefs.current().unsupportedLanguageReported) return
        val phoneLanguage = Locale.getDefault().language
        if (!Languages.isSupported(phoneLanguage)) {
            analytics.log(Events.UNSUPPORTED_LANGUAGE, mapOf("language" to phoneLanguage))
        }
        prefs.markUnsupportedLanguageReported()
    }

    private data class ReminderInputs(
        val onboarded: Boolean,
        val checkins: Boolean,
        val dates: Boolean,
        val meetMinutes: Int,
        val loveMinutes: Int,
    )
}
