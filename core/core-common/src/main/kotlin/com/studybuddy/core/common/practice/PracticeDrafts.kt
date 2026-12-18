package com.studybuddy.core.common.practice

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PracticeKey(
    val profileId: String,
    val profileCreatedAt: Long,
    val day: String,
    val subject: String,
    val mode: String,
    val target: String?,
    val style: String? = null,
)

/**
 * App-private, same-day drafts. Each exercise has a separate slot, including
 * individual table numbers and styles. The creation time distinguishes a
 * restored profile from the old child even if both use the default ID.
 */
@Singleton
class PracticeDrafts(
    private val clock: Clock = Clock.System,
    private val prefs: SharedPreferences? = null,
) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(
        prefs = context.getSharedPreferences("practice_drafts_v1", Context.MODE_PRIVATE),
    )

    @Serializable
    private data class Entry(val savedAt: Long, val eligible: Boolean, val data: String)

    private val entries = mutableMapOf<PracticeKey, Entry>()
    private var loaded = false

    fun today(): String = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.toString()

    @Synchronized
    private fun refresh() {
        if (!loaded) {
            prefs?.all?.forEach { (key, value) ->
                runCatching {
                    entries[Json.decodeFromString<PracticeKey>(key)] = Json.decodeFromString<Entry>(value as String)
                }.onFailure { prefs.edit().remove(key).apply() }
            }
            loaded = true
        }
        val day = today()
        entries.keys.filter { it.day != day }.forEach(::clear)
    }

    @Synchronized
    fun latest(
        profileId: String,
        profileCreatedAt: Long,
        subject: String,
        assignment: String?,
    ): PracticeKey? {
        refresh()
        return entries.filter { (key, entry) ->
            entry.eligible && key.profileId == profileId && key.profileCreatedAt == profileCreatedAt &&
                key.subject == subject && (assignment == null || key.target == assignment)
        }.maxByOrNull { it.value.savedAt }?.key
    }

    @Synchronized
    fun load(key: PracticeKey): String? {
        refresh()
        return entries[key]?.data
    }

    @Synchronized
    fun save(
        key: PracticeKey,
        eligible: Boolean,
        data: String,
    ) {
        refresh()
        val previous = entries[key]
        if (key.day != today() || (previous != null && previous.data == data && previous.eligible == eligible)) return
        val entry = Entry(clock.now().toEpochMilliseconds(), eligible, data)
        entries[key] = entry
        prefs?.edit()?.putString(Json.encodeToString(key), Json.encodeToString(entry))?.apply()
    }

    /** Explicit reset and restore must invalidate even a reused profile and day. */
    @Synchronized
    fun clearAll() {
        loaded = true
        entries.clear()
        prefs?.edit()?.clear()?.apply()
    }

    @Synchronized
    fun clear(key: PracticeKey) {
        entries.remove(key)
        prefs?.edit()?.remove(Json.encodeToString(key))?.apply()
    }
}
