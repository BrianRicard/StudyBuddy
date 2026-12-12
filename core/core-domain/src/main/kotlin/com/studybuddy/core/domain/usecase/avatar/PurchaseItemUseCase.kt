package com.studybuddy.core.domain.usecase.avatar

import com.studybuddy.core.domain.model.RewardItem
import com.studybuddy.core.domain.repository.PointsRepository
import com.studybuddy.core.domain.repository.RewardsRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.first

/** Both repositories participate in one serialized, all-or-nothing purchase. */
fun interface PurchaseTransaction {
    suspend fun run(block: suspend () -> PurchaseResult): PurchaseResult
}

class PurchaseItemUseCase @Inject constructor(
    private val rewardsRepository: RewardsRepository,
    private val pointsRepository: PointsRepository,
    private val transaction: PurchaseTransaction,
) {
    suspend operator fun invoke(
        profileId: String,
        item: RewardItem,
    ): PurchaseResult = transaction.run {
        require(item.cost >= 0)
        // A second confirmation may arrive before the first grant reaches the UI.
        if (rewardsRepository.isRewardOwned(profileId, item.id).first()) {
            return@run PurchaseResult.AlreadyOwned
        }
        val totalPoints = pointsRepository.getTotalPoints(profileId).first()
        if (totalPoints < item.cost) {
            return@run PurchaseResult.InsufficientPoints(
                needed = item.cost.toLong() - totalPoints,
            )
        }
        if (item.cost > 0) {
            pointsRepository.deductPoints(profileId, item.cost, "Purchased: ${item.name}")
        }
        rewardsRepository.purchaseReward(profileId, item)
        PurchaseResult.Success
    }
}

sealed interface PurchaseResult {
    data object Success : PurchaseResult
    data object AlreadyOwned : PurchaseResult
    data class InsufficientPoints(val needed: Long) : PurchaseResult
}
