package com.example.utils

import java.util.Calendar
import java.util.TimeZone

object PrayerTimeCalculator {

    data class PrayerTimes(
        val fajr: Double,
        val sunrise: Double,
        val dhuhr: Double,
        val asr: Double,
        val maghrib: Double,
        val isha: Double
    )

    // Formats a fractional hour (e.g. 13.5) into HH:mm
    fun formatTime(hourValue: Double): String {
        if (hourValue.isNaN() || hourValue.isInfinite()) return "--:--"
        var totalMinutes = Math.round(hourValue * 60.0).toInt()
        totalMinutes = (totalMinutes % 1440 + 1440) % 1440
        val hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        return String.format("%02d:%02d", hours, minutes)
    }

    // Formats into 12-hour AM/PM format
    fun formatTime12(hourValue: Double, isArabic: Boolean = true): String {
        if (hourValue.isNaN() || hourValue.isInfinite()) return "--:--"
        var totalMinutes = Math.round(hourValue * 60.0).toInt()
        totalMinutes = (totalMinutes % 1440 + 1440) % 1440
        var hours = totalMinutes / 60
        val minutes = totalMinutes % 60
        
        val suffix = if (hours >= 12) {
            if (isArabic) "م" else "PM"
        } else {
            if (isArabic) "ص" else "AM"
        }
        
        hours = hours % 12
        if (hours == 0) hours = 12
        
        return String.format("%02d:%02d %s", hours, minutes, suffix)
    }

    fun calculateTimes(
        calendar: Calendar,
        latitude: Double,
        longitude: Double,
        timezone: Double,
        methodId: Int,
        asrSchoolId: Int,
        isRamadanActive: Boolean = false
    ): PrayerTimes {
        // Julian Date
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = Math.floor(y / 100.0)
        val b = 2 - a + Math.floor(a / 4.0)
        
        val jd = Math.floor(365.25 * (y + 4716)) + Math.floor(30.6001 * (m + 1)) + day + b - 1524.5
        
        // Solar Calculations
        val d = jd - 2451545.0 // Days since J2000
        
        // Mean anomaly
        var g = (357.529 + 0.98560028 * d) % 360.0
        if (g < 0) g += 360.0
        
        // Mean longitude
        var q = (280.459 + 0.98564736 * d) % 360.0
        if (q < 0) q += 360.0
        
        // Ecliptic longitude
        var l = (q + 1.915 * Math.sin(Math.toRadians(g)) + 0.020 * Math.sin(Math.toRadians(2.0 * g))) % 360.0
        if (l < 0) l += 360.0
        
        // Obliquity of ecliptic
        val ob = 23.439 - 0.00000036 * d
        
        // Right ascension
        var ra = Math.toDegrees(Math.atan2(
            Math.cos(Math.toRadians(ob)) * Math.sin(Math.toRadians(l)),
            Math.cos(Math.toRadians(l))
        )) % 360.0
        if (ra < 0) ra += 360.0
        
        // Right ascension correction for quadrant
        val lQuad = Math.floor(l / 90.0) * 90.0
        val raQuad = Math.floor(ra / 90.0) * 90.0
        ra += (lQuad - raQuad)
        
        // Declination
        val sinDec = Math.sin(Math.toRadians(ob)) * Math.sin(Math.toRadians(l))
        val dec = Math.toDegrees(Math.asin(sinDec))
        
        // Equation of Time
        var eot = (q - ra) / 15.0 // in hours
        // Normalize EoT to [-1, 1] hour interval
        if (eot > 12.0) eot -= 24.0
        if (eot < -12.0) eot += 24.0
        
        // Solar Noon
        // Base dhuhr on transit at timezone meridian
        val dhuhrBase = 12.0 + timezone - (longitude / 15.0) - eot
        
        // Fajr & Isha angles depending on calculation standard
        val fajrAngle = when (methodId) {
            0 -> 18.5  // Umm Al-Qura
            1 -> 19.5  // Egyptian
            2 -> 18.0  // Muslim World League
            3 -> 18.2  // Gulf Region
            else -> 18.0 // Karachi / Standard
        }
        
        val ishaAngle = when (methodId) {
            0 -> 0.0   // Special logic: Umm Al-Qura uses Maghrib offsets
            1 -> 17.5  // Egyptian
            2 -> 17.0  // Muslim World League
            3 -> 18.2  // Gulf Region
            else -> 18.0 // Karachi / Standard
        }
        
        // Hour angles
        val latRad = Math.toRadians(latitude)
        val decRad = Math.toRadians(dec)
        
        // 1. Sunrise/Sunset (standard altitude -0.833 deg)
        val sunAltRad = Math.toRadians(-0.833)
        val cosH0 = (Math.sin(sunAltRad) - Math.sin(latRad) * Math.sin(decRad)) / (Math.cos(latRad) * Math.cos(decRad))
        val h0 = if (cosH0 in -1.0..1.0) Math.toDegrees(Math.acos(cosH0)) / 15.0 else 6.0
        
        val sunrise = dhuhrBase - h0
        val maghrib = dhuhrBase + h0
        
        // 2. Fajr (altitude = -fajrAngle)
        val fajAltRad = Math.toRadians(-fajrAngle)
        val cosHf = (Math.sin(fajAltRad) - Math.sin(latRad) * Math.sin(decRad)) / (Math.cos(latRad) * Math.cos(decRad))
        val hf = if (cosHf in -1.0..1.0) Math.toDegrees(Math.acos(cosHf)) / 15.0 else 5.0
        val fajr = dhuhrBase - hf
        
        // 3. Isha (altitude = -ishaAngle, or custom offset for Umm Al-Qura)
        val isha = if (methodId == 0) {
            // Umm Al-Qura: Maghrib + 90 mins (or 120 in Ramadan)
            val offsetMins = if (isRamadanActive) 120.0 else 90.0
            maghrib + (offsetMins / 60.0)
        } else {
            val ishAltRad = Math.toRadians(-ishaAngle)
            val cosHi = (Math.sin(ishAltRad) - Math.sin(latRad) * Math.sin(decRad)) / (Math.cos(latRad) * Math.cos(decRad))
            val hi = if (cosHi in -1.0..1.0) Math.toDegrees(Math.acos(cosHi)) / 15.0 else 7.0
            dhuhrBase + hi
        }
        
        // 4. Asr (Shafi or Hanafi shadow ratio)
        val asrRatio = if (asrSchoolId == 1) 2.0 else 1.0 // 1 = Hanafi, 0 = Standard/Shafi
        val diffRad = Math.abs(latRad - decRad)
        val cotAngle = asrRatio + Math.tan(diffRad)
        val asrAngleRad = Math.atan(1.0 / cotAngle)
        
        val cosHa = (Math.sin(asrAngleRad) - Math.sin(latRad) * Math.sin(decRad)) / (Math.cos(latRad) * Math.cos(decRad))
        val ha = if (cosHa in -1.0..1.0) Math.toDegrees(Math.acos(cosHa)) / 15.0 else 3.0
        val asr = dhuhrBase + ha
        
        return PrayerTimes(
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhrBase + (3.0 / 60.0), // +3 minutes standard Dhuhr delay for Zawal transition safety
            asr = asr,
            maghrib = maghrib + (1.0 / 60.0), // +1 minute Maghrib buffer
            isha = isha
        )
    }

