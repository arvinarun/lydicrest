package com.lydicrest.app.data

import java.util.UUID

class BodyweightRepository(private val dao: LydicrestDao) {
    suspend fun record(weight: Double, unit: String = "kg", recordedAtEpochMs: Long = System.currentTimeMillis()) {
        require(weight.isFinite() && weight > 0)
        require(unit == "kg" || unit == "lb")
        require(recordedAtEpochMs > 0)
        dao.insertBodyweightEntry(BodyweightEntry(
            id = UUID.randomUUID().toString(),
            recordedAtEpochMs = recordedAtEpochMs,
            weightValue = weight,
            weightUnit = unit,
        ))
    }

    suspend fun update(entry: BodyweightEntry, weight: Double, unit: String, recordedAtEpochMs: Long) {
        require(weight.isFinite() && weight > 0)
        require(unit == "kg" || unit == "lb")
        require(recordedAtEpochMs > 0)
        dao.updateBodyweightEntry(entry.copy(weightValue = weight, weightUnit = unit, recordedAtEpochMs = recordedAtEpochMs))
    }

    suspend fun delete(entry: BodyweightEntry) = dao.deleteBodyweightEntry(entry)
}
