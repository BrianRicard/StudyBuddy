package com.studybuddy.core.data.backup

import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.isHomeworkLanguage
import com.studybuddy.core.domain.model.isHomeworkList
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.validClubhouseState
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

internal const val BACKUP_FORMAT = "StudyBuddy"

private val originalSections = setOf(
    "dicteeLists",
    "dicteeWords",
    "mathSessions",
    "pointEvents",
    "avatarConfigs",
    "ownedRewards",
)
private val clubhouseSections = setOf("format", "planTasks", "planActivities", "clubhouseRooms")

/** Validate the envelope before Kotlin defaults can turn a missing section into an empty table. */
internal fun Json.decodeBackup(text: String): BackupData {
    val root = parseToJsonElement(text).jsonObject
    val version = root["version"]?.jsonPrimitive?.let {
        require(!it.isString)
        requireNotNull(it.intOrNull)
    } ?: when {
        // Early writers omitted defaults, including the version and unused sections.
        "mathFactReviews" in root -> 3
        "atelierReviews" in root -> 2
        else -> 1
    }
    require(version in 1..AppConstants.BACKUP_SCHEMA_VERSION)
    require("profiles" in root)
    if (version >= 5) {
        require(root.keys.containsAll(clubhouseSections))
    } else {
        require(clubhouseSections.none { it in root })
        require(originalSections.any { it in root } || "atelierReviews" in root || "mathFactReviews" in root)
        require(version >= 2 || "atelierReviews" !in root)
        require(version >= 3 || "mathFactReviews" !in root)
    }
    if (version >= 4) {
        require(root.keys.containsAll(originalSections))
        require("atelierReviews" in root && "mathFactReviews" in root)
    }
    return decodeFromJsonElement<BackupData>(root).copy(version = version).also { it.validate() }
}

private inline fun <T> List<T>.checkIds(id: (T) -> String) {
    val ids = mutableSetOf<String>()
    for (item in this) {
        val key = id(item)
        require(key.isNotBlank() && ids.add(key))
    }
}

/** Check foreign keys and unique indices before any REPLACE statement can silently drop rows. */
internal fun BackupData.validate() {
    require(format == BACKUP_FORMAT && profiles.isNotEmpty())
    profiles.checkIds { it.id }
    require(profiles.all { it.name.isNotBlank() && it.locale.isNotBlank() && it.createdAt >= 0 })
    val children = profiles.associateBy { it.id }
    dicteeLists.checkIds { it.id }
    require(dicteeLists.all { it.profileId in children })
    val lists = dicteeLists.mapTo(mutableSetOf()) { it.id }
    dicteeWords.checkIds { it.id }
    require(dicteeWords.all { it.listId in lists && it.correctCount in 0..it.attempts })
    mathSessions.checkIds { it.id }
    require(mathSessions.all { it.profileId in children && it.correctCount in 0..it.totalProblems })
    pointEvents.checkIds { it.id }
    require(pointEvents.all { it.profileId in children })
    avatarConfigs.checkIds { it.id }
    avatarConfigs.checkIds { it.profileId }
    require(avatarConfigs.all { it.profileId in children })
    ownedRewards.checkIds { it.id }
    require(ownedRewards.all { it.profileId in children && it.rewardId.isNotBlank() })
    require(ownedRewards.distinctBy { it.profileId to it.rewardId }.size == ownedRewards.size)
    atelierReviews.checkIds { it.id }
    require(atelierReviews.all { it.profileId in children })
    require(
        atelierReviews.distinctBy { listOf(it.profileId, it.verbId, it.tense, it.person) }.size == atelierReviews.size,
    )
    mathFactReviews.checkIds { it.id }
    require(mathFactReviews.all { it.profileId in children })
    require(
        mathFactReviews.distinctBy {
            Triple(it.profileId, it.tableNumber, it.multiplicand)
        }.size == mathFactReviews.size,
    )

    planTasks.checkIds { it.id }
    val homeworkLists = homeworkLists(dicteeLists, dicteeWords)
    for (task in planTasks) {
        require(task.profileId in children && task.dayOfWeek in 1..7)
        val mode = LearningMode.valueOf(task.mode)
        require(task.id == "${task.profileId}:${task.dayOfWeek}:${task.mode}")
        val homework = mode == LearningMode.DICTEE || mode == LearningMode.TABLES
        require(task.targetCount in 1..9 || (homework && task.targetCount == 0))
        val assignment = task.assignment ?: continue
        require(task.targetCount > 0)
        when (mode) {
            LearningMode.DICTEE -> require((assignment to task.profileId) in homeworkLists)
            LearningMode.TABLES -> require(MathFactsRoster.tables.any { it.toString() == assignment })
            else -> throw IllegalArgumentException("Unexpected assignment")
        }
    }
    planActivities.checkIds { it.id }
    for (activity in planActivities) {
        // A completed round may refer to a word list that was subsequently deleted.
        require(activity.profileId in children && activity.completedAt >= 0)
        LearningMode.valueOf(activity.mode)
        require(activity.correct in 0..activity.attempted)
        activity.review?.let {
            require(it.encodeToByteArray().size <= 65536)
            Json.decodeFromString<List<String>>(it)
        }
    }
    clubhouseRooms.checkIds { it.profileId }
    for (room in clubhouseRooms) {
        require(children[room.profileId]?.createdAt == room.createdAt)
        require(validClubhouseState(room.state))
    }
}

internal fun homeworkLists(
    dicteeLists: List<DicteeListBackup>,
    dicteeWords: List<DicteeWordBackup>,
): Set<Pair<String, String>> {
    val words = dicteeWords.groupBy({ it.listId }) { DicteeWord(it.id, it.listId, it.word) }
    return dicteeLists.filter { isHomeworkLanguage(it.language) && isHomeworkList(words[it.id].orEmpty()) }
        .mapTo(mutableSetOf()) { it.id to it.profileId }
}
