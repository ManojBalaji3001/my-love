package com.mb.mylove.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mb.mylove.data.prefs.ThemeMode
import com.mb.mylove.data.prefs.UserPrefs
import com.mb.mylove.data.prefs.UserSettings
import com.mb.mylove.services.Ads
import com.mb.mylove.services.AppLock
import com.mb.mylove.ui.lock.LockScreen
import com.mb.mylove.ui.onboarding.OnboardingFlow
import com.mb.mylove.ui.theme.MyLoveTheme
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class RootViewModel @Inject constructor(prefs: UserPrefs, private val appLock: AppLock, val ads: Ads) : ViewModel() {
    /** Null until the saved settings have been read, so the first frame never flashes the wrong screen. */
    val settings: StateFlow<UserSettings?> = prefs.settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val locked: StateFlow<Boolean> = appLock.locked

    fun unlock() = appLock.unlock()
}

/** Decides which of the three top-level states to show: first launch, locked, or the app itself. */
@Composable
fun AppRoot(
    pendingRoute: String?,
    openedFromNotification: Boolean,
    onRouteConsumed: () -> Unit,
    viewModel: RootViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val locked by viewModel.locked.collectAsStateWithLifecycle()
    MyLoveTheme(settings?.themeMode ?: ThemeMode.SYSTEM) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val current = settings ?: return@Surface
            // Someone who has only just finished first launch sees no app open ad in this run.
            val onboardedAtStart = remember { current.onboardingDone }
            // With no lock configured there is nothing to be locked out of. Clearing the flag here
            // also means that switching the lock on in Settings does not lock the app on the spot;
            // it locks the next time the app goes to the background.
            LaunchedEffect(current.hasAppLock, locked) {
                if (!current.hasAppLock && locked) viewModel.unlock()
            }
            when {
                !current.onboardingDone -> OnboardingFlow()
                current.hasAppLock && locked -> LockScreen(current, onUnlocked = viewModel::unlock)
                else -> MainNav(current, pendingRoute, onRouteConsumed, viewModel.ads, firstLaunch = !onboardedAtStart, openedFromNotification = openedFromNotification)
            }
        }
    }
}
