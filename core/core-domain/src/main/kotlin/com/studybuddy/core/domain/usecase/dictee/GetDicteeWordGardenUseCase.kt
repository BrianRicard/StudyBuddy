package com.studybuddy.core.domain.usecase.dictee

import com.studybuddy.core.domain.model.DicteeWordGardenScheduler
import com.studybuddy.core.domain.model.WordGardenSummary
import com.studybuddy.core.domain.repository.DicteeRepository
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock

/**
 * Observes all spelling lists for a profile and computes the child's spaced-repetition
 * Word Garden summary (due words prioritized by Leitner stage and age).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GetDicteeWordGardenUseCase @Inject constructor(
    private val dicteeRepository: DicteeRepository,
) {
    operator fun invoke(profileId: String): Flow<WordGardenSummary> =
        dicteeRepository.getListsForProfile(profileId).flatMapLatest { lists ->
            if (lists.isEmpty()) {
                flowOf(WordGardenSummary())
            } else {
                val listIds = lists.map { it.id }
                dicteeRepository.getWordsForLists(listIds).map { words ->
                    DicteeWordGardenScheduler.buildSummary(
                        lists = lists,
                        words = words,
                        now = Clock.System.now(),
                    )
                }
            }
        }
}
