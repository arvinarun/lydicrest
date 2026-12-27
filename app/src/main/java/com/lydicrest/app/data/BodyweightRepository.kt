package com.lydicrest.app.data

import java.util.UUID

class BodyweightRepository(private val dao: LydicrestDao) {
    suspend fun record(weightKg: Double) {
        require(weightKg.isFinite() && weightKg > 0)
        dao.insertBodyweightEntry(BodyweightEntry(
            id = UUID.randomUUID().toString(),
            recordedAtEpochMs = System.currentTimeMillis(),
            weightValue = weightKg,
            weightUnit = "kg",
        ))
    }
}
