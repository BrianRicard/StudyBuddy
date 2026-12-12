package com.studybuddy.core.domain.model

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/** Storage and JSON import share a bounded format. The web app additionally validates catalogue IDs. */
fun validClubhouseState(state: String): Boolean {
    if (state.isEmpty() || state.length > 262144) return false
    val room = runCatching { Json.parseToJsonElement(state) }.getOrNull() as? JsonObject ?: return false
    fun balance(name: String) = (room[name] as? JsonPrimitive)?.let {
        !it.isString && (it.intOrNull ?: -1) >= 0
    } == true
    return balance("stars") && balance("imported") &&
        (room["animal"] as? JsonPrimitive)?.isString == true &&
        room["owned"] is JsonArray && room["garden"] is JsonObject && room["plans"] is JsonArray
}
