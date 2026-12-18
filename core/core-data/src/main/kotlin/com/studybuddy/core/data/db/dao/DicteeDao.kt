package com.studybuddy.core.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler.MASTERY_MIN_ATTEMPTS
import com.studybuddy.core.domain.model.DicteeWordGardenScheduler.MASTERY_PERCENT
import kotlinx.coroutines.flow.Flow

@Dao
interface DicteeDao {
    @Query("SELECT * FROM dictee_lists WHERE profileId = :profileId ORDER BY updatedAt DESC, title ASC")
    fun getListsForProfile(profileId: String): Flow<List<DicteeListEntity>>

    @Query("SELECT * FROM dictee_lists WHERE id = :listId")
    fun getList(listId: String): Flow<DicteeListEntity?>

    @Query("SELECT * FROM dictee_words WHERE listId = :listId ORDER BY word ASC")
    fun getWordsForList(listId: String): Flow<List<DicteeWordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(list: DicteeListEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertListIfMissing(list: DicteeListEntity): Long

    // The child and parent screens can open the catalog concurrently. A second
    // seed must never REPLACE the first list or append another copy of its words.
    @Transaction
    suspend fun installUnit(
        list: DicteeListEntity,
        words: List<DicteeWordEntity>,
    ) {
        if (insertListIfMissing(list) != -1L) words.forEach { insertWord(it) }
    }

    @Update
    suspend fun updateList(list: DicteeListEntity)

    @Query("DELETE FROM dictee_lists WHERE id = :listId")
    suspend fun deleteList(listId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWord(word: DicteeWordEntity)

    @Update
    suspend fun updateWord(word: DicteeWordEntity)

    @Query(
        "SELECT w.* FROM dictee_words w JOIN dictee_lists l ON l.id = w.listId " +
            "WHERE w.id = :wordId AND l.profileId = :profileId",
    )
    suspend fun findOwnedWord(
        profileId: String,
        wordId: String,
    ): DicteeWordEntity?

    // Retrying or reopening a lesson must never overwrite intervening attempts.
    @Transaction
    suspend fun recordAttempt(
        profileId: String,
        wordId: String,
        merge: (DicteeWordEntity) -> DicteeWordEntity,
    ) {
        val current = findOwnedWord(profileId, wordId) ?: return
        updateWord(merge(current))
    }

    @Query("DELETE FROM dictee_words WHERE id = :wordId")
    suspend fun deleteWord(wordId: String)

    @Query("SELECT COUNT(*) FROM dictee_words WHERE listId = :listId")
    fun getWordCount(listId: String): Flow<Int>

    // Older versions set mastered after a single hit. Apply the garden's current
    // thresholds to those rows without rewriting a child's imported history.
    @Query(
        "SELECT COUNT(*) FROM dictee_words WHERE listId = :listId AND mastered = 1 " +
            "AND attempts >= $MASTERY_MIN_ATTEMPTS AND correctCount BETWEEN 0 AND attempts " +
            "AND correctCount * 100 >= attempts * $MASTERY_PERCENT",
    )
    fun getMasteredCount(listId: String): Flow<Int>

    @Query("SELECT * FROM dictee_words WHERE listId IN (:listIds) ORDER BY word ASC")
    fun getWordsForLists(listIds: List<String>): Flow<List<DicteeWordEntity>>

    @Query("SELECT * FROM dictee_lists")
    suspend fun getAllLists(): List<DicteeListEntity>

    @Query("SELECT * FROM dictee_words")
    suspend fun getAllWords(): List<DicteeWordEntity>
}
