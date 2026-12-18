package com.studybuddy.core.domain.repository

/** Synchronous calls for the WebView's dedicated bridge thread only. */
interface ClubhouseStore {
    fun load(
        id: String,
        createdAt: Long,
    ): String?
    fun save(
        id: String,
        createdAt: Long,
        state: String,
    )
}
