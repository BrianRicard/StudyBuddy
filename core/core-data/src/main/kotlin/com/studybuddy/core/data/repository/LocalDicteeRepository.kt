package com.studybuddy.core.data.repository

import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.mapper.isRetired
import com.studybuddy.core.data.mapper.toDomain
import com.studybuddy.core.data.mapper.toEntity
import com.studybuddy.core.data.network.BundledDicteeListLoader
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.DicteeWord
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import com.studybuddy.core.domain.repository.DicteeRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

@Singleton
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LocalDicteeRepository @Inject constructor(
    private val dao: DicteeDao,
    private val bundledDicteeListLoader: BundledDicteeListLoader,
) : DicteeRepository {

    override fun getListsForProfile(profileId: String): Flow<List<DicteeList>> =
        dao.getListsForProfile(profileId).flatMapLatest { stored ->
            // Keep the former units and their attempt history in backups, out of active practice.
            // Personal lists keep their recency order. A new batch must not split the book in two.
            val (workbook, personal) = stored.filterNot { it.isRetired }.partition {
                it.id.startsWith("fr_dictee_unite_")
            }
            val lists = personal + workbook.sortedBy { it.id }
            if (lists.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(
                    lists.map { entity ->
                        combine(
                            dao.getWordCount(entity.id),
                            dao.getMasteredCount(entity.id),
                        ) { wc, mc -> entity.toDomain(wordCount = wc, masteredCount = mc) }
                    },
                ) { it.toList() }
            }
        }

    override fun getList(listId: String): Flow<DicteeList?> = dao.getList(listId).flatMapLatest { entity ->
        if (entity == null || entity.isRetired) {
            flowOf(null)
        } else {
            combine(
                dao.getWordCount(entity.id),
                dao.getMasteredCount(entity.id),
            ) { wc, mc -> entity.toDomain(wordCount = wc, masteredCount = mc) }
        }
    }

    override fun getWordsForList(listId: String): Flow<List<DicteeWord>> =
        dao.getWordsForList(listId).map { words -> words.map { it.toDomain() } }

    override fun getWordsForLists(listIds: List<String>): Flow<List<DicteeWord>> =
        dao.getWordsForLists(listIds).map { words -> words.map { it.toDomain() } }

    override suspend fun createList(list: DicteeList) {
        dao.insertList(list.toEntity())
    }

    override suspend fun updateList(list: DicteeList) {
        dao.updateList(list.toEntity())
    }

    override suspend fun deleteList(listId: String) {
        dao.deleteList(listId)
    }

    override suspend fun addWord(word: DicteeWord) {
        dao.insertWord(word.toEntity())
    }

    override suspend fun updateWord(word: DicteeWord) {
        dao.updateWord(word.toEntity())
    }

    override suspend fun recordAttempt(
        profileId: String,
        wordId: String,
        correct: Boolean,
    ) {
        dao.recordAttempt(profileId, wordId) { latest ->
            DicteeWordGardenScheduler.recordAttempt(latest.toDomain(), correct, Clock.System.now()).toEntity()
        }
    }

    override suspend fun deleteWord(wordId: String) {
        dao.deleteWord(wordId)
    }

    override suspend fun seedDefaultLists(profileId: String) {
        val now = Clock.System.now()
        // Content-based guard: never touch a bundled list that already exists.
        // The "seeded" DataStore flag is false on any fresh install, but a
        // restored backup may already contain these exact list ids — and
        // insertList uses ON CONFLICT REPLACE, whose delete cascades to every
        // restored word. Re-seeding over restored data silently wiped all
        // dictée progress (mastered flags, attempts) after a restore.
        val owners = dao.getAllLists().associate { it.id to it.profileId }
        bundledDicteeListLoader.loadFrenchLists().forEach { bundled ->
            // Legacy installations may have assigned the original ID to any child.
            val scopedId = "${bundled.id}_$profileId"
            if (owners[bundled.id] == profileId || scopedId in owners) return@forEach
            val listId = if (profileId == AppConstants.DEFAULT_PROFILE_ID && bundled.id !in owners) {
                bundled.id
            } else {
                scopedId
            }
            val list = DicteeList(
                id = listId,
                profileId = profileId,
                title = bundled.title,
                language = bundled.language,
                createdAt = now,
                updatedAt = now,
            )
            val words = bundled.words.map { word ->
                DicteeWord(
                    id = UUID.randomUUID().toString(),
                    listId = listId,
                    word = word,
                ).toEntity()
            }
            dao.installUnit(list.toEntity(), words)
        }
    }

    override suspend fun sync() { /* no-op: cloud migration hook */ }
}
