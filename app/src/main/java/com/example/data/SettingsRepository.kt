package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(private val settingsDao: SettingsDao) {
    // Return flow of settings, defaulting to a new instance if null
    val settingsFlow: Flow<PrayerSettings> = settingsDao.getSettingsFlow().map {
        it ?: PrayerSettings()
    }

    suspend fun getSettings(): PrayerSettings {
        return settingsDao.getSettings() ?: PrayerSettings()
    }

    suspend fun saveSettings(settings: PrayerSettings) {
        settingsDao.saveSettings(settings)
    }
}
