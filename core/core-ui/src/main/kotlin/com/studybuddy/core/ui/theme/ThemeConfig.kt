package com.studybuddy.core.ui.theme

enum class ThemeConfig(val displayName: String) {
    Sunset("Sunset"),
    Ocean("Ocean"),
    Forest("Forest"),
    Galaxy("Galaxy"),
    Candy("Candy"),
    Arctic("Arctic"),
    Maple("Maple"),
    ;

    companion object {
        fun fromId(id: String): ThemeConfig {
            val normalized = id.removePrefix("theme_").lowercase()
            return entries.firstOrNull { it.name.lowercase() == normalized } ?: Sunset
        }
    }
}
