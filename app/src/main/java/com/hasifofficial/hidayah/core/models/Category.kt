package com.hasifofficial.hidayah.core.models

import androidx.annotation.StringRes
import com.hasifofficial.hidayah.R
import java.util.UUID

/** The built-in tracker categories. `rawValue` is saved in category IDs and must never change. */
enum class DefaultCategory(val rawValue: String, @StringRes val displayNameRes: Int, val icon: String) {
    MORNING("Upon Waking Up", R.string.default_category_morning, "sunrise"),
    TAHAJJUD("Tahajjud Companions", R.string.default_category_tahajjud, "moon.stars"),
    FAJR("Fajr (Dawn Prayer)", R.string.default_category_fajr, "sun.max"),
    RECITATION("Recitation", R.string.default_category_recitation, "book"),
    DHUHA("Dhuha", R.string.default_category_dhuha, "sun.haze"),
    DHUHR("Dhuhr (Noon Prayer)", R.string.default_category_dhuhr, "sun.min"),
    ASR("Asr (Afternoon Prayer)", R.string.default_category_asr, "sun.dust"),
    MAGHRIB("Maghrib (Sunset Prayer)", R.string.default_category_maghrib, "sunset"),
    ISHA("Isha (Night Prayer)", R.string.default_category_isha, "moon"),
    BEDTIME("Before Sleeping", R.string.default_category_bedtime, "bed.double");

    companion object {
        fun fromRawValue(value: String): DefaultCategory? = entries.firstOrNull { it.rawValue == value }

        /** The default category a `Category.id` such as "default_Upon Waking Up" refers to. */
        fun fromCategoryId(categoryId: String): DefaultCategory? {
            if (!categoryId.startsWith("default_")) return null
            return fromRawValue(categoryId.removePrefix("default_"))
        }
    }
}

data class CustomCategory(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    /** An icon name (SF Symbol-style), mapped to a Material icon by `SymbolIcon`. */
    val icon: String = "folder",
)

sealed interface Category {
    val id: String
    val icon: String

    data class Default(val value: DefaultCategory) : Category {
        override val id: String get() = "default_${value.rawValue}"
        override val icon: String get() = value.icon
    }

    data class Custom(val value: CustomCategory) : Category {
        override val id: String get() = "custom_${value.id}"
        override val icon: String get() = value.icon
    }
}

/** Default names are localized when shown, never when saved. */
fun Category.displayName(resolve: (Int) -> String): String = when (this) {
    is Category.Default -> resolve(value.displayNameRes)
    is Category.Custom -> value.name
}

data class TaskDetails(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val category: Category,
    val isCompleted: Boolean = false,
)
