package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.RepeatedTest
import org.junit.jupiter.api.RepetitionInfo
import org.junit.jupiter.api.Test

class BuildBattleRoundsUseCaseTest {

    private val useCase = BuildBattleRoundsUseCase()

    @RepeatedTest(100)
    fun `rounds satisfy all constraints for every stage`(repetitionInfo: RepetitionInfo) {
        val random = Random(repetitionInfo.currentRepetition.toLong())

        ConjugationStages.all.forEach { stage ->
            val rounds = useCase(stage, random)
            val mainRounds = rounds.filterNot { it.isReview }
            val reviewRounds = rounds.filter { it.isReview }

            // Exactly one main round per person, all for the stage verb & tense.
            assertEquals(ConjugationPerson.entries.toSet(), mainRounds.map { it.person }.toSet())
            assertTrue(mainRounds.all { it.verb.id == stage.verb.id && it.tense == stage.tense })

            // Advanced chapters use sentence-in-context prompts for every main round.
            if (stage.chapter != QuestChapter.CHAPTER_1_PRESENT) {
                assertTrue(
                    mainRounds.all { it.contextSentence != null && it.contextSentence!!.contains("___") },
                    "Stage ${stage.id} must provide context sentences on all main rounds",
                )
            }

            // Review rounds drill earlier stages only; stage 1 has none.
            val expectedReviews = when {
                stage.order == 1 -> 0
                stage.chapter == QuestChapter.CHAPTER_1_PRESENT -> BuildBattleRoundsUseCase.REVIEW_ROUND_COUNT
                stage.chapter == QuestChapter.CHAPTER_2_EXPLORER -> BuildBattleRoundsUseCase.EXPLORER_REVIEW_ROUND_COUNT
                else -> BuildBattleRoundsUseCase.CHAMPION_REVIEW_ROUND_COUNT
            }
            assertEquals(expectedReviews, reviewRounds.size, "Stage ${stage.id} review count")
            val earlierPairs = ConjugationStages.all
                .filter { it.order < stage.order }
                .map { it.verb.id to it.tense }
                .toSet()
            assertTrue(reviewRounds.all { (it.verb.id to it.tense) in earlierPairs })

            rounds.forEach { round ->
                assertEquals(BuildBattleRoundsUseCase.OPTION_COUNT, round.options.size)
                assertEquals(round.options.size, round.options.toSet().size, "options must be unique")
                assertTrue(round.correctForm in round.options, "correct form must be an option")
                val cue = round.verb.cue(round.tense, round.person)
                assertEquals(cue.answer, round.correctForm)
                assertEquals(1, round.options.count { it in cue.acceptedForms })
            }
        }
    }

    @RepeatedTest(20)
    fun `review rounds never repeat a question`(repetitionInfo: RepetitionInfo) {
        val random = Random(repetitionInfo.currentRepetition.toLong())

        ConjugationStages.all.forEach { stage ->
            val reviewKeys = useCase(stage, random)
                .filter { it.isReview }
                .map { Triple(it.verb.id, it.tense, it.person) }
            assertEquals(reviewKeys.size, reviewKeys.toSet().size, "duplicate review question")
        }
    }

    @Test
    fun `every stage verb has enough distinct forms across its tenses for a full option set`() {
        ConjugationStages.all.forEach { stage ->
            assertTrue(
                stage.verb.tenses.values.flatMap { it.values }.distinct().size >= BuildBattleRoundsUseCase.OPTION_COUNT,
                "${stage.verb.infinitive} cannot fill ${BuildBattleRoundsUseCase.OPTION_COUNT} options",
            )
        }
    }

    @Test
    fun `same seed produces the same rounds`() {
        val stage = ConjugationStages.all.last()
        assertEquals(useCase(stage, Random(42)), useCase(stage, Random(42)))
    }
}
