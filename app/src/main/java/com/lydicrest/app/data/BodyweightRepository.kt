package com.lydicrest.app.data

import java.util.UUID

class BodyweightRepository(private val dao: LydicrestDao) {
    suspend fun record(weight: Double, unit: String = "kg") {
        require(weight.isFinite() && weight > 0)
        require(unit == "kg" || unit == "lb")
        dao.insertBodyweightEntry(BodyweightEntry(
            id = UUID.randomUUID().toString(),
            recordedAtEpochMs = System.currentTimeMillis(),
            weightValue = weight,
            weightUnit = unit,
        ))
    }
}
