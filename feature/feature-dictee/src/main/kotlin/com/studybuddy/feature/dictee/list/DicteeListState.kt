package com.studybuddy.feature.dictee.list

import androidx.annotation.StringRes
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.conjugation.ConjugationTense
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.CONDITIONNEL
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.FUTUR
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.IMPARFAIT
import com.studybuddy.core.domain.model.conjugation.ConjugationTense.PRESENT
import com.studybuddy.core.domain.model.conjugation.ConjugationVerb
import com.studybuddy.core.domain.model.conjugation.FrenchVerbs
import com.studybuddy.core.domain.model.isHomeworkLanguage

internal sealed interface WorkbookDrill {
    val verb: ConjugationVerb
}

internal data class AtelierDrill(override val verb: ConjugationVerb, val tense: ConjugationTense) : WorkbookDrill

private fun ConjugationTense.drills(vararg verbs: ConjugationVerb) = verbs.map { AtelierDrill(it, this) }

private fun allTenses(vararg verbs: ConjugationVerb) = verbs.flatMap { verb ->
    // The present participle has no person or tense of its own. It has a separate activity.
    ConjugationTense.entries.map { tense -> AtelierDrill(verb, tense) } +
        WorkbookWriting(verb, WritingForm.FUTUR_PROCHE)
}

private val drillsByUnit = with(FrenchVerbs) {
    val review = listOf(AIMER, FINIR, AVOIR, ETRE, ALLER)
    mapOf(
        "fr_dictee_unite_1_4" to PRESENT.drills(AIMER),
        "fr_dictee_unite_2_1" to PRESENT.drills(FINIR),
        "fr_dictee_unite_2_2" to PRESENT.drills(AVOIR, ETRE),
        "fr_dictee_unite_2_3" to PRESENT.drills(ALLER),
        "fr_dictee_unite_2_4" to PRESENT.drills(AIMER, FINIR, AVOIR, ETRE, ALLER),
        "fr_dictee_unite_3_1" to IMPARFAIT.drills(AIMER),
        "fr_dictee_unite_3_2" to IMPARFAIT.drills(FINIR),
        "fr_dictee_unite_3_3" to IMPARFAIT.drills(AVOIR, ETRE),
        "fr_dictee_unite_3_4" to IMPARFAIT.drills(ALLER),
        "fr_dictee_unite_3_5" to IMPARFAIT.drills(AIMER, FINIR, AVOIR, ETRE, ALLER),
        "fr_dictee_unite_4_1" to FUTUR.drills(AIMER),
        "fr_dictee_unite_4_2" to FUTUR.drills(FINIR),
        "fr_dictee_unite_4_3" to FUTUR.drills(AVOIR, ETRE),
        "fr_dictee_unite_4_4" to FUTUR.drills(ALLER),
        "fr_dictee_unite_4_5" to FUTUR.drills(AIMER, FINIR, AVOIR, ETRE, ALLER),
        "fr_dictee_unite_5_1" to CONDITIONNEL.drills(AIMER),
        "fr_dictee_unite_5_2" to CONDITIONNEL.drills(FINIR),
        "fr_dictee_unite_5_3" to CONDITIONNEL.drills(AVOIR, ETRE),
        "fr_dictee_unite_5_4" to CONDITIONNEL.drills(ALLER),
        "fr_dictee_unite_5_5" to CONDITIONNEL.drills(AIMER, FINIR, AVOIR, ETRE, ALLER),
        "fr_dictee_unite_6_1" to review.map { WorkbookWriting(it, WritingForm.FUTUR_PROCHE) },
        "fr_dictee_unite_6_2" to review.map { WorkbookWriting(it, WritingForm.PARTICIPE_PRESENT) },
        "fr_dictee_unite_6_3" to allTenses(AIMER),
        "fr_dictee_unite_6_4" to allTenses(FINIR),
        "fr_dictee_unite_6_5" to allTenses(AVOIR, ETRE, ALLER),
    )
}

data class DicteeListItem(
    val list: DicteeList,
    val wordPreview: List<String> = emptyList(),
    val assigned: Boolean = false,
    val practiceOnly: Boolean = false,
) {
    val isDefault: Boolean get() = list.id.startsWith("fr_dictee_")

    // The workbook lists these as separate conjugation exercises.
    internal val workbookDrills: List<WorkbookDrill>
        get() {
            if (!isHomeworkLanguage(list.language)) return emptyList()
            return drillsByUnit[list.id] ?: drillsByUnit[list.id.removeSuffix("_${list.profileId}")].orEmpty()
        }
}

data class DicteeListState(
    val items: List<DicteeListItem> = emptyList(),
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    // Multi-select / challenge mode
    val isSelectMode: Boolean = false,
    val selectedListIds: Set<String> = emptySet(),
    // Leitner Word Garden SRS summary
    val wordGardenDueCount: Int = 0,
    val wordGardenTrackedCount: Int = 0,
    val wordGardenBloomingCount: Int = 0,
) {
    val canStartChallenge: Boolean get() = selectedListIds.size >= 2

    val filteredItems: List<DicteeListItem>
        get() = if (searchQuery.isBlank()) {
            items
        } else {
            items.filter {
                it.list.title.contains(searchQuery, ignoreCase = true) ||
                    it.wordPreview.any { w -> w.contains(searchQuery, ignoreCase = true) }
            }
        }
}

sealed interface DicteeListIntent {
    data object LoadLists : DicteeListIntent
    data class OpenList(val listId: String) : DicteeListIntent
    data object OpenWordGarden : DicteeListIntent
    data class EditList(val listId: String) : DicteeListIntent
    data class DeleteList(val listId: String) : DicteeListIntent
    data class UndoDelete(val list: DicteeList) : DicteeListIntent
    data class UpdateSearch(val query: String) : DicteeListIntent

    // Challenge / multi-select
    data object ToggleSelectMode : DicteeListIntent
    data class ToggleListSelection(val listId: String) : DicteeListIntent
    data object StartChallenge : DicteeListIntent
}

sealed interface DicteeListEffect {
    data class NavigateToPractice(val listId: String) : DicteeListEffect
    data class NavigateToAdd(val unused: Unit = Unit) : DicteeListEffect
    data class NavigateToEdit(val listId: String) : DicteeListEffect
    data class ShowUndoSnackbar(val list: DicteeList) : DicteeListEffect
    data class NavigateToChallenge(val listIds: List<String>) : DicteeListEffect
    data class ShowToast(
        @StringRes val messageResId: Int,
        val args: Array<Any> = emptyArray(),
    ) : DicteeListEffect
}
