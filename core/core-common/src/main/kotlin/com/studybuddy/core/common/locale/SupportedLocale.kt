package com.studybuddy.core.common.locale

import java.util.Locale

/**
 * Supported languages for the StudyBuddy app.
 * Each dictée list stores its own language independently of the app UI locale.
 */
enum class SupportedLocale(val code: String, val displayName: String, val javaLocale: Locale) {
    FRENCH("fr", "Français", Locale.FRENCH),
    ENGLISH("en", "English", Locale.ENGLISH),
    GERMAN("de", "Deutsch", Locale.GERMAN),
    ;

    companion object {
        private fun parse(code: String): Locale = Locale.forLanguageTag(code.trim().replace('_', '-'))

        fun fromCode(code: String): SupportedLocale {
            val language = parse(code).language
            return entries.firstOrNull { it.code == language } ?: ENGLISH
        }

        /** Preserve the region of supported voices. A list may use e.g. FR, fr_CA or fr-CA. */
        fun voiceLocale(code: String): Locale {
            val locale = parse(code)
            return locale.takeIf { entries.any { entry -> entry.code == locale.language } } ?: Locale.ENGLISH
        }

        /** Keep any unsupported import labels intact rather than mislabelling a list as English. */
        fun normalizedTag(code: String): String {
            val locale = parse(code)
            return if (entries.any { it.code == locale.language }) locale.toLanguageTag() else code.trim()
        }
    }
}
