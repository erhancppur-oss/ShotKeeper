package com.maximasoft.shotkeeper.ui

import androidx.annotation.StringRes
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.data.Category

@StringRes
fun categoryLabel(c: Category): Int = when (c) {
    Category.FINANCE -> R.string.cat_finance
    Category.CODES -> R.string.cat_codes
    Category.NOTES -> R.string.cat_notes
    Category.SHOPPING -> R.string.cat_shopping
    Category.OTHER -> R.string.cat_other
    Category.UNSORTED -> R.string.cat_unsorted
}

/** Language tag to its own name (never translated). Empty tag = follow the phone. */
val LANGUAGES: List<Pair<String, String>> = listOf(
    "en" to "English",
    "tr" to "Türkçe",
    "de" to "Deutsch",
    "es" to "Español",
    "fr" to "Français",
    "it" to "Italiano",
    "pt" to "Português",
    "ru" to "Русский",
    "ar" to "العربية",
    "hi" to "हिन्दी",
    "in" to "Bahasa Indonesia",
    "ja" to "日本語",
    "ko" to "한국어",
    "zh-CN" to "简体中文",
)
