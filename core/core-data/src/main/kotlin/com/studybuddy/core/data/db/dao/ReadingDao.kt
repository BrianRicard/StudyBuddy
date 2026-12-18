package com.studybuddy.core.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingQuestionEntity
import com.studybuddy.core.data.db.entity.ReadingResultEntity
import kotlinx.coroutines.flow.Flow

data class PassageWithProgress(
    @Embedded val passage: ReadingPassageEntity,
    @Relation(parentColumn = "id", entityColumn = "passageId")
    val questions: List<ReadingQuestionEntity>,
    val bestScore: Int?,
    val bestTotal: Int?,
)

@Dao
interface ReadingDao {

    // Observe results as well as content so returning to the list shows the new best score.
    @Transaction
    @Query(
        """
        SELECT p.*, r.score AS bestScore, r.totalQuestions AS bestTotal
        FROM reading_passages p
        LEFT JOIN reading_results r ON r.id = (
            SELECT id FROM reading_results WHERE profileId = :profileId AND passageId = p.id
            ORDER BY score DESC, completedAt DESC, id DESC LIMIT 1
        )
        WHERE p.language = :language ORDER BY p.tier, p.title
        """,
    )
    fun getPassagesByLanguage(
        language: String,
        profileId: String,
    ): Flow<List<PassageWithProgress>>

    @Query("SELECT * FROM reading_passages WHERE id = :id")
    suspend fun getPassageById(id: String): ReadingPassageEntity?

    @Query("SELECT * FROM reading_questions WHERE passageId = :passageId ORDER BY questionIndex")
    suspend fun getQuestionsForPassage(passageId: String): List<ReadingQuestionEntity>

    @Query("SELECT * FROM reading_questions WHERE passageId = :passageId ORDER BY questionIndex")
    fun observeQuestionsForPassage(passageId: String): Flow<List<ReadingQuestionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPassages(passages: List<ReadingPassageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuestions(questions: List<ReadingQuestionEntity>)

    @Insert
    suspend fun insertResult(result: ReadingResultEntity): Long

    @Query(
        "SELECT * FROM reading_results WHERE profileId = :profileId AND passageId = :passageId " +
            "ORDER BY completedAt DESC",
    )
    fun getResultsForPassage(
        passageId: String,
        profileId: String,
    ): Flow<List<ReadingResultEntity>>

    @Query(
        "SELECT * FROM reading_results WHERE profileId = :profileId AND passageId = :passageId " +
            "ORDER BY score DESC, completedAt DESC, id DESC LIMIT 1",
    )
    suspend fun getBestResultForPassage(
        passageId: String,
        profileId: String,
    ): ReadingResultEntity?

    @Query("SELECT * FROM reading_results WHERE profileId = :profileId ORDER BY completedAt DESC")
    fun getAllResults(profileId: String): Flow<List<ReadingResultEntity>>

    @Query("DELETE FROM reading_passages WHERE id = :id AND source = 'USER_SCAN'")
    suspend fun deleteCustomPassage(id: String)

    @Query(
        """
        SELECT DISTINCT passageId FROM reading_results rr
        INNER JOIN reading_passages rp ON rr.passageId = rp.id
        WHERE rr.profileId = :profileId AND rp.tier = :tier AND rp.language = :language
        AND CAST(rr.score AS REAL) / rr.totalQuestions >= :minAccuracy
        """,
    )
    suspend fun getPassedPassageIds(
        profileId: String,
        tier: Int,
        language: String,
        minAccuracy: Float,
    ): List<String>

    @Transaction
    suspend fun insertPassagesWithQuestions(
        passages: List<ReadingPassageEntity>,
        questions: List<ReadingQuestionEntity>,
    ) {
        insertPassages(passages)
        insertQuestions(questions)
    }
}
