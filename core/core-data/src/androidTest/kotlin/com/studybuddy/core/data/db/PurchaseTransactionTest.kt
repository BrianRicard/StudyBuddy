package com.studybuddy.core.data.db

import android.database.SQLException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.studybuddy.core.data.db.entity.PointEventEntity
import com.studybuddy.core.data.db.entity.ProfileEntity
import com.studybuddy.core.data.di.DatabaseModule
import com.studybuddy.core.data.repository.LocalParentPlanRepository
import com.studybuddy.core.data.repository.LocalPointsRepository
import com.studybuddy.core.data.repository.LocalRewardsRepository
import com.studybuddy.core.domain.model.RewardCatalog
import com.studybuddy.core.domain.usecase.avatar.PurchaseItemUseCase
import com.studybuddy.core.domain.usecase.avatar.PurchaseResult
import java.util.UUID
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PurchaseTransactionTest {
    private lateinit var db: StudyBuddyDatabase
    private lateinit var purchase: PurchaseItemUseCase
    private val crown = requireNotNull(RewardCatalog.getItemById("hat_crown"))

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            StudyBuddyDatabase::class.java,
        ).build()
        purchase = PurchaseItemUseCase(
            LocalRewardsRepository(db.rewardsDao()),
            LocalPointsRepository(db.pointsDao(), LocalParentPlanRepository(db.planDao())),
            DatabaseModule.providePurchaseTransaction(db),
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    private suspend fun seed(profile: String) {
        db.profileDao().insert(ProfileEntity(id = profile, name = profile, createdAt = 1, updatedAt = 1))
        db.pointsDao().insert(
            PointEventEntity(
                id = UUID.randomUUID().toString(),
                profileId = profile,
                source = "MATH",
                points = crown.cost,
                reason = "Practice",
                timestamp = 1,
            ),
        )
    }

    @Test
    fun concurrentConfirmationsChargeOnceAndRespectProfileOwnership() = runTest {
        seed("A")
        seed("B")
        val results = List(2) { async { purchase("A", crown) } }.awaitAll()
        assertEquals(setOf(PurchaseResult.Success, PurchaseResult.AlreadyOwned), results.toSet())
        assertEquals(0L, db.pointsDao().getTotalPoints("A").first())
        assertEquals(1, db.rewardsDao().getOwnedRewards("A").first().size)
        assertEquals(PurchaseResult.Success, purchase("B", crown))
    }

    @Test
    fun concurrentItemsCannotSpendTheSameStars() = runTest {
        seed("A")
        val cape = requireNotNull(RewardCatalog.getItemById("outfit_cape")).copy(cost = crown.cost)
        val results = listOf(crown, cape).map { async { purchase("A", it) } }.awaitAll()
        assertEquals(1, results.count { it == PurchaseResult.Success })
        assertTrue(PurchaseResult.InsufficientPoints(crown.cost.toLong()) in results)
        assertEquals(0L, db.pointsDao().getTotalPoints("A").first())
        assertEquals(1, db.rewardsDao().getOwnedRewards("A").first().size)
    }

    @Test
    fun failedGrantRollsBackTheDebit() = runTest {
        seed("A")
        db.openHelper.writableDatabase.execSQL(
            """CREATE TRIGGER reject_grant BEFORE INSERT ON owned_rewards
                BEGIN SELECT RAISE(ABORT, 'grant unavailable'); END""",
        )
        try {
            purchase("A", crown)
            fail("Expected a rejected grant")
        } catch (_: SQLException) {
            assertEquals(crown.cost.toLong(), db.pointsDao().getTotalPoints("A").first())
            assertTrue(db.rewardsDao().getOwnedRewards("A").first().isEmpty())
        }
    }
}
