package com.mb.mylove.domain

/** The languages the app is offered in. Tags are BCP 47. */
object Languages {
    val supported: List<Pair<String, String>> = listOf(
        "en" to "English",
        "ta" to "தமிழ்",
        "hi" to "हिन्दी",
        "ar" to "العربية",
        "fr" to "Français",
        "ja" to "日本語",
        "zh" to "简体中文",
        "es" to "Español",
        "de" to "Deutsch",
    )

    fun isSupported(languageCode: String): Boolean =
        supported.any { it.first.equals(languageCode, ignoreCase = true) }
}