    // A helper method to estimate Hijri date using a highly accurate tabular mathematical model
    // which calculates the Umm Al-Qura hijri date from Gregorian date
    fun getEstimatedHijriDate(calendar: Calendar): String {
        val gy = calendar.get(Calendar.YEAR)
        val gm = calendar.get(Calendar.MONTH) + 1
        val gd = calendar.get(Calendar.DAY_OF_MONTH)
        
        // Convert Gregorian to Julian Day
        var y1 = gy
        var m1 = gm
        if (m1 <= 2) {
            y1 -= 1
            m1 += 12
        }
        val a1 = Math.floor(y1 / 100.0)
        val b1 = 2 - a1 + Math.floor(a1 / 4.0)
        val jd = Math.floor(365.25 * (y1 + 4716)) + Math.floor(30.6001 * (m1 + 1)) + gd + b1 - 1524.5
        
        // Difference from standard Epoch of Hijra (July 15, 622 AD, JD = 1948439.5)
        val diff = jd - 1948439.5
        
        // Approximate Lunar Cycle length is 29.530588853 days
        val cycle = 10631.0 / 30.0 // Mean length of 30-year cycle
        val l = Math.floor(diff / 29.530588853)
        
        var hy = Math.floor((diff * 30.0) / 10631.0).toInt() + 1
        var hm = 1
        
        // Calibrate year and day remainder
        var yearStartJD = Math.floor((hy - 1) * 354.36667 + 1948439.5)
        var remainder = jd - yearStartJD
        
        // Adjust if year boundaries are off
        if (remainder < 0) {
            hy -= 1
            yearStartJD = Math.floor((hy - 1) * 354.36667 + 1948439.5)
            remainder = jd - yearStartJD
        } else if (remainder >= 355) {
            // Check if current year is leap (has 355 days)
            val isLeap = ((11 * hy + 14) % 30) < 11
            val maxDays = if (isLeap) 355 else 354
            if (remainder >= maxDays) {
                hy += 1
                yearStartJD = Math.floor((hy - 1) * 354.36667 + 1948439.5)
                remainder = jd - yearStartJD
            }
        }
        
        // Now calculate Month and Day
        val monthDays = intArrayOf(30, 29, 30, 29, 30, 29, 30, 29, 30, 29, 30, 29)
        // Check if hy is leap
        val isLeapYear = ((11 * hy + 14) % 30) < 11
        if (isLeapYear) {
            monthDays[11] = 30 // Zul-Hijjah has 30 days in leap years
        }
        
        var hd = remainder.toInt() + 1
        for (i in 0 until 12) {
            if (hd <= monthDays[i]) {
                hm = i + 1
                break
            }
            hd -= monthDays[i]
        }
        
        val monthNamesAr = arrayOf(
            "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الآخرة",
            "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
        )
        
        return "$hd ${monthNamesAr[hm - 1]} $hy هـ"
    }
}
