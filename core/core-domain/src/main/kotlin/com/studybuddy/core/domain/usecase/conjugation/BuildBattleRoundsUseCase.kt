package com.studybuddy.core.domain.usecase.conjugation

import com.studybuddy.core.domain.model.conjugation.BattleRound
import com.studybuddy.core.domain.model.conjugation.ConjugationPerson
import com.studybuddy.core.domain.model.conjugation.ConjugationStage
import com.studybuddy.core.domain.model.conjugation.ConjugationStages
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.QuestChapter
import javax.inject.Inject
import kotlin.random.Random

/**
 * Builds the question list for a battle: one round per person for the stage's
 * verb & tense (shuffled), plus review rounds from earlier stages so prior verbs
 * and tenses stay fresh.
 *
 * Advanced chapters mix in sentence-in-context prompts and cross-tense distractors
 * so learners actively connect temporal cues (*Hier*, *Autrefois*, *Demain*) to
 * the right conjugated form.
 */
class BuildBattleRoundsUseCase @Inject constructor() {

    operator fun invoke(
        stage: ConjugationStage,
        random: Random = Random.Default,
    ): List<BattleRound> {
        val shuffledPersons = ConjugationPerson.entries.shuffled(random)
        val useContextAll = stage.chapter != QuestChapter.CHAPTER_1_PRESENT
        val mainRounds = shuffledPersons.mapIndexed { idx, person ->
            val includeContext = useContextAll || idx % 2 == 0
            round(
                stage = stage,
                person = person,
                isReview = false,
                includeContext = includeContext,
                includeCrossTenseDistractor = useContextAll || stage.tense != ConjugationTense.PRESENT,
                random = random,
            )
        }

        val reviewCount = when (stage.chapter) {
            QuestChapter.CHAPTER_1_PRESENT -> REVIEW_ROUND_COUNT
            QuestChapter.CHAPTER_2_EXPLORER -> EXPLORER_REVIEW_ROUND_COUNT
            QuestChapter.CHAPTER_3_CHAMPION -> CHAMPION_REVIEW_ROUND_COUNT
        }

        val earlierStages = ConjugationStages.all.filter { it.order < stage.order }
        val reviewRounds = earlierStages
            .flatMap { earlier -> ConjugationPerson.entries.map { earlier to it } }
            .shuffled(random)
            .take(reviewCount)
            .map { (earlierStage, person) ->
                round(
                    stage = earlierStage,
                    person = person,
                    isReview = true,
                    includeContext = earlierStage.chapter != QuestChapter.CHAPTER_1_PRESENT,
                    includeCrossTenseDistractor = earlierStage.tense != ConjugationTense.PRESENT,
                    random = random,
                )
            }

        return (mainRounds + reviewRounds).shuffled(random)
    }

    private fun round(
        stage: ConjugationStage,
        person: ConjugationPerson,
        isReview: Boolean,
        includeContext: Boolean,
        includeCrossTenseDistractor: Boolean,
        random: Random,
    ): BattleRound {
        val verb = stage.verb
        val tense = stage.tense
        val cue = verb.cue(tense, person)
        val correct = cue.answer
        val distractors = mutableListOf<String>()

        if (includeCrossTenseDistractor) {
            val crossTenseCandidate = ConjugationTense.entries
                .filter { it != tense }
                .map { verb.cue(it, person).answer }
                .distinct()
                .filterNot { it in cue.acceptedForms }
                .shuffled(random)
                .firstOrNull()
            if (crossTenseCandidate != null) {
                distractors.add(crossTenseCandidate)
            }
        }

        val sameTensePool = ConjugationPerson.entries.map { verb.cue(tense, it).answer }
            .distinct()
            .filter { it !in cue.acceptedForms && it !in distractors }
            .shuffled(random)

        for (candidate in sameTensePool) {
            if (distractors.size >= OPTION_COUNT - 1) break
            distractors.add(candidate)
        }

        // Fallback to cross-tense forms if a tense has fewer than 4 unique forms
        if (distractors.size < OPTION_COUNT - 1) {
            val extraPool = verb.tenses.values
                .flatMap { it.values }
                .distinct()
                .filter { it !in cue.acceptedForms && it !in distractors }
                .shuffled(random)
            for (candidate in extraPool) {
                if (distractors.size >= OPTION_COUNT - 1) break
                distractors.add(candidate)
            }
        }

        val options = (distractors.take(OPTION_COUNT - 1) + correct).shuffled(random)
        require(options.size == OPTION_COUNT) {
            "${verb.infinitive} ($tense) has too few distinct forms for $OPTION_COUNT options"
        }
        return BattleRound(
            verb = verb,
            person = person,
            tense = tense,
            options = options,
            isReview = isReview,
            contextSentence = if (includeContext) stage.buildContextSentence(person) else null,
        )
    }

    companion object {
        const val OPTION_COUNT = 4
        const val REVIEW_ROUND_COUNT = 2
        const val EXPLORER_REVIEW_ROUND_COUNT = 3
        const val CHAMPION_REVIEW_ROUND_COUNT = 4
    }
}
