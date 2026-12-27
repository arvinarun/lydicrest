package com.lydicrest.app.data

class SettingsRepository(private val dao: LydicrestDao) {
    suspend fun setDefaultWeightUnit(unit: String) {
        require(unit == "kg" || unit == "lb")
        dao.saveSettings(AppSettings(defaultWeightUnit = unit))
    }
}
