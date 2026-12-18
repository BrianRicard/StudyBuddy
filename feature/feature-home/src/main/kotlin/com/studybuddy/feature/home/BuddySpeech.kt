package com.studybuddy.feature.home

import java.util.Locale

/** Match the room's French/English strings, preserving regional preferences when possible. */
internal fun buddySpeechLocale(
    tag: String,
    system: Locale,
): Locale {
    val preferred = if (tag.isBlank() || tag.equals("system", ignoreCase = true)) {
        system
    } else {
        Locale.forLanguageTag(tag.trim().replace('_', '-'))
    }
    val room = if (preferred.language == "fr" || preferred.language == "en") preferred else Locale.ENGLISH
    return if (room.country.isEmpty() && room.language == system.language) system else room
}
