package com.mb.mylove.services

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.analytics.FirebaseAnalytics
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Usage events. Events must never carry anything the user wrote, or a name.
 *
 * [FirebaseAnalytics] is the implementation the app uses. [LogAnalytics] only writes to the
 * log and is kept for tests and previews.
 */
interface Analytics {
    fun log(event: String, params: Map<String, String> = emptyMap())
}

class LogAnalytics @Inject constructor() : Analytics {
    override fun log(event: String, params: Map<String, String>) {
        Log.i("Analytics", "$event $params")
    }
}

class FirebaseAnalyticsSink @Inject constructor(
    @ApplicationContext context: Context,
) : Analytics {
    private val firebase = FirebaseAnalytics.getInstance(context)

    override fun log(event: String, params: Map<String, String>) {
        val bundle = Bundle()
        params.forEach { (key, value) -> bundle.putString(key, value) }
        firebase.logEvent(event, bundle)
        Log.i("Analytics", "$event $params")
    }
}

object Events {
    /** Sent once when the phone's language is not one the app is translated into. */
    const val UNSUPPORTED_LANGUAGE = "unsupported_language"
    const val ONBOARDING_COMPLETED = "onboarding_completed"
    const val CHECKIN_ANSWERED = "checkin_answered"
    const val JOURNAL_ENTRY_SAVED = "journal_entry_saved"
    const val SIGNED_IN = "signed_in"
    const val COUPLE_LINKED = "couple_linked"
    const val COUPLE_UNLINKED = "couple_unlinked"
}
