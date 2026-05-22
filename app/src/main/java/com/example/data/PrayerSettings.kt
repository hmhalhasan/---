package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "prayer_settings")
data class PrayerSettings(
    @PrimaryKey val id: Int = 1,
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.3891,
    val longitude: Double = 39.8579,
    val timezone: Double = 3.0,
    val calculationMethodId: Int = 0, // 0: Umm Al-Qura, 1: Egyptian General, 2: Muslim World League, 3: Gulf Region, 4: Karachi
    val asrSchoolId: Int = 0, // 0: Standard/Shafi, 1: Hanafi
    val useGps: Boolean = false,
    val fajrOffset: Int = 0,
    val sunriseOffset: Int = 0,
    val dhuhrOffset: Int = 0,
    val asrOffset: Int = 0,
    val maghribOffset: Int = 0,
    val ishaOffset: Int = 0,
    val athanEnabled: Boolean = true,
    val selectedThemeId: Int = 0 // 0: Custom Dynamic twilight, 1: Desert Amber, 2: Deep Emerald, 3: Stellar Dark
)
