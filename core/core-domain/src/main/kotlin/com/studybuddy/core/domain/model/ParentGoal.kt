package com.studybuddy.core.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * A parent-defined real-world reward that the child saves earned stars toward
 * (e.g. "Pick Friday movie — 300 ⭐").
 */
data class ParentGoal(
    val id: String,
    val title: String,
    val targetStars: Int,
    val emoji: String = "🎁",
    val isRedeemed: Boolean = false,
) {
    /** Progress clamped to [0f, 1f] for the given star balance. */
    fun progressFor(starBalance: Long): Float {
        if (targetStars <= 0) return 1f
        return (starBalance.coerceAtLeast(0L).toFloat() / targetStars.toFloat()).coerceIn(0f, 1f)
    }

    /** True when the child has enough stars to redeem this real-world reward. */
    fun isReachableWith(starBalance: Long): Boolean = !isRedeemed && starBalance >= targetStars
}

/**
 * Lightweight, schema-safe JSON codec for persisting [ParentGoal] entries in
 * DataStore preferences without requiring a Room schema migration.
 */
object ParentGoalCodec {

    private val json = Json { ignoreUnknownKeys = true }

    fun encode(goals: List<ParentGoal>): String {
        val array = buildJsonArray {
            goals.forEach { goal ->
                add(
                    buildJsonObject {
                        put("id", JsonPrimitive(goal.id))
                        put("title", JsonPrimitive(goal.title))
                        put("targetStars", JsonPrimitive(goal.targetStars))
                        put("emoji", JsonPrimitive(goal.emoji))
                        put("isRedeemed", JsonPrimitive(goal.isRedeemed))
                    },
                )
            }
        }
        return array.toString()
    }

    fun decode(raw: String): List<ParentGoal> {
        if (raw.isBlank() || raw == "[]") return emptyList()
        return runCatching {
            val element = json.parseToJsonElement(raw)
            if (element !is JsonArray) return emptyList()
            element.mapNotNull { item ->
                val obj = item as? JsonObject ?: return@mapNotNull null
                val id = obj["id"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val title = obj["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                    ?: return@mapNotNull null
                val target = obj["targetStars"]?.jsonPrimitive?.intOrNull?.takeIf { it > 0 }
                    ?: return@mapNotNull null
                val emoji = obj["emoji"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "🎁"
                val redeemed = obj["isRedeemed"]?.jsonPrimitive?.booleanOrNull ?: false
                ParentGoal(
                    id = id,
                    title = title,
                    targetStars = target,
                    emoji = emoji,
                    isRedeemed = redeemed,
                )
            }
        }.getOrDefault(emptyList())
    }
}
