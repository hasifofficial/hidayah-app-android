package com.hasifofficial.hidayah.features.whatsnew

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import com.hasifofficial.hidayah.core.persistence.Storage

data class WhatsNewFeature(
    /** Light and dark versions live in drawable-nodpi and drawable-night-nodpi. */
    @DrawableRes val illustration: Int,
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

/**
 * A release's What's New pages. Shown once on launch until seen, and
 * from Settings at any time.
 */
data class WhatsNewRelease(
    /** Compared with what the reader last saw, so each release shows once. */
    val version: String,
    val features: List<WhatsNewFeature>,
) {
    fun isUnseen(storage: Storage): Boolean = storage.getString(Storage.Key.whatsNewLastSeenVersion) != version

    fun markSeen(storage: Storage) = storage.putString(Storage.Key.whatsNewLastSeenVersion, version)

    companion object {
        val current = WhatsNewRelease(
            version = "1.0",
            features = listOf(
                WhatsNewFeature(R.drawable.whats_new_refresh, R.string.whats_new_android_title, R.string.whats_new_android_body),
                WhatsNewFeature(R.drawable.whats_new_mushaf, R.string.whats_new_mushaf_title, R.string.whats_new_mushaf_body),
                WhatsNewFeature(R.drawable.whats_new_mathurat, R.string.whats_new_mathurat_title, R.string.whats_new_mathurat_body),
                WhatsNewFeature(R.drawable.whats_new_tasbih, R.string.whats_new_tasbih_title, R.string.whats_new_tasbih_body),
                WhatsNewFeature(R.drawable.whats_new_tracker, R.string.whats_new_tracker_title, R.string.whats_new_tracker_body),
                WhatsNewFeature(R.drawable.whats_new_widgets, R.string.whats_new_widgets_title, R.string.whats_new_widgets_body),
                WhatsNewFeature(R.drawable.whats_new_qibla, R.string.whats_new_qibla_title, R.string.whats_new_qibla_body),
                WhatsNewFeature(R.drawable.whats_new_rakaat, R.string.whats_new_rakaat_title, R.string.whats_new_rakaat_body),
                WhatsNewFeature(R.drawable.whats_new_qada, R.string.whats_new_qada_title, R.string.whats_new_qada_body),
            ),
        )
    }
}
