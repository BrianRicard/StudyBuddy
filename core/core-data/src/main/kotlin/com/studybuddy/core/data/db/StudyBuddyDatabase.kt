package com.studybuddy.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.studybuddy.core.data.db.dao.AtelierReviewDao
import com.studybuddy.core.data.db.dao.AvatarDao
import com.studybuddy.core.data.db.dao.BackupDao
import com.studybuddy.core.data.db.dao.ConjugationDao
import com.studybuddy.core.data.db.dao.DicteeDao
import com.studybuddy.core.data.db.dao.MathDao
import com.studybuddy.core.data.db.dao.MathFactsReviewDao
import com.studybuddy.core.data.db.dao.PlanDao
import com.studybuddy.core.data.db.dao.PoemDao
import com.studybuddy.core.data.db.dao.PointsDao
import com.studybuddy.core.data.db.dao.ProfileDao
import com.studybuddy.core.data.db.dao.ReadingDao
import com.studybuddy.core.data.db.dao.RewardsDao
import com.studybuddy.core.data.db.dao.VoicePackDao
import com.studybuddy.core.data.db.entity.AtelierReviewEntity
import com.studybuddy.core.data.db.entity.AvatarConfigEntity
import com.studybuddy.core.data.db.entity.CachedPoemEntity
import com.studybuddy.core.data.db.entity.ClubhouseRoomEntity
import com.studybuddy.core.data.db.entity.ConjugationProgressEntity
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.data.db.entity.FavouritePoemEntity
import com.studybuddy.core.data.db.entity.MathFactReviewEntity
import com.studybuddy.core.data.db.entity.MathSessionEntity
import com.studybuddy.core.data.db.entity.OwnedRewardEntity
import com.studybuddy.core.data.db.entity.PlanActivityEntity
import com.studybuddy.core.data.db.entity.PlanTaskEntity
import com.studybuddy.core.data.db.entity.PointEventEntity
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingQuestionEntity
import com.studybuddy.core.data.db.entity.ReadingResultEntity
import com.studybuddy.core.data.db.entity.ReadingSessionEntity
import com.studybuddy.core.data.db.entity.UserPoemEntity
import com.studybuddy.core.data.db.entity.VoicePackEntity

@Database(
    entities = [
        ProfileEntity::class,
        DicteeListEntity::class,
        DicteeWordEntity::class,
        MathSessionEntity::class,
        PointEventEntity::class,
        AvatarConfigEntity::class,
        OwnedRewardEntity::class,
        VoicePackEntity::class,
        CachedPoemEntity::class,
        FavouritePoemEntity::class,
        ReadingSessionEntity::class,
        UserPoemEntity::class,
        ReadingPassageEntity::class,
        ReadingQuestionEntity::class,
        ReadingResultEntity::class,
        ConjugationProgressEntity::class,
        AtelierReviewEntity::class,
        MathFactReviewEntity::class,
        PlanTaskEntity::class,
        PlanActivityEntity::class,
        ClubhouseRoomEntity::class,
    ],
    version = 10,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class StudyBuddyDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun dicteeDao(): DicteeDao
    abstract fun mathDao(): MathDao
    abstract fun pointsDao(): PointsDao
    abstract fun avatarDao(): AvatarDao
    abstract fun rewardsDao(): RewardsDao
    abstract fun voicePackDao(): VoicePackDao
    abstract fun poemDao(): PoemDao
    abstract fun readingDao(): ReadingDao
    abstract fun conjugationDao(): ConjugationDao
    abstract fun atelierReviewDao(): AtelierReviewDao

    abstract fun mathFactsReviewDao(): MathFactsReviewDao

    abstract fun planDao(): PlanDao
    abstract fun backupDao(): BackupDao
}
