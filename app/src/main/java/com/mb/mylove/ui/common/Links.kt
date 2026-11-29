package com.mb.mylove.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri

/** Public web pages, served by Firebase Hosting from the `web/` folder, and the support address. */
object Links {
    private const val SITE = "https://my-love-3001.web.app"
    const val PRIVACY = "$SITE/privacy.html"
    const val TERMS = "$SITE/terms.html"
    const val CONTACT = "$SITE/contact.html"
    const val DELETE_ACCOUNT = "$SITE/delete-account.html"

    // The same address appears in the pages under web/public.
    const val SUPPORT_EMAIL = "manoj.bm3001@gmail.com"

    /** Opens the phone's email app with a message to support. False when there is no email app. */
    fun emailSupport(context: Context, subject: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(SUPPORT_EMAIL))
            putExtra(Intent.EXTRA_SUBJECT, subject)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
