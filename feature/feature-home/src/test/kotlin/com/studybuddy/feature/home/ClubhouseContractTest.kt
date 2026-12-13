package com.studybuddy.feature.home

import com.studybuddy.core.domain.model.DailyHomework
import com.studybuddy.core.domain.model.LearningMode
import com.studybuddy.core.domain.model.PlanTask
import com.studybuddy.core.domain.model.PlanTaskProgress
import com.studybuddy.core.domain.model.TodayPlan
import com.studybuddy.core.domain.model.WeeklyChestStatus
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ClubhouseContractTest {
    @Test
    fun `each learning route dispatches the corresponding native lesson`() {
        val lessons = mapOf(
            "math" to HomeIntent.NavigateToMath,
            "tables" to HomeIntent.NavigateToTables,
            "mathLabs" to HomeIntent.NavigateToMathLabs,
            "mathChallenge" to HomeIntent.NavigateToMathChallenge,
            "reading" to HomeIntent.NavigateToReading,
            "poems" to HomeIntent.NavigateToPoems,
            "dictee" to HomeIntent.NavigateToDictee,
            "wordGarden" to HomeIntent.NavigateToWordGarden,
            "conjugation" to HomeIntent.NavigateToConjugation,
            "atelier" to HomeIntent.NavigateToAtelier,
            "grammar" to HomeIntent.NavigateToGrammar,
            "dailyMix" to HomeIntent.NavigateToDailyMix,
        )
        lessons.forEach { (id, intent) -> assertEquals(intent, clubhouseIntent(id)) }
    }

    @Test
    fun `a page cannot navigate arbitrary routes or change the ledger`() {
        assertEquals(HomeIntent.OpenProfileSwitcher, clubhouseIntent("profiles"))
        assertEquals(HomeIntent.NavigateToSettings, clubhouseIntent("settings"))
        assertEquals(HomeIntent.NavigateToStats, clubhouseIntent("stats"))
        assertEquals(HomeIntent.NavigateToTrophies, clubhouseIntent("trophies"))
        assertEquals(HomeIntent.NavigateToRewards, clubhouseIntent("rewards"))
        assertEquals(HomeIntent.ClaimWeeklyChest, clubhouseIntent("chest"))
        listOf(null, "math/play/123", "settings/parents", "gift", "switchProfile", "file:///foo").forEach {
            assertNull(clubhouseIntent(it))
        }
    }

    @Test
    fun `siblings and restored children receive separate stable browser origins`() {
        val child = HomeState(profileId = "default/α", profileCreatedAt = 123L)
        val origin = child.clubhouseOrigin()
        assertTrue(Regex("https://p-[a-f0-9]{40}\\.studybuddy\\.invalid/").matches(origin))
        assertEquals(origin, child.copy(profileName = "New name", totalStars = 4L).clubhouseOrigin())
        assertNotEquals(origin, child.copy(profileId = "sibling").clubhouseOrigin())
        assertNotEquals(origin, child.copy(profileCreatedAt = 456L).clubhouseOrigin())
    }

    @Test
    fun `the room receives earned stars and child-safe display fields without sibling data`() {
        val name = """Jo "Hi" </script> <b> שלום"""
        val state = HomeState(
            profileId = "private",
            profileName = name,
            totalStars = 2L,
            lifetimeStars = 508L,
            sessionsToday = 2,
            weeklyChest = WeeklyChestStatus("2026-W04", 4),
        )
        val data = state.snapshot()
        assertEquals("508", data["earned"].toString())
        assertEquals("2", data["sessions"].toString())
        assertEquals("true", data["chestReady"].toString())
        assertEquals("true", data["reduced"].toString())
        assertEquals("false", data["sound"].toString())
        assertEquals(name, data.getValue("name").jsonPrimitive.content)
        assertEquals(JsonNull, data["next"])
        assertTrue(data.pending().isEmpty())
        assertEquals(JsonNull, data["homework"])
        assertFalse(data.toString().contains("private"))
    }

    @Test
    fun `an assigned math lab opens that lab directly from the clubhouse`() {
        val task = PlanTask("money", "kid", 6, LearningMode.MONEY_LAB, 1, Instant.fromEpochMilliseconds(0))
        val plan = TodayPlan(listOf(PlanTaskProgress(task, 0)), false)
        val data = HomeState(todayPlan = plan).snapshot()

        assertEquals("moneyLab", data.getValue("next").jsonPrimitive.content)
        assertEquals(HomeIntent.NavigateToLab(MathLab.MONEY), clubhouseIntent("moneyLab"))
        MathLab.entries.forEach { assertEquals(HomeIntent.NavigateToLab(it), clubhouseIntent(it.key)) }
    }

    @Test
    fun `tables homework shows the parent target and routes to multiplication practice`() {
        val tables = PlanTask("a", "kid", 6, LearningMode.TABLES, 2, Instant.fromEpochMilliseconds(0))
        val homework = DailyHomework.forDay(LocalDate(2026, 12, 12), listOf(tables), mapOf(LearningMode.TABLES to 1))
        val plan = TodayPlan(listOf(PlanTaskProgress(tables, 1)), false, homework)
        val data = HomeState(todayPlan = plan).snapshot()

        assertEquals("tables", data.getValue("next").jsonPrimitive.content)
        assertEquals(
            Json.parseToJsonElement(
                """{"day":"2026-12-12","dictee":{"done":0,"target":1},"tables":{"done":1,"target":2}}""",
            ),
            data["homework"],
        )
    }

    @Test
    fun `the parent plan recommends the first unfinished lesson ahead of spaced review`() {
        val done = PlanTask("a", "kid", 1, LearningMode.DICTEE, 1, Instant.fromEpochMilliseconds(0))
        val reading = done.copy(id = "b", mode = LearningMode.READING, targetCount = 2)
        val tables = done.copy(id = "c", mode = LearningMode.TABLES)
        val plan = TodayPlan(
            listOf(
                PlanTaskProgress(done, 1),
                PlanTaskProgress(reading, 1),
                PlanTaskProgress(tables, 0),
                PlanTaskProgress(reading.copy(id = "d"), 0),
            ),
            false,
        )
        val state = HomeState(tablesDue = 5)
        assertEquals("tables", state.snapshot().getValue("next").jsonPrimitive.content)
        assertTrue(state.snapshot().pending().isEmpty())
        val data = state.copy(todayPlan = plan).snapshot()
        assertEquals("reading", data.getValue("next").jsonPrimitive.content)
        assertEquals(listOf("reading", "tables"), data.pending())
    }

    @Test
    fun `automatic homework and review never become parent reminders`() {
        val homework = DailyHomework.forDay(LocalDate(2026, 12, 12), emptyList(), emptyMap())
        val plan = TodayPlan(emptyList(), false, homework)
        val data = HomeState(todayPlan = plan, atelierDueVerbs = 2, wordGardenDue = 3).snapshot()

        assertEquals("atelier", data.getValue("next").jsonPrimitive.content)
        assertTrue(data.pending().isEmpty())
    }

    @Test
    fun `every assigned mode has a reminder route until the plan is finished`() {
        val tasks = LearningMode.entries.map { mode ->
            PlanTask("private-${mode.name}", "kid", 1, mode, 1, Instant.fromEpochMilliseconds(0))
        }
        val plan = TodayPlan(tasks.map { PlanTaskProgress(it, 0) }, false)
        val state = HomeState(todayPlan = plan, tablesDue = 5)
        assertEquals(
            listOf(
                "dictee", "tables", "math", "conjugation", "poems", "reading", "mathChallenge",
                "dailyMix", "grammar", "atelier", "fractionsLab", "clockLab", "moneyLab",
                "wordProblemsLab", "geometryLab",
            ),
            state.snapshot().pending(),
        )

        val complete = plan.copy(tasks = tasks.map { PlanTaskProgress(it, 1) })
        val data = state.copy(todayPlan = complete).snapshot()
        assertEquals(JsonNull, data["next"])
        assertTrue(data.pending().isEmpty())
    }

    @Test
    fun `only the bundled module's SHA-256 is allowed to execute`() {
        val html = "<head><script type=module>start()</script></head>"
        val document = clubhouseDocument(html)
        assertTrue(document.contains("default-src 'none'"))
        assertTrue(document.contains("script-src 'sha256-DIm7WJS6ZKDYe5qFLPy+h4JFI9Bol5QmYC57mt3Fb00='"))
        assertTrue(document.indexOf("Content-Security-Policy") < document.indexOf("<script"))
        assertThrows(IllegalArgumentException::class.java) { clubhouseDocument("<head></head>") }
        assertThrows(IllegalArgumentException::class.java) { clubhouseDocument(html + "<script>x()</script>") }
    }

    private fun JsonObject.pending() = getValue("pending").jsonArray.map { it.jsonPrimitive.content }

    private fun HomeState.snapshot() =
        Json.parseToJsonElement(clubhouseSnapshot(sound = false, reduced = true)).jsonObject
}
