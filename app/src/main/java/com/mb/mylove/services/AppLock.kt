package com.mb.mylove.services

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Tracks whether the app is currently locked. It starts locked and locks again every time the
 * whole app goes to the background. Whether a lock is configured at all is a user setting; the UI
 * shows the lock screen only when both are true.
 */
@Singleton
class AppLock @Inject constructor() : DefaultLifecycleObserver {
    private val _locked = MutableStateFlow(true)
    val locked: StateFlow<Boolean> = _locked

    fun start() = ProcessLifecycleOwner.get().lifecycle.addObserver(this)

    fun unlock() {
        _locked.value = false
    }

    override fun onStop(owner: LifecycleOwner) {
        _locked.value = true
    }
}
