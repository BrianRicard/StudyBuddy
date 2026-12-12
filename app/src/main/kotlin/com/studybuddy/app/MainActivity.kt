package com.studybuddy.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.compose.rememberNavController
import com.studybuddy.app.navigation.StudyBuddyNavHost
import com.studybuddy.app.navigation.StudyBuddyScaffold
import com.studybuddy.core.common.audio.LessonAudio
import com.studybuddy.core.domain.model.AvatarConfig
import com.studybuddy.core.domain.repository.AvatarRepository
import com.studybuddy.core.domain.repository.ProfileRepository
import com.studybuddy.core.domain.repository.SettingsRepository
import com.studybuddy.core.ui.adaptive.LayoutType
import com.studybuddy.core.ui.adaptive.LocalLayoutType
import com.studybuddy.core.ui.components.LocalClubhouseCompanion
import com.studybuddy.core.ui.components.rememberClubhouseCompanion
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import com.studybuddy.core.ui.sound.SoundEffectPlayer
import com.studybuddy.core.ui.theme.AccessibilityConfig
import com.studybuddy.core.ui.theme.ReadingOverlayTint
import com.studybuddy.core.ui.theme.StudyBuddyTheme
import com.studybuddy.core.ui.theme.ThemeConfig
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var profileRepository: ProfileRepository

    @Inject
    lateinit var avatarRepository: AvatarRepository

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class, ExperimentalCoroutinesApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                try {
                    combine(settingsRepository.isSoundEnabled(), LessonAudio.active) { enabled, busy ->
                        enabled && !busy
                    }.collect { SoundEffectPlayer.setEnabled(it) }
                } finally {
                    SoundEffectPlayer.setEnabled(false)
                }
            }
        }
        setContent {
            // The compatibility switch follows this device's WebGL support.
            // Room progress and the sound preference still belong to each child.
            val displayPrefs = remember { getSharedPreferences("display", MODE_PRIVATE) }
            var clubhouse by remember { mutableStateOf(displayPrefs.getBoolean("clubhouse", true)) }
            val windowSizeClass = calculateWindowSizeClass(this)
            val layoutType = when (windowSizeClass.widthSizeClass) {
                WindowWidthSizeClass.Compact -> LayoutType.COMPACT
                WindowWidthSizeClass.Medium -> LayoutType.MEDIUM
                WindowWidthSizeClass.Expanded -> LayoutType.EXPANDED
                else -> LayoutType.COMPACT
            }

            val themeId by settingsRepository.getSelectedTheme()
                .collectAsState(initial = "sunset")
            val selectedEffect by settingsRepository.getSelectedEffect()
                .collectAsState(initial = "effect_confetti")
            val selectedSound by settingsRepository.getSelectedSound()
                .collectAsState(initial = "sound_chime")
            val soundEnabled by settingsRepository.isSoundEnabled()
                .collectAsState(initial = false)
            val isOnboardingComplete by settingsRepository.isOnboardingComplete()
                .collectAsState(initial = null)
            val locale by settingsRepository.getAppLocale()
                .collectAsState(initial = null)
            val dyslexiaMode by settingsRepository.isDyslexiaModeEnabled()
                .collectAsState(initial = false)
            val readingOverlayTintId by settingsRepository.getReadingOverlayTint()
                .collectAsState(initial = "none")
            val readingRulerEnabled by settingsRepository.isReadingRulerEnabled()
                .collectAsState(initial = false)
            val syllableHighlightEnabled by settingsRepository.isSyllableHighlightEnabled()
                .collectAsState(initial = false)
            val slowReadAloud by settingsRepository.isSlowReadAloudEnabled()
                .collectAsState(initial = false)
            val dysgraphiaMode by settingsRepository.isDysgraphiaModeEnabled()
                .collectAsState(initial = false)
            val activeAvatarFlow = remember {
                profileRepository.getActiveProfile().flatMapLatest { profile ->
                    if (profile != null) {
                        avatarRepository.getAvatarConfig(profile.id).map { profile to (it ?: AvatarConfig.default()) }
                    } else {
                        flowOf(null to AvatarConfig.default())
                    }
                }
            }
            val avatar by activeAvatarFlow.collectAsState(initial = null to AvatarConfig.default())
            val companion = rememberClubhouseCompanion(if (clubhouse) avatar.first else null)

            LaunchedEffect(locale) {
                val targetLocale = locale ?: return@LaunchedEffect
                val appLocales = AppCompatDelegate.getApplicationLocales()
                val currentLang = if (!appLocales.isEmpty) {
                    appLocales[0]?.toLanguageTag()
                } else {
                    null
                }
                if (targetLocale != currentLang) {
                    AppCompatDelegate.setApplicationLocales(
                        LocaleListCompat.forLanguageTags(targetLocale),
                    )
                }
            }

            val themeConfig = ThemeConfig.fromId(themeId)
            val accessibilityConfig = AccessibilityConfig(
                dyslexiaMode = dyslexiaMode,
                readingOverlayTint = ReadingOverlayTint.fromId(readingOverlayTintId),
                readingRulerEnabled = readingRulerEnabled,
                syllableHighlightEnabled = syllableHighlightEnabled,
                slowReadAloud = slowReadAloud,
                dysgraphiaMode = dysgraphiaMode,
            )

            CompositionLocalProvider(
                LocalLayoutType provides layoutType,
                LocalClubhouseCompanion provides companion,
            ) {
                StudyBuddyTheme(
                    themeConfig = themeConfig,
                    accessibilityConfig = accessibilityConfig,
                    selectedEffect = selectedEffect,
                    selectedSound = selectedSound,
                    soundEnabled = soundEnabled,
                    avatarConfig = avatar.second,
                    clubhouse = clubhouse,
                ) {
                    // Wait for DataStore to load before deciding start destination
                    if (isOnboardingComplete == null) {
                        return@StudyBuddyTheme
                    }

                    val startDestination = if (isOnboardingComplete == true) {
                        StudyBuddyRoutes.HOME
                    } else {
                        StudyBuddyRoutes.ONBOARDING
                    }

                    val navController = rememberNavController()

                    StudyBuddyScaffold(
                        navController = navController,
                        layoutType = layoutType,
                        clubhouse = clubhouse,
                    ) { modifier ->
                        StudyBuddyNavHost(
                            navController = navController,
                            startDestination = startDestination,
                            modifier = modifier,
                            clubhouse = clubhouse,
                            onClubhouseChanged = { enabled ->
                                displayPrefs.edit().putBoolean("clubhouse", enabled).apply()
                                clubhouse = enabled
                            },
                        )
                    }
                }
            }
        }
    }
}
