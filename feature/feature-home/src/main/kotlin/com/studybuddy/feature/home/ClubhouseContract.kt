package com.studybuddy.feature.home

import com.studybuddy.core.domain.model.DailyHomework
import com.studybuddy.core.domain.model.HomeworkProgress
import java.security.MessageDigest
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

// Never pass a JavaScript string to NavController.navigate. Each destination must
// use the same native intent (including empty-garden handling) as classic Home.
private val launchRoutes = mapOf(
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
    "stats" to HomeIntent.NavigateToStats,
    "trophies" to HomeIntent.NavigateToTrophies,
    "rewards" to HomeIntent.NavigateToRewards,
    "settings" to HomeIntent.NavigateToSettings,
    "profiles" to HomeIntent.OpenProfileSwitcher,
    "chest" to HomeIntent.ClaimWeeklyChest,
) + MathLab.entries.associate { it.key to HomeIntent.NavigateToLab(it) }

internal fun clubhouseIntent(route: String?): HomeIntent? = launchRoutes[route]

/**
 * Separate HTTPS origins isolate each child's Web Storage, including after a
 * profile rename. No network requests are made and the profile ID stays native.
 */
internal fun HomeState.clubhouseOrigin(): String {
    val key = MessageDigest.getInstance("SHA-256").digest("$profileCreatedAt/$profileId".toByteArray())
        .take(20).joinToString("") { "%02x".format(it) }
    return "https://p-$key.studybuddy.invalid/"
}

/**
 * Report *lifetime* positive points. The room keeps its own spending history,
 * so buying an item in either shop cannot award the same study stars twice.
 */
internal fun HomeState.clubhouseSnapshot(
    sound: Boolean,
    reduced: Boolean,
    links: HomeworkLinks = HomeworkLinks(),
    hasWarmUp: Boolean = false,
): String {
    val quest = buildHomeQuest(
        todayPlan,
        tablesDue,
        atelierDueVerbs,
        planBonusPoints,
        wordGardenDue,
    ) as? HomeQuest.Ready
    val remaining = quest?.tasks.orEmpty().filterNot { it.isDone }.map { task ->
        launchRoutes.entries.firstOrNull { it.value == task.intent }?.key
    }
    return buildJsonObject {
        put("name", profileName)
        put("locale", locale)
        put("sound", sound)
        put("reduced", reduced)
        put("earned", lifetimeStars)
        put("homework", todayPlan?.homework?.asJson(links) ?: JsonNull)
        put("sessions", sessionsToday)
        put("dailyGoal", dailyGoal)
        put("streak", dayStreak)
        put("chestReady", weeklyChest?.isReadyToClaim == true)
        put("next", remaining.firstOrNull())
        put("warmUp", hasWarmUp)
        putJsonArray("pending") {
            // Spaced review can suggest a next lesson, but only a parent's plan prompts reminders.
            if (quest?.fromParent == true) {
                remaining.filterNotNull().distinct().forEach { add(it) }
            }
        }
    }.toString()
}

private fun DailyHomework.asJson(links: HomeworkLinks) = buildJsonObject {
    put("day", day.toString())
    put("dictee", dictee.asJson(links.dictee))
    put("tables", tables.asJson(links.tables))
}

private fun HomeworkProgress.asJson(link: HomeworkLink) = buildJsonObject {
    put("done", done)
    put("target", target)
    link.label?.let { put("label", it) }
    if (link.resume) put("resume", true)
}

/**
 * Only the single, packaged Vite module can run with the native bridge present.
 * Keep inline style support for animation, but block inline event handlers,
 * remote fonts, connections, nested documents and form submissions.
 */
internal fun clubhouseDocument(html: String): String {
    val head = html.indexOf("<head>")
    val script = html.indexOf("<script")
    val start = html.indexOf('>', script) + 1
    val end = html.indexOf("</script>", start)
    require(head >= 0 && script > head && start > script && end > start && html.lastIndexOf("<script") == script)
    val source = html.substring(start, end).replace("\r\n", "\n").replace('\r', '\n')
    val digest = MessageDigest.getInstance("SHA-256").digest(source.toByteArray())
    val hash = java.util.Base64.getEncoder().encodeToString(digest)
    val policy = "default-src 'none'; script-src 'sha256-$hash'; style-src 'unsafe-inline'; " +
        "img-src data: blob:; font-src data:; media-src data: blob:; form-action 'none'; base-uri 'none'"
    return html.replaceFirst("<head>", """<head><meta http-equiv="Content-Security-Policy" content="$policy">""")
}
