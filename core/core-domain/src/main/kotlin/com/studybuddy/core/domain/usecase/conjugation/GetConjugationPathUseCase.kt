package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.domain.model.conjugation.ConjugationPathStage
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import com.studybuddy.core.domain.repository.ConjugationRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Emits the quest path: every stage with its progress and lock state.
 *
 * The opening stage of each [QuestChapter] starts unlocked so learners at higher
 * grade levels can jump straight into Explorer (irregulars & imparfait) or Champion
 * (futur, passé composé, conditionnel). Within a chapter, each later stage unlocks
 * once the previous stage in that chapter is completed.
 */
class GetConjugationPathUseCase @Inject constructor(
    private val repository: ConjugationRepository,
) {
    operator fun invoke(profileId: String): Flow<List<ConjugationPathStage>> =
        repository.getProgressForProfile(profileId).map { progress ->
            val byStage = progress.groupBy { it.stageId }
            var currentChapter: QuestChapter? = null
            var previousCompleted = true
            ConjugationStages.all.map { stage ->
                if (stage.chapter != currentChapter) {
                    currentChapter = stage.chapter
                    previousCompleted = true
                }
                val stepProgress = byStage[stage.id].orEmpty().associateBy { it.step }
                val pathStage = ConjugationPathStage(
                    stage = stage,
                    stepProgress = stepProgress,
                    isUnlocked = previousCompleted,
                )
                previousCompleted = pathStage.isCompleted
                pathStage
            }
        }
}
