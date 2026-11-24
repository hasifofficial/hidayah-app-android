package com.hasifofficial.hidayah.shared.services

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.hasifofficial.hidayah.R

/** Links and addresses the app opens (iOS `Constants`). */
object AppLinks {
    const val FEEDBACK_EMAIL = "mohammadhasifafiq@gmail.com"
    const val WEBSITE_URL = "https://www.hasifofficial.com"
    const val PRIVACY_URL = "https://www.hasifofficial.com/hidayah/privacy_policy.html"
    const val TERMS_URL = "https://www.hasifofficial.com/hidayah/term_condition.html"
}

/**
 * Opens [url] in the user's browser (replaces the iOS in-app `SafariView`).
 * Shows a short toast and returns false when no app can open it.
 */
fun openUrl(context: Context, url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.shared_no_browser, Toast.LENGTH_SHORT).show()
        false
    }
}

/**
 * Opens an email app with a new message to [recipient] (replaces the iOS `MailView`).
 * Uses `ACTION_SENDTO` with a `mailto:` URI so only email apps answer. Shows a short toast
 * and returns false when no email app is set up.
 */
fun sendFeedbackEmail(
    context: Context,
    subject: String,
    recipient: String = AppLinks.FEEDBACK_EMAIL,
    body: String? = null,
): Boolean {
    val intent = Intent(Intent.ACTION_SENDTO, "mailto:".toUri()).apply {
        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body != null) putExtra(Intent.EXTRA_TEXT, body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, R.string.shared_no_email_app, Toast.LENGTH_SHORT).show()
        false
    }
}
