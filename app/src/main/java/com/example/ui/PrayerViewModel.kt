package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.PrayerSettings
import com.example.data.SettingsRepository
import com.example.utils.PrayerTimeCalculator
import com.example.utils.GeminiService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.TimeZone

class PrayerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SettingsRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = SettingsRepository(database.settingsDao())
    }

    // Cities structure representing preset parameters
    data class CityPreset(
        val nameAr: String,
        val nameEn: String,
        val latitude: Double,
        val longitude: Double,
        val timezone: Double,
        val methodId: Int
    )

    val cityPresets = listOf(
        CityPreset("مكة المكرمة", "Makkah", 21.3891, 39.8579, 3.0, 0),
        CityPreset("المدينة المنورة", "Madinah", 24.4672, 39.6111, 3.0, 0),
        CityPreset("الرياض", "Riyadh", 24.7136, 46.6753, 3.0, 0),
        CityPreset("القاهرة", "Cairo", 30.0444, 31.2357, 2.0, 1),
        CityPreset("دبي", "Dubai", 25.2048, 55.2708, 4.0, 3),
        CityPreset("عمان", "Amman", 31.9522, 35.8308, 3.0, 2),
        CityPreset("القدس", "Jerusalem", 31.7683, 35.2137, 3.0, 2),
        CityPreset("الكويت", "Kuwait City", 29.3759, 47.9774, 3.0, 3),
        CityPreset("الدوقه", "Doha", 25.2854, 51.5310, 3.0, 3),
        CityPreset("المنامة", "Manama", 26.2285, 50.5860, 3.0, 3),
        CityPreset("مسقط", "Muscat", 23.5859, 58.4059, 4.0, 3),
        CityPreset("بغداد", "Baghdad", 33.3152, 44.3661, 3.0, 2),
        CityPreset("دمشق", "Damascus", 33.5138, 36.2913, 3.0, 2),
        CityPreset("بيروت", "Beirut", 33.8938, 35.5018, 3.0, 2),
        CityPreset("صنعاء", "Sana'a", 15.3694, 44.1910, 3.0, 0),
        CityPreset("الخرطوم", "Khartoum", 15.5007, 32.5599, 2.0, 1),
        CityPreset("تونس", "Tunis", 36.8065, 10.1815, 1.0, 2),
        CityPreset("الجزائر", "Algiers", 36.7538, 3.0588, 1.0, 2),
        CityPreset("الرباط", "Rabat", 34.0209, -6.8416, 1.0, 2)
    )

    // Flow representing current settings
    val settingsState: StateFlow<PrayerSettings> = repository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = PrayerSettings()
        )

    private val _currentTimeFlow = MutableStateFlow(Calendar.getInstance())
    val currentTimeFlow: StateFlow<Calendar> = _currentTimeFlow.asStateFlow()

    // Flag for Ramadan special Umm Al-Qura Isha duration (+120 mins)
    private val _isRamadanMode = MutableStateFlow(false)
    val isRamadanMode: StateFlow<Boolean> = _isRamadanMode.asStateFlow()

    // Calculated prayer times flow based on settings and time
    private val _calculatedTimes = MutableStateFlow<PrayerTimeCalculator.PrayerTimes?>(null)
    val calculatedTimes: StateFlow<PrayerTimeCalculator.PrayerTimes?> = _calculatedTimes.asStateFlow()

    // Active & upcoming prayer names
    private val _activePrayer = MutableStateFlow("الفجر")
    val activePrayer: StateFlow<String> = _activePrayer.asStateFlow()

    private val _nextPrayer = MutableStateFlow("الظهر")
    val nextPrayer: StateFlow<String> = _nextPrayer.asStateFlow()

    private val _nextPrayerTimeFormatted = MutableStateFlow("--:--")
    val nextPrayerTimeFormatted: StateFlow<String> = _nextPrayerTimeFormatted.asStateFlow()

    private val _countdownToNextPrayer = MutableStateFlow("00:00:00")
    val countdownToNextPrayer: StateFlow<String> = _countdownToNextPrayer.asStateFlow()

    private val _countdownFraction = MutableStateFlow(0f)
    val countdownFraction: StateFlow<Float> = _countdownFraction.asStateFlow()

    // Gemini Dynamic Spiritual Reflection
    private val _spiritualReflection = MutableStateFlow("جاري تحميل الخواطر والتأملات الإيمانية الذكية...")
    val spiritualReflection: StateFlow<String> = _spiritualReflection.asStateFlow()

    private val _isLoadingReflection = MutableStateFlow(false)
    val isLoadingReflection: StateFlow<Boolean> = _isLoadingReflection.asStateFlow()

    // Keep track of the last loaded active prayer so we do not spam Gemini requests needlessly
    private var lastReflectionClass = ""

    init {
        // Clock tick & prayer state-machine update loop
        viewModelScope.launch {
            while (true) {
                val now = Calendar.getInstance()
                _currentTimeFlow.value = now
                updatePrayerTimes(now)
                delay(1000)
            }
        }
    }

    fun toggleRamadanMode() {
        _isRamadanMode.value = !_isRamadanMode.value
        updatePrayerTimes(_currentTimeFlow.value)
    }

    private fun updatePrayerTimes(now: Calendar) {
        val settings = settingsState.value
        
        // Compute prayer times
        val times = PrayerTimeCalculator.calculateTimes(
            calendar = now,
            latitude = settings.latitude,
            longitude = settings.longitude,
            timezone = settings.timezone,
            methodId = settings.calculationMethodId,
            asrSchoolId = settings.asrSchoolId,
            isRamadanActive = _isRamadanMode.value
        )
        
        // Apply manual custom offsets (in minutes) configured by user
        val adjustedTimes = PrayerTimeCalculator.PrayerTimes(
            fajr = times.fajr + (settings.fajrOffset / 60.0),
            sunrise = times.sunrise + (settings.sunriseOffset / 60.0),
            dhuhr = times.dhuhr + (settings.dhuhrOffset / 60.0),
            asr = times.asr + (settings.asrOffset / 60.0),
            maghrib = times.maghrib + (settings.maghribOffset / 60.0),
            isha = times.isha + (settings.ishaOffset / 60.0)
        )
        _calculatedTimes.value = adjustedTimes

        // Base 24 hour decimal values for comparison
        val currentHour = now.get(Calendar.HOUR_OF_DAY) + (now.get(Calendar.MINUTE) / 60.0) + (now.get(Calendar.SECOND) / 3600.0)

        // Find which is the active and next prayer
        val (active, next, nextTimeVal) = determineActiveAndNext(currentHour, adjustedTimes, now)
        _activePrayer.value = active
        _nextPrayer.value = next
        _nextPrayerTimeFormatted.value = PrayerTimeCalculator.formatTime12(nextTimeVal, true)

        // Calculate countdown string & fraction
        calculateCountdownAndFraction(currentHour, nextTimeVal, active, adjustedTimes)

        // Trigger dynamic reflection check when active prayer shifts
        val reflectionKey = "${active}_${settings.cityName}"
        if (reflectionKey != lastReflectionClass) {
            lastReflectionClass = reflectionKey
            loadReflection(active, settings.cityName)
        }
    }

    private fun determineActiveAndNext(
        currentHour: Double,
        times: PrayerTimeCalculator.PrayerTimes,
        now: Calendar
    ): Triple<String, String, Double> {
        return when {
            currentHour < times.fajr -> {
                Triple("العشاء", "الفجر", times.fajr)
            }
            currentHour in times.fajr..times.sunrise -> {
                Triple("الفجر", "الشروق", times.sunrise)
            }
            currentHour in times.sunrise..times.dhuhr -> {
                Triple("الشروق", "الظهر", times.dhuhr)
            }
            currentHour in times.dhuhr..times.asr -> {
                Triple("الظهر", "العصر", times.asr)
            }
            currentHour in times.asr..times.maghrib -> {
                Triple("العصر", "المغرب", times.maghrib)
            }
            currentHour in times.maghrib..times.isha -> {
                Triple("المغرب", "العشاء", times.isha)
            }
            else -> {
                // If past Isha, next is Fajr tomorrow
                // Let's get Fajr of tomorrow by recalculating briefly with calendar+1 day
                val tomorrow = now.clone() as Calendar
                tomorrow.add(Calendar.DAY_OF_YEAR, 1)
                val settings = settingsState.value
                val tomorrowRaw = PrayerTimeCalculator.calculateTimes(
                    calendar = tomorrow,
                    latitude = settings.latitude,
                    longitude = settings.longitude,
                    timezone = settings.timezone,
                    methodId = settings.calculationMethodId,
                    asrSchoolId = settings.asrSchoolId,
                    isRamadanActive = _isRamadanMode.value
                )
                val tomorrowFajrAdjusted = tomorrowRaw.fajr + (settings.fajrOffset / 60.0)
                Triple("العشاء", "الفجر", tomorrowFajrAdjusted + 24.0) // Add 24 hours to signify next day
            }
        }
    }

    private fun calculateCountdownAndFraction(
        currentHour: Double,
        nextTimeVal: Double,
        active: String,
        times: PrayerTimeCalculator.PrayerTimes
    ) {
        val diffHours = nextTimeVal - currentHour
        if (diffHours <= 0) {
            _countdownToNextPrayer.value = "00:00:00"
            _countdownFraction.value = 1f
            return
        }

        val totalSecs = (diffHours * 3600.0).toLong()
        val hours = totalSecs / 3600
        val minutes = (totalSecs % 3600) / 60
        val seconds = totalSecs % 60
        _countdownToNextPrayer.value = String.format("%02d:%02d:%02d", hours, minutes, seconds)

        // To estimate percentage progress inside the active prayer timeframe
        val duration = when (active) {
            "الفجر" -> times.sunrise - times.fajr
            "الشروق" -> times.dhuhr - times.sunrise
            "الظهر" -> times.asr - times.dhuhr
            "العصر" -> times.maghrib - times.asr
            "المغرب" -> times.isha - times.maghrib
            else -> {
                // العشاء is long, spanning night
                val durationFromIshaToFajr = (nextTimeVal - (if (currentHour < times.fajr) times.isha - 24.0 else times.isha))
                if (durationFromIshaToFajr <= 0) 8.5 else durationFromIshaToFajr
            }
        }

        val progress = if (duration > 0) ((duration - diffHours) / duration).toFloat() else 0f
        _countdownFraction.value = progress.coerceIn(0f, 1f)
    }

    fun loadReflection(prayerName: String, city: String) {
        viewModelScope.launch {
            _isLoadingReflection.value = true
            val reflection = GeminiService.getReflection(prayerName, city)
            _spiritualReflection.value = reflection
            _isLoadingReflection.value = false
        }
    }

    // Save customized settings
    fun saveSettings(settings: PrayerSettings) {
        viewModelScope.launch {
            repository.saveSettings(settings)
            updatePrayerTimes(_currentTimeFlow.value)
        }
    }

    // Direct interface to select preset cities quickly
    fun selectCityPreset(preset: CityPreset) {
        val current = settingsState.value
        val updated = current.copy(
            cityName = preset.nameAr,
            latitude = preset.latitude,
            longitude = preset.longitude,
            timezone = preset.timezone,
            calculationMethodId = preset.methodId
        )
        saveSettings(updated)
    }
}
