package com.studybuddy.core.data.mapper

import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import kotlinx.datetime.Instant

fun DicteeListEntity.toDomain(
    wordCount: Int = 0,
    masteredCount: Int = 0,
) = DicteeList(
    id = id,
    profileId = profileId,
    title = title,
    language = language,
    wordCount = wordCount,
    masteredCount = masteredCount,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
    updatedAt = Instant.fromEpochMilliseconds(updatedAt),
)

fun DicteeList.toEntity() = DicteeListEntity(
    id = id,
    profileId = profileId,
    title = title,
    language = language,
    createdAt = createdAt.toEpochMilliseconds(),
    updatedAt = updatedAt.toEpochMilliseconds(),
)

fun DicteeWordEntity.toDomain() = DicteeWord(
    id = id,
    listId = listId,
    word = word,
    mastered = mastered && DicteeWordGardenScheduler.qualifiesForMastery(attempts, correctCount),
    attempts = attempts,
    correctCount = correctCount,
    lastAttemptAt = lastAttemptAt?.let { Instant.fromEpochMilliseconds(it) },
)

fun DicteeWord.toEntity() = DicteeWordEntity(
    id = id,
    listId = listId,
    word = word,
    mastered = mastered,
    attempts = attempts,
    correctCount = correctCount,
    lastAttemptAt = lastAttemptAt?.toEpochMilliseconds(),
)

// Match only original, app-generated IDs. Older devices used unscoped IDs, then
// appended the owning profile ID. Personal lists and workbook units are separate.
private val retiredIds = (1..17).map { "fr_dictee_" + it.toString().padStart(2, '0') }.toSet()

internal fun retiredFrenchList(
    id: String?,
    profileId: String,
): Boolean = id != null && (id in retiredIds || id.removeSuffix("_$profileId") in retiredIds)

internal val DicteeListEntity.isRetired: Boolean
    get() = language == "fr" && retiredFrenchList(id, profileId)
