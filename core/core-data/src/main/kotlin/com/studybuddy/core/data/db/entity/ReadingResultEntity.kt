package com.studybuddy.core.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "reading_results",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("profileId", "passageId", "score")],
)
data class ReadingResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val passageId: String,
    val score: Int,
    val totalQuestions: Int,
    val pointsEarned: Int,
    val readingTimeMs: Long,
    val questionsTimeMs: Long,
    val completedAt: Long,
    val allCorrectFirstTry: Boolean,
    // Null only for scores saved before schema 10.
    val profileId: String?,
)
