package com.studybuddy.feature.home

import androidx.lifecycle.ViewModel
import com.studybuddy.core.common.practice.PracticeDrafts
import com.studybuddy.core.common.practice.PracticeKey
import com.studybuddy.core.domain.model.DailyHomework
import com.studybuddy.core.domain.model.DicteeList
import com.studybuddy.core.domain.model.mathfacts.MathFactsRoster
import com.studybuddy.core.domain.model.warmUp
import com.studybuddy.core.domain.repository.ClubhouseStore
import com.studybuddy.core.domain.repository.DicteeRepository
import com.studybuddy.core.domain.repository.ParentPlanRepository
import com.studybuddy.core.ui.navigation.StudyBuddyRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.URLEncoder
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.minus
import kotlinx.datetime.plus

internal data class HomeworkLink(val route: String, val label: String? = null, val resume: Boolean = false)

internal data class HomeworkLinks(
    val dictee: HomeworkLink = HomeworkLink(StudyBuddyRoutes.DICTEE_LISTS),
    val tables: HomeworkLink = HomeworkLink(StudyBuddyRoutes.MATH_TABLES),
)

@HiltViewModel
internal class ClubhouseViewModel @Inject constructor(
    val store: ClubhouseStore,
    private val drafts: PracticeDrafts,
    private val lists: DicteeRepository,
    private val plans: ParentPlanRepository,
) : ViewModel() {
    fun warmUp(
        id: String,
        homework: DailyHomework,
    ) = TimeZone.currentSystemDefault().let { zone ->
        val start = homework.day.minus(DatePeriod(days = 6)).atStartOfDayIn(zone)
        val end = homework.day.plus(DatePeriod(days = 1)).atStartOfDayIn(zone)
        plans.getPractice(id, start, end).map { homework.warmUp(it) }
            .catch { emit(emptyList()) }.flowOn(Dispatchers.IO)
    }

    fun links(
        id: String,
        createdAt: Long,
        homework: DailyHomework,
    ) = lists.getListsForProfile(id).map { owned ->
        fun draft(
            subject: String,
            assignment: String?,
        ) = drafts.latest(id, createdAt, subject, assignment)?.takeIf { it.day == homework.day.toString() }
        HomeworkLinks(
            dicteeLink(id, owned, homework.dictee.assignment, draft("dictee", homework.dictee.assignment)),
            tablesLink(homework.tables.assignment, draft("tables", homework.tables.assignment)),
        )
    }.flowOn(Dispatchers.IO)
}

// Only native destinations can be opened. Never put a string from the WebView into a route.
internal fun dicteeLink(
    profileId: String,
    lists: List<DicteeList>,
    assignment: String?,
    draft: PracticeKey?,
): HomeworkLink {
    val fallback = HomeworkLink(StudyBuddyRoutes.DICTEE_LISTS)
    val owned = lists.filter { it.profileId == profileId }.associateBy { it.id }
    fun encode(id: String) = URLEncoder.encode(id, "UTF-8").replace("+", "%20")
    if (assignment == null) {
        if (draft?.mode == "GARDEN") return HomeworkLink(StudyBuddyRoutes.dicteeWordGarden(), resume = true)
        if (draft?.mode == "CHALLENGE") {
            val ids = draft.target?.split('|') ?: return fallback
            if (!ids.all { it in owned }) return fallback
            return HomeworkLink(StudyBuddyRoutes.dicteeChallenge(ids.map(::encode)), resume = true)
        }
    }
    val list = owned[assignment ?: draft?.target] ?: return fallback
    return HomeworkLink(
        StudyBuddyRoutes.dicteePractice(encode(list.id)),
        list.title,
        draft?.mode == "LIST" && draft.target == list.id,
    )
}

internal fun tablesLink(
    assignment: String?,
    draft: PracticeKey?,
): HomeworkLink {
    val target = assignment ?: draft?.target
    val table = MathFactsRoster.tables.firstOrNull { it.toString() == target }
    val resume = draft != null && (assignment == null || draft.mode == "TABLE" && assignment == draft.target)
    val mode = when {
        table != null -> "TABLE"
        assignment == null && draft?.mode == "SURPRISE" -> "SURPRISE"
        assignment == null && draft?.mode == "REVISION" -> "REVISION"
        else -> return HomeworkLink(StudyBuddyRoutes.MATH_TABLES)
    }
    val style = if (resume && draft?.style == "FACT_FAMILIES") "FACT_FAMILIES" else "MULTIPLICATION"
    return HomeworkLink(StudyBuddyRoutes.tablesDrill(mode, table, style), table?.let { "× $it" }, resume)
}
