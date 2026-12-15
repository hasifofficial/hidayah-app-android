package com.hasifofficial.hidayah.shared.services

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import com.hasifofficial.hidayah.R
import java.util.Locale

/** Links and addresses the app opens. */
object AppLinks {
    const val FEEDBACK_EMAIL = "mohammadhasifafiq@gmail.com"
    const val WEBSITE_BASE_URL = "https://hidayah.hasifofficial.com"

    // The website pages open in the app's language: Malay, Chinese, Tamil and Indonesian live
    // under /ms/, /zh/, /ta/ and /id/, English at the root. Chinese is `zh-Hans` in the app but
    // `zh` on the website, which is what the language code gives.
    val websiteUrl: String get() = websiteUrl("")
    val privacyUrl: String get() = websiteUrl("privacy_policy.html")
    val termsUrl: String get() = websiteUrl("term_condition.html")

    /** Languages the website has its own pages for, besides English. */
    val websiteLanguages: Set<String> = setOf("ms", "zh", "ta", "id")

    fun websiteUrl(path: String, language: Locale = AppLocale.current()): String {
        val code = AppLocale.languageCode(language)
        val folder = if (code in websiteLanguages) "$code/" else ""
        return "$WEBSITE_BASE_URL/$folder$path"
    }
}

/**
 * Opens [url] in the user's browser.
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
 * Opens an email app with a new message to [recipient].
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
