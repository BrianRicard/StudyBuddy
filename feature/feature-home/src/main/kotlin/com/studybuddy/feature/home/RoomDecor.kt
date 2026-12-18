package com.studybuddy.feature.home

import android.content.Context
import androidx.annotation.StringRes
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** IDs are persisted independently of resource names and catalog order. */
enum class RoomDecor(val id: String, @StringRes val label: Int, val earnedStars: Long) {
    RUG("rug", R.string.room_rug, 0),
    LAMP("lamp", R.string.room_lamp, 0),
    BEAR("bear", R.string.room_bear, 30),
    FLOWERS("flowers", R.string.room_flowers, 80),
    LIGHTS("lights", R.string.room_lights, 160),
    MOBILE("mobile", R.string.room_mobile, 300),
    ;

    companion object {
        val starter = setOf(RUG, LAMP)

        fun fromIds(ids: Set<String>?): Set<RoomDecor> =
            if (ids == null) starter else entries.filterTo(mutableSetOf()) { it.id in ids }
    }
}

/** Only placement is saved. The child's point history remains the source of unlocks. */
class RoomDecorStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val preferences by lazy { context.getSharedPreferences("buddy_room", Context.MODE_PRIVATE) }

    suspend fun read(profileId: String): Set<RoomDecor> = withContext(Dispatchers.IO) {
        RoomDecor.fromIds(preferences.getStringSet(profileId, null))
    }

    fun save(
        profileId: String,
        selected: Set<RoomDecor>,
    ) {
        preferences.edit().putStringSet(profileId, selected.mapTo(mutableSetOf()) { it.id }).apply()
    }
}
