package com.example.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PrayerSettings
import com.example.utils.PrayerTimeCalculator
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrayerDashboard(viewModel: PrayerViewModel, modifier: Modifier = Modifier) {
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val currentTime by viewModel.currentTimeFlow.collectAsStateWithLifecycle()
    val calculatedTimes by viewModel.calculatedTimes.collectAsStateWithLifecycle()
    val activePrayer by viewModel.activePrayer.collectAsStateWithLifecycle()
    val nextPrayer by viewModel.nextPrayer.collectAsStateWithLifecycle()
    val nextPrayerTimeFormatted by viewModel.nextPrayerTimeFormatted.collectAsStateWithLifecycle()
    val countdownToNextPrayer by viewModel.countdownToNextPrayer.collectAsStateWithLifecycle()
    val countdownFraction by viewModel.countdownFraction.collectAsStateWithLifecycle()
    val spiritualReflection by viewModel.spiritualReflection.collectAsStateWithLifecycle()
    val isLoadingReflection by viewModel.isLoadingReflection.collectAsStateWithLifecycle()
    val isRamadanMode by viewModel.isRamadanMode.collectAsStateWithLifecycle()

    var showSettingsDialog by remember { mutableStateOf(false) }

    // Define the dynamic linear/radial gradient color scheme based on selectedThemeId
    val themePalette = remember(settings.selectedThemeId) {
        when (settings.selectedThemeId) {
            1 -> { // Desert Amber (العنبر الدافئ)
                listOf(
                    Color(0xFF231005), // Dark bronze
                    Color(0xFF0D0501), // Near black
                    Color(0xFFD38627), // Amber gold
                    Color(0xFFE5A93C)  // Desert light gold
                )
            }
            2 -> { // Deep Emerald (الزمردي الملكي)
                listOf(
                    Color(0xFF042013), // Deep forest green
                    Color(0xFF010E08), // Dark pine shadow
                    Color(0xFF10B981), // Emerald bright
                    Color(0xFF34D399)  // Mint glow
                )
            }
            3 -> { // Cyber Steel (الرمادي الفولاذي والأحمر النيون)
                listOf(
                    Color(0xFF111418), // Carbon shade
                    Color(0xFF030405), // Monolithic dark
                    Color(0xFF94A3B8), // Sleek silver steel
                    Color(0xFFEE4646)  // Radiant vermilion
                )
            }
            else -> { // Cosmic Indigo / Twilight (الأزرق والبنفسجي الداكن)
                listOf(
                    Color(0xFF131135), // Royal deep navy
                    Color(0xFF07051F), // Dark cosmos nebula
                    Color(0xFF8B5CF6), // Cosmic lavender
                    Color(0xFF3B82F6)  // Solar flare blue
                )
            }
        }
    }

    val backgroundBrush = remember(themePalette) {
        Brush.verticalGradient(
            colors = listOf(themePalette[0], themePalette[1])
        )
    }

    val accentColor = themePalette[2]
    val highlightColor = themePalette[3]

    // Screen dimension monitoring for smart responsiveness
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        val isLandscape = maxWidth > maxHeight
        val contentPadding = if (isLandscape) 24.dp else 16.dp

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                // Top Menu / Screen bar and quick buttons
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = contentPadding, vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.CenterStart)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Place,
                                contentDescription = "City preset",
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = settings.cityName,
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                style = LocalTextStyle.current.copy(
                                    shadow = Shadow(
                                        color = accentColor.copy(alpha = 0.5f),
                                        offset = Offset(0f, 2f),
                                        blurRadius = 4f
                                    )
                                )
                            )
                        }
                        Text(
                            text = "مواقيت الصلاة حسب توقيت المنطقة",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ramadan Mode Toggle Chip
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(30))
                                .background(
                                    if (isRamadanMode) accentColor.copy(alpha = 0.25f)
                                    else Color.White.copy(alpha = 0.05f)
                                )
                                .border(
                                    1.dp,
                                    if (isRamadanMode) accentColor else Color.White.copy(alpha = 0.1f),
                                    RoundedCornerShape(30)
                                )
                                .clickable { viewModel.toggleRamadanMode() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Ramadan mode icon",
                                tint = if (isRamadanMode) accentColor else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "وضعية رمضان",
                                color = if (isRamadanMode) Color.White else Color.White.copy(alpha = 0.6f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Floating / Action menu settings button
                        IconButton(
                            onClick = { showSettingsDialog = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), CircleShape)
                                .testTag("settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "قائمة الإعدادات",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = contentPadding)
            ) {
                if (isLandscape) {
                    // Landscape Multi-pane screen: Left side countdown + clock, Right side prayer grid
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Left Pane: Core Time & Countdown Card
                        Box(
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            CelestialTimeCard(
                                currentTime = currentTime,
                                activePrayer = activePrayer,
                                nextPrayer = nextPrayer,
                                nextPrayerTime = nextPrayerTimeFormatted,
                                countdown = countdownToNextPrayer,
                                progressFraction = countdownFraction,
                                accentColor = accentColor,
                                highlightColor = highlightColor,
                                isLandscape = true
                            )
                        }

                        // Right Pane: Prayer layout times & Daily Reflections
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Grid of Praying times
                            Box(modifier = Modifier.weight(1.2f)) {
                                PrayerGridList(
                                    times = calculatedTimes,
                                    activePrayer = activePrayer,
                                    accentColor = accentColor,
                                    highlightColor = highlightColor,
                                    isLandscape = true
                                )
                            }

                            // Dynamic spiritual reflection
                            Box(modifier = Modifier.weight(0.8f)) {
                                ReflectionCard(
                                    reflection = spiritualReflection,
                                    isLoading = isLoadingReflection,
                                    accentColor = accentColor,
                                    onRefresh = { viewModel.loadReflection(activePrayer, settings.cityName) }
                                )
                            }
                        }
                    }
                } else {
                    // Portrait screen layout: Single Vertical Stacking Scroll
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        item {
                            CelestialTimeCard(
                                currentTime = currentTime,
                                activePrayer = activePrayer,
                                nextPrayer = nextPrayer,
                                nextPrayerTime = nextPrayerTimeFormatted,
                                countdown = countdownToNextPrayer,
                                progressFraction = countdownFraction,
                                accentColor = accentColor,
                                highlightColor = highlightColor,
                                isLandscape = false
                            )
                        }

                        item {
                            PrayerGridList(
                                times = calculatedTimes,
                                activePrayer = activePrayer,
                                accentColor = accentColor,
                                highlightColor = highlightColor,
                                isLandscape = false
                            )
                        }

                        item {
                            ReflectionCard(
                                reflection = spiritualReflection,
                                isLoading = isLoadingReflection,
                                accentColor = accentColor,
                                onRefresh = { viewModel.loadReflection(activePrayer, settings.cityName) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Settings Interface Modal
    if (showSettingsDialog) {
        SettingsDialog(
            presetCities = viewModel.cityPresets,
            settings = settings,
            isRamadanMode = isRamadanMode,
            accentColor = accentColor,
            onDismiss = { showSettingsDialog = false },
            onSave = { updatedSettings ->
                viewModel.saveSettings(updatedSettings)
                showSettingsDialog = false
            },
            onSelectPreset = { preset ->
                viewModel.selectCityPreset(preset)
                showSettingsDialog = false
            }
        )
    }
}

// 1. Celestial Time & Countdown Display Component
@Composable
fun CelestialTimeCard(
    currentTime: Calendar,
    activePrayer: String,
    nextPrayer: String,
    nextPrayerTime: String,
    countdown: String,
    progressFraction: Float,
    accentColor: Color,
    highlightColor: Color,
    isLandscape: Boolean
) {
    // Elegant pulsing animation around the clock
    val infiniteTransition = rememberInfiniteTransition(label = "breathing")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Formatted Clock
    val sdfClock = remember { SimpleDateFormat("HH:mm:ss", Locales.arabic) }
    val sdfDateAr = remember { SimpleDateFormat("EEEE، d MMMM yyyy", Locales.arabic) }
    
    val timeStr = sdfClock.format(currentTime.time)
    val dateStrAr = sdfDateAr.format(currentTime.time)
    val hijriStr = remember(currentTime) { PrayerTimeCalculator.getEstimatedHijriDate(currentTime) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isLandscape) Modifier.fillMaxHeight() else Modifier.wrapContentHeight())
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.02f))
                ),
                RoundedCornerShape(24.dp)
            ),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.03f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            // High-aesthetic custom canvas drawn sky-dome background behind clock
            Canvas(modifier = Modifier.fillMaxSize().blur(10.dp)) {
                // Background celestial soft lighting
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accentColor.copy(alpha = 0.08f), Color.Transparent),
                        center = center,
                        radius = size.minDimension / 1.5f
                    ),
                    radius = size.minDimension / 1.5f
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                // Active/Next Prayer visual indicator and ticker
                Text(
                    text = "الصلاة القادمة: $nextPrayer في $nextPrayerTime",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Splendid Interactive circular progress sun/moon tracking arena
                Box(
                    modifier = Modifier
                        .size(if (isLandscape) 180.dp else 210.dp)
                        .scale(pulseScale),
                    contentAlignment = Alignment.Center
                ) {
                    // Sky trajectory drawn
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 5.dp.toPx()
                        // Sky dome arc orbit path for Sun
                        drawArc(
                            color = Color.White.copy(alpha = 0.06f),
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, pathEffect = PathEffect.dashPathEffect(floatArrayOf(15f, 15f), 0f))
                        )

                        // Progress glow track representing daytime countdown progress
                        drawArc(
                            color = accentColor,
                            startAngle = 140f,
                            sweepAngle = 260f * progressFraction,
                            useCenter = false,
                            style = Stroke(width = strokeWidth + 2.dp.toPx())
                        )
                    }

                    // Ticking core details
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = countdown,
                            color = highlightColor,
                            fontSize = if (isLandscape) 30.sp else 34.sp,
                            fontWeight = FontWeight.Bold,
                            style = LocalTextStyle.current.copy(
                                shadow = Shadow(
                                    color = highlightColor.copy(alpha = 0.6f),
                                    offset = Offset(0f, 4f),
                                    blurRadius = 8f
                                )
                            )
                        )
                        Text(
                            text = "باقي على الإقامة/الأذان",
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Real-time Digital clock
                Text(
                    text = timeStr,
                    color = Color.White,
                    fontSize = if (isLandscape) 32.sp else 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp,
                    style = LocalTextStyle.current.copy(
                        fontFamily = FontFamily.Monospace,
                        shadow = Shadow(
                            color = accentColor.copy(alpha = 0.6f),
                            offset = Offset(0f, 2f),
                            blurRadius = 6f
                        )
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Visual Calendar Dates
                Text(
                    text = dateStrAr,
                    color = Color.White.copy(alpha = 0.75f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = hijriStr,
                    color = accentColor,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

// 2. Translucent Prayer Times layout grid
@Composable
fun PrayerGridList(
    times: PrayerTimeCalculator.PrayerTimes?,
    activePrayer: String,
    accentColor: Color,
    highlightColor: Color,
    isLandscape: Boolean
) {
    if (times == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = accentColor)
        }
        return
    }

    // List structure mapped
    data class PrayerStruct(
        val name: String,
        val icon: ImageVector,
        val value: Double,
        val isAzaan: Boolean = true
    )

    val prayersList = remember(times) {
        listOf(
            PrayerStruct("الفجر", Icons.Outlined.LightMode, times.fajr),
            PrayerStruct("الشروق", Icons.Outlined.WbTwilight, times.sunrise, false),
            PrayerStruct("الظهر", Icons.Outlined.WbSunny, times.dhuhr),
            PrayerStruct("العصر", Icons.Outlined.FilterDrama, times.asr),
            PrayerStruct("المغرب", Icons.Outlined.NightsStay, times.maghrib),
            PrayerStruct("العشاء", Icons.Outlined.DarkMode, times.isha)
        )
    }

    if (isLandscape) {
        // Flat compact grid for TV Screen space efficiency (Horizontal alignment)
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(prayersList) { prayer ->
                PrayerItemCard(
                    prayer = prayer,
                    isActive = activePrayer == prayer.name,
                    formattedVal = PrayerTimeCalculator.formatTime12(prayer.value, true),
                    accentColor = accentColor,
                    highlightColor = highlightColor,
                    isCompact = true
                )
            }
        }
    } else {
        // Vertical stacked list (Mobile screen portrait)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            prayersList.forEach { prayer ->
                PrayerItemCard(
                    prayer = prayer,
                    isActive = activePrayer == prayer.name,
                    formattedVal = PrayerTimeCalculator.formatTime12(prayer.value, true),
                    accentColor = accentColor,
                    highlightColor = highlightColor,
                    isCompact = false
                )
            }
        }
    }
}

