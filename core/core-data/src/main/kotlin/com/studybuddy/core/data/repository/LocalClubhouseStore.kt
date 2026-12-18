package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.PlanDao
import com.studybuddy.core.domain.model.validClubhouseState
import com.studybuddy.core.domain.repository.ClubhouseStore
import javax.inject.Inject

class LocalClubhouseStore @Inject constructor(private val dao: PlanDao) : ClubhouseStore {
    override fun load(
        id: String,
        createdAt: Long,
    ): String? = dao.loadRoom(id, createdAt)?.takeIf(::validClubhouseState)

    override fun save(
        id: String,
        createdAt: Long,
        state: String,
    ) {
        if (validClubhouseState(state)) dao.saveRoom(id, createdAt, state)
    }
}