// Single glassmorphic Prayer card
@Composable
fun PrayerItemCard(
    prayer: Any, // Expecting PrayerStruct
    isActive: Boolean,
    formattedVal: String,
    accentColor: Color,
    highlightColor: Color,
    isCompact: Boolean
) {
    val name = remember(prayer) {
        val f = prayer.javaClass.getDeclaredField("name")
        f.isAccessible = true
        f.get(prayer) as String
    }
    val icon = remember(prayer) {
        val f = prayer.javaClass.getDeclaredField("icon")
        f.isAccessible = true
        f.get(prayer) as ImageVector
    }
    val isAzaan = remember(prayer) {
        val f = prayer.javaClass.getDeclaredField("isAzaan")
        f.isAccessible = true
        f.get(prayer) as Boolean
    }

    // Border glowing transition
    val activeBorderBrush = remember(accentColor, highlightColor) {
        Brush.sweepGradient(
            colors = listOf(accentColor, highlightColor, accentColor)
        )
    }

    val cardBg = if (isActive) {
        accentColor.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.03f)
    }

    val glowAlpha by animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = repeatRepeatable(),
        label = "glow"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isCompact) Modifier.height(72.dp) else Modifier.height(58.dp))
            .border(
                1.5.dp,
                if (isActive) activeBorderBrush else Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.01f))
                ),
                RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Icon block
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            if (isActive) accentColor.copy(alpha = 0.2f)
                            else Color.White.copy(alpha = 0.04f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = name,
                        tint = if (isActive) highlightColor else Color.White.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column {
                    Text(
                        text = name,
                        color = if (isActive) Color.White else Color.White.copy(alpha = 0.85f),
                        fontSize = 15.sp,
                        fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                    )
                    if (isActive && isAzaan) {
                        Text(
                            text = "نشط الآن",
                            color = highlightColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Prayer time value
            Text(
                text = formattedVal,
                color = if (isActive) Color.White else Color.White.copy(alpha = 0.9f),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(
                    fontFamily = FontFamily.Monospace,
                    shadow = if (isActive) Shadow(
                        color = highlightColor.copy(alpha = 0.5f),
                        offset = Offset(0f, 2f),
                        blurRadius = 4f
                    ) else null
                )
            )
        }
    }
}

@Composable
fun <T> repeatRepeatable(): AnimationSpec<T> {
    // Custom template helper since infinite transitions can be verbose
    return tween(1000)
}

// 3. Spiritual reflection and calligraphic quotation section
@Composable
fun ReflectionCard(
    reflection: String,
    isLoading: Boolean,
    accentColor: Color,
    onRefresh: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.01f))
                ),
                RoundedCornerShape(20.dp)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.02f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = "Reflection Icon",
                                tint = accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تأملات وتدبر إيماني ذكي (Gemini AI)",
                            color = accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Refresh Button
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(24.dp),
                        enabled = !isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh reflection",
                            tint = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize()
                        ) {
                            item {
                                Text(
                                    text = reflection,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 13.sp,
                                    lineHeight = 22.sp,
                                    textAlign = TextAlign.Start,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// 4. Detailed Manual Settings Dialogue Box
@Composable
fun SettingsDialog(
    presetCities: List<PrayerViewModel.CityPreset>,
    settings: PrayerSettings,
    isRamadanMode: Boolean,
    accentColor: Color,
    onDismiss: () -> Unit,
    onSave: (PrayerSettings) -> Unit,
    onSelectPreset: (PrayerViewModel.CityPreset) -> Unit
) {
    // Temp states inside dialogue
    var currentCityName by remember { mutableStateOf(settings.cityName) }
    var currentLatitude by remember { mutableStateOf(settings.latitude.toString()) }
    var currentLongitude by remember { mutableStateOf(settings.longitude.toString()) }
    var currentOffsetFajr by remember { mutableStateOf(settings.fajrOffset.toString()) }
    var currentOffsetIsha by remember { mutableStateOf(settings.ishaOffset.toString()) }
    var currentMethodId by remember { mutableStateOf(settings.calculationMethodId) }
    var currentSchoolId by remember { mutableStateOf(settings.asrSchoolId) }
    var currentThemeId by remember { mutableStateOf(settings.selectedThemeId) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF161A22))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "إعدادات مواقيت الصلاة واللوحة",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable configs contents
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Fast preset selective section
                    item {
                        Text(
                            text = "اختر مدينتك مباشرة (تعديل سريع):",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(presetCities) { city ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (settings.cityName == city.nameAr) accentColor.copy(alpha = 0.25f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            1.dp,
                                            if (settings.cityName == city.nameAr) accentColor else Color.Transparent,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { onSelectPreset(city) }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = city.nameAr,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Precise coordinates
                    item {
                        Text(
                            text = "الإحداثيات الجغرافية:",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextField(
                                value = currentCityName,
                                onValueChange = { currentCityName = it },
                                label = { Text("اسم المدينة", color = Color.White.copy(0.5f), fontSize = 11.sp) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1.5f),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextField(
                                value = currentLatitude,
                                onValueChange = { currentLatitude = it },
                                label = { Text("خط العرض", color = Color.White.copy(0.5f)) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                                    focusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            TextField(
                                value = currentLongitude,
                                onValueChange = { currentLongitude = it },
                                label = { Text("خط الطول", color = Color.White.copy(0.5f)) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                                    focusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }

                    // Visual themes picking
                    item {
                        Text(
                            text = "سمات الألوان الفنية والجمالية للمظهر:",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val themes = listOf(
                                "الكوني الداكن" to 0,
                                "العنبر الصحراوي" to 1,
                                "الأخضر الزمردي" to 2,
                                "الرمادي الفولاذي" to 3
                            )
                            themes.forEach { t ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (currentThemeId == t.second) accentColor.copy(alpha = 0.25f)
                                            else Color.White.copy(alpha = 0.05f)
                                        )
                                        .border(
                                            1.dp,
                                            if (currentThemeId == t.second) accentColor else Color.White.copy(alpha = 0.05f),
                                            RoundedCornerShape(8.dp)
                                        )
                                        .clickable { currentThemeId = t.second }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = t.first,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Calculations Methods
                    item {
                        Text(
                            text = "هيئة الحساب والتوقيت (معيار الزوايا):",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        val methods = listOf(
                            "تقويم أم القرى (مكة)" to 0,
                            "الهيئة المصرية للمساحة" to 1,
                            "رابطة العالم الإسلامي" to 2,
                            "مجلس دول الخليج العربي" to 3,
                            "جامعة العلوم الإسلامية بكراتشي" to 4
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            methods.forEach { m ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (currentMethodId == m.second) accentColor.copy(alpha = 0.15f)
                                            else Color.White.copy(alpha = 0.03f)
                                        )
                                        .clickable { currentMethodId = m.second }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(text = m.first, color = Color.White, fontSize = 12.sp)
                                    RadioButton(
                                        selected = currentMethodId == m.second,
                                        onClick = { currentMethodId = m.second },
                                        colors = RadioButtonDefaults.colors(selectedColor = accentColor)
                                    )
                                }
                            }
                        }
                    }

                    // Jurisprudential Schools (Shafi vs Hanafi for Asr)
                    item {
                        Text(
                            text = "المذهب الفقهي لصلاة العصر والسجود:",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            listOf("الجمهور (الشافعي، المالكي، الحنبلي)" to 0, "المذهب الحنفي (ظل المثلين)" to 1).forEach { sch ->
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (currentSchoolId == sch.second) accentColor.copy(alpha = 0.15f)
                                            else Color.White.copy(alpha = 0.03f)
                                        )
                                        .clickable { currentSchoolId = sch.second }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = currentSchoolId == sch.second,
                                        onClick = { currentSchoolId = sch.second },
                                        colors = RadioButtonDefaults.colors(selectedColor = accentColor)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(text = sch.first, color = Color.White, fontSize = 10.sp, maxLines = 2)
                                }
                            }
                        }
                    }

                    // Precise Offsets adjustments
                    item {
                        Text(
                            text = "تعديلات الدقائق المخصصة (+/-):",
                            color = accentColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextField(
                                value = currentOffsetFajr,
                                onValueChange = { currentOffsetFajr = it },
                                label = { Text("إزاحة الفجر (دقائق)", color = Color.White.copy(0.5f), fontSize = 10.sp) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                                    focusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            TextField(
                                value = currentOffsetIsha,
                                onValueChange = { currentOffsetIsha = it },
                                label = { Text("إزاحة العشاء (دقائق)", color = Color.White.copy(0.5f), fontSize = 10.sp) },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.White.copy(alpha = 0.05f),
                                    unfocusedContainerColor = Color.White.copy(alpha = 0.03f),
                                    focusedTextColor = Color.White
                                ),
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Standard control action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.1f)),
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "إلغاء", color = Color.White)
                    }

                    Button(
                        onClick = {
                            val lat = currentLatitude.toDoubleOrNull() ?: settings.latitude
                            val lon = currentLongitude.toDoubleOrNull() ?: settings.longitude
                            val oFajr = currentOffsetFajr.toIntOrNull() ?: settings.fajrOffset
                            val oIsha = currentOffsetIsha.toIntOrNull() ?: settings.ishaOffset
                            
                            // Estimate timezone from longitude rough estimation
                            val tz = Math.round(lon / 15.0).toDouble()

                            val updated = settings.copy(
                                cityName = currentCityName,
                                latitude = lat,
                                longitude = lon,
                                timezone = tz,
                                calculationMethodId = currentMethodId,
                                asrSchoolId = currentSchoolId,
                                selectedThemeId = currentThemeId,
                                fajrOffset = oFajr,
                                ishaOffset = oIsha
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("save_settings_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(text = "حفظ وإعادة حساب", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// Fixed translation utility for dates locale format stability
object Locales {
    val arabic = Locale("ar", "SA")
}
