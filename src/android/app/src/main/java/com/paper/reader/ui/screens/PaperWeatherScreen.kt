package com.paper.reader.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.paper.reader.data.CitySearchResult
import com.paper.reader.data.WeatherIconType
import com.paper.reader.data.WeatherParser
import com.paper.reader.data.WeatherRepository
import com.paper.reader.data.WeatherSnapshot
import com.paper.reader.ui.components.PaperIconButton
import com.paper.reader.ui.components.PaperSecondaryButton
import com.paper.reader.ui.components.PaperTextField
import com.paper.reader.ui.components.paperClickable
import com.paper.reader.ui.theme.LocalPaperColors
import com.paper.reader.ui.theme.PaperType
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun PaperWeatherScreen(
    weatherRepository: WeatherRepository,
    cachedSnapshot: WeatherSnapshot?,
    locationPermissionGranted: Boolean,
    onRequestLocationPermission: () -> Unit,
    onSnapshotUpdated: (WeatherSnapshot) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    val scope = rememberCoroutineScope()

    var snapshot by remember { mutableStateOf(cachedSnapshot) }
    var useFahrenheit by rememberSaveable { mutableStateOf(weatherRepository.loadUseFahrenheit()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var cityPickerOpen by rememberSaveable { mutableStateOf(false) }

    val fullDate = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
    }

    fun refreshWeather(cityOverride: String? = null, latOverride: Double? = null, lonOverride: Double? = null) {
        scope.launch {
            isLoading = true
            errorMessage = null
            val (savedCity, savedLat, savedLon) = weatherRepository.loadSavedLocation()
            val targetCity = cityOverride ?: savedCity
            val targetLat = latOverride ?: savedLat
            val targetLon = lonOverride ?: savedLon

            weatherRepository.fetchLiveWeather(targetCity, targetLat, targetLon, useFahrenheit)
                .onSuccess { fresh ->
                    snapshot = fresh
                    onSnapshotUpdated(fresh)
                }
                .onFailure { err ->
                    errorMessage = err.message ?: "Unable to fetch live weather."
                }
            isLoading = false
        }
    }

    fun useDeviceLocation() {
        if (!locationPermissionGranted) {
            onRequestLocationPermission()
            return
        }
        scope.launch {
            isLoading = true
            val resolved = weatherRepository.resolveDeviceLocation()
            if (resolved != null) {
                refreshWeather(resolved.first, resolved.second, resolved.third)
            } else {
                isLoading = false
                errorMessage = "Device location unavailable right now. Choose a city manually."
            }
        }
    }

    LaunchedEffect(Unit) {
        if (snapshot == null) {
            if (locationPermissionGranted) {
                val resolved = weatherRepository.resolveDeviceLocation()
                if (resolved != null) {
                    refreshWeather(resolved.first, resolved.second, resolved.third)
                    return@LaunchedEffect
                }
            }
            refreshWeather()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Bar (City + Date + Unit + Refresh)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        PaperIconButton(
                            icon = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back to Home",
                            onClick = onBack
                        )
                        Row(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .paperClickable(
                                    role = Role.Button,
                                    contentDescription = "Change weather city"
                                ) { cityPickerOpen = true }
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = snapshot?.cityName ?: weatherRepository.loadSavedLocation().first,
                                style = PaperType.headlineSm,
                                color = colors.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                .background(colors.surface)
                                .paperClickable(
                                    role = Role.Button,
                                    contentDescription = if (useFahrenheit) "Switch to Celsius" else "Switch to Fahrenheit"
                                ) {
                                    useFahrenheit = !useFahrenheit
                                    weatherRepository.saveUseFahrenheit(useFahrenheit)
                                    refreshWeather()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (useFahrenheit) "°F" else "°C",
                                style = PaperType.labelLg,
                                color = colors.onSurface
                            )
                        }
                        PaperIconButton(
                            icon = Icons.Outlined.Refresh,
                            contentDescription = "Refresh live weather",
                            onClick = { refreshWeather() }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = fullDate,
                        style = PaperType.bodyMd,
                        color = colors.onSurfaceVariant
                    )
                    if (isLoading) {
                        Text(
                            text = "Updating...",
                            style = PaperType.metricMono,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = colors.outline)
            }

            // Main Kindle Weather Content
            val data = snapshot
            if (data == null && errorMessage != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                        .background(colors.surfaceLowest)
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(text = "Weather unavailable", style = PaperType.headlineSm, color = colors.onSurface)
                    Text(text = errorMessage ?: "", style = PaperType.bodyMd, color = colors.onSurfaceVariant)
                    PaperSecondaryButton(
                        text = "Retry",
                        onClick = { refreshWeather() },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else if (data == null) {
                Box(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Loading live forecast...",
                        style = PaperType.metricMono,
                        color = colors.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Hero Row: Large Line-Art Weather Icon + Huge Temperature + Condition
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KindleWeatherGlyph(
                            iconType = data.iconType,
                            modifier = Modifier.size(116.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${data.currentTemp}°",
                                fontFamily = FontFamily.SansSerif,
                                fontWeight = FontWeight.Light,
                                fontSize = 76.sp,
                                lineHeight = 80.sp,
                                color = colors.onSurface
                            )
                            Text(
                                text = data.conditionLabel,
                                style = PaperType.headlineSm,
                                color = colors.onSurface
                            )
                        }
                    }

                    // High / Low / Wind Block
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Text(
                                text = "High ${data.highTemp}°",
                                style = PaperType.titleMd,
                                color = colors.onSurface
                            )
                            Text(
                                text = "Low ${data.lowTemp}°",
                                style = PaperType.titleMd,
                                color = colors.onSurface
                            )
                        }
                        val windUnitLabel = if (data.useFahrenheit) "mph" else "km/h"
                        Text(
                            text = "Wind ${data.windSpeed} $windUnitLabel",
                            style = PaperType.bodyMd,
                            color = colors.onSurfaceVariant
                        )
                    }

                    HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

                    // Upcoming Headline Row (matching "Rain in 2d" on Kindle photo)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        KindleWeatherGlyph(
                            iconType = data.upcomingIcon,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.size(14.dp))
                        Text(
                            text = data.upcomingHeadline,
                            style = PaperType.headlineLgMobile,
                            color = colors.onSurface
                        )
                    }

                    // Compact 5-Day Outlook Strip
                    if (data.daily.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                                .background(colors.surfaceLowest)
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            data.daily.take(5).forEach { day ->
                                val (_, dayIcon) = WeatherParser.describeWmoCode(day.wmoCode)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = day.dayLabel,
                                        style = PaperType.labelMd,
                                        color = colors.onSurfaceVariant
                                    )
                                    KindleWeatherGlyph(
                                        iconType = dayIcon,
                                        modifier = Modifier.size(26.dp)
                                    )
                                    Text(
                                        text = "${day.maxTemp}°/${day.minTemp}°",
                                        style = PaperType.metricMono,
                                        color = colors.onSurface
                                    )
                                }
                            }
                        }
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            style = PaperType.labelMd,
                            color = colors.onSurfaceVariant
                        )
                    }
                }
            }

            // Footer: Attribution + Location Controls
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PaperSecondaryButton(
                        text = "Change city",
                        onClick = { cityPickerOpen = true },
                        modifier = Modifier.weight(1f)
                    )
                    PaperSecondaryButton(
                        text = if (locationPermissionGranted) "Use GPS" else "Allow Location",
                        onClick = { useDeviceLocation() },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "${snapshot?.updatedLabel ?: "Live"} · Open-Meteo.com (CC BY 4.0)",
                    style = PaperType.labelMd,
                    color = colors.onSurfaceVariant
                )
            }
        }

        // City Search Modal
        if (cityPickerOpen) {
            WeatherCityPickerModal(
                weatherRepository = weatherRepository,
                locationPermissionGranted = locationPermissionGranted,
                onSelectCity = { city ->
                    cityPickerOpen = false
                    refreshWeather(city.name, city.latitude, city.longitude)
                },
                onUseDeviceLocation = {
                    cityPickerOpen = false
                    useDeviceLocation()
                },
                onDismiss = { cityPickerOpen = false }
            )
        }
    }
}

@Composable
private fun WeatherCityPickerModal(
    weatherRepository: WeatherRepository,
    locationPermissionGranted: Boolean,
    onSelectCity: (CitySearchResult) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalPaperColors.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf<List<CitySearchResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchErr by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onDismiss)

    fun runSearch() {
        if (query.isBlank()) return
        scope.launch {
            searching = true
            searchErr = null
            weatherRepository.searchCities(query)
                .onSuccess { list -> results = list }
                .onFailure { err -> searchErr = err.message ?: "Search failed" }
            searching = false
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.surface)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Select city", style = PaperType.headlineSm, color = colors.onSurface)
            PaperIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = "Close city picker",
                onClick = onDismiss
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PaperTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = "City name (e.g., Dubai, London)...",
                imeAction = ImeAction.Search,
                onImeAction = { runSearch() },
                contentDescription = "Search city name",
                modifier = Modifier.weight(1f)
            )
            PaperSecondaryButton(
                text = "Search",
                onClick = { runSearch() }
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .border(1.dp, colors.outline, RoundedCornerShape(2.dp))
                .background(colors.surfaceLowest)
                .paperClickable(role = Role.Button, onClick = onUseDeviceLocation)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.MyLocation,
                contentDescription = null,
                tint = colors.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (locationPermissionGranted) "Use current device location" else "Allow location for local weather",
                style = PaperType.titleMd,
                color = colors.onSurface
            )
        }

        if (searching) {
            Text(text = "Searching cities...", style = PaperType.metricMono, color = colors.onSurfaceVariant)
        }
        if (searchErr != null) {
            Text(text = searchErr ?: "", style = PaperType.bodyMd, color = colors.onSurfaceVariant)
        }

        HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)

        LazyColumn(modifier = Modifier.weight(1f)) {
            items(results) { item ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .paperClickable(role = Role.Button) { onSelectCity(item) }
                        .padding(vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(text = item.name, style = PaperType.titleMd, color = colors.onSurface)
                    if (item.adminOrCountry.isNotBlank()) {
                        Text(text = item.adminOrCountry, style = PaperType.labelMd, color = colors.onSurfaceVariant)
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = colors.outlineVariant)
            }
        }
    }
}

/**
 * Clean monochrome e-ink line-art weather glyphs modeled after Kindle Weather Station icons.
 */
@Composable
fun KindleWeatherGlyph(
    iconType: WeatherIconType,
    modifier: Modifier = Modifier
) {
    val colors = LocalPaperColors.current
    Canvas(
        modifier = modifier.semantics { contentDescription = iconType.name }
    ) {
        val ink = colors.onSurface
        val strokeWidth = (size.minDimension * 0.045f).coerceIn(1.5.dp.toPx(), 4.dp.toPx())
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)

        fun drawSun(cx: Float, cy: Float, radius: Float, rayLen: Float) {
            drawCircle(color = ink, radius = radius, center = Offset(cx, cy), style = stroke)
            val rayStart = radius * 1.45f
            val rayEnd = rayStart + rayLen
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0)
                val sx = cx + (cos(angle) * rayStart).toFloat()
                val sy = cy + (sin(angle) * rayStart).toFloat()
                val ex = cx + (cos(angle) * rayEnd).toFloat()
                val ey = cy + (sin(angle) * rayEnd).toFloat()
                drawLine(color = ink, start = Offset(sx, sy), end = Offset(ex, ey), strokeWidth = strokeWidth, cap = StrokeCap.Round)
            }
        }

        fun drawCloud(left: Float, top: Float, w: Float, h: Float) {
            val baseY = top + h
            val path = Path().apply {
                moveTo(left + w * 0.22f, baseY)
                lineTo(left + w * 0.80f, baseY)
                cubicTo(left + w * 0.98f, baseY, left + w * 0.98f, top + h * 0.48f, left + w * 0.76f, top + h * 0.48f)
                cubicTo(left + w * 0.72f, top + h * 0.12f, left + w * 0.36f, top + h * 0.10f, left + w * 0.30f, top + h * 0.42f)
                cubicTo(left + w * 0.06f, top + h * 0.44f, left + w * 0.04f, baseY, left + w * 0.22f, baseY)
                close()
            }
            drawPath(path = path, color = ink, style = stroke)
        }

        when (iconType) {
            WeatherIconType.SUN -> {
                drawSun(
                    cx = size.width * 0.5f,
                    cy = size.height * 0.5f,
                    radius = size.minDimension * 0.20f,
                    rayLen = size.minDimension * 0.14f
                )
            }
            WeatherIconType.PARTLY_CLOUDY -> {
                drawSun(
                    cx = size.width * 0.36f,
                    cy = size.height * 0.36f,
                    radius = size.minDimension * 0.13f,
                    rayLen = size.minDimension * 0.09f
                )
                drawCloud(
                    left = size.width * 0.24f,
                    top = size.height * 0.34f,
                    w = size.width * 0.68f,
                    h = size.height * 0.46f
                )
            }
            WeatherIconType.CLOUDY -> {
                drawCloud(
                    left = size.width * 0.10f,
                    top = size.height * 0.24f,
                    w = size.width * 0.80f,
                    h = size.height * 0.52f
                )
            }
            WeatherIconType.FOG -> {
                drawCloud(
                    left = size.width * 0.14f,
                    top = size.height * 0.16f,
                    w = size.width * 0.72f,
                    h = size.height * 0.42f
                )
                for (i in 0..2) {
                    val y = size.height * (0.68f + i * 0.11f)
                    drawLine(ink, Offset(size.width * 0.18f, y), Offset(size.width * 0.82f, y), strokeWidth, StrokeCap.Round)
                }
            }
            WeatherIconType.RAIN -> {
                drawCloud(
                    left = size.width * 0.12f,
                    top = size.height * 0.14f,
                    w = size.width * 0.76f,
                    h = size.height * 0.46f
                )
                val xs = listOf(0.28f, 0.44f, 0.60f, 0.74f)
                xs.forEachIndexed { idx, xFrac ->
                    val startY = size.height * (if (idx % 2 == 0) 0.67f else 0.71f)
                    val endY = startY + size.height * 0.14f
                    val sx = size.width * xFrac
                    drawLine(ink, Offset(sx, startY), Offset(sx - size.width * 0.04f, endY), strokeWidth, StrokeCap.Round)
                }
            }
            WeatherIconType.SNOW -> {
                drawCloud(
                    left = size.width * 0.12f,
                    top = size.height * 0.14f,
                    w = size.width * 0.76f,
                    h = size.height * 0.46f
                )
                listOf(0.32f, 0.50f, 0.68f).forEach { xFrac ->
                    drawCircle(
                        color = ink,
                        radius = strokeWidth * 0.9f,
                        center = Offset(size.width * xFrac, size.height * 0.76f)
                    )
                }
            }
            WeatherIconType.STORM -> {
                drawCloud(
                    left = size.width * 0.12f,
                    top = size.height * 0.14f,
                    w = size.width * 0.76f,
                    h = size.height * 0.44f
                )
                val bolt = Path().apply {
                    moveTo(size.width * 0.52f, size.height * 0.62f)
                    lineTo(size.width * 0.43f, size.height * 0.76f)
                    lineTo(size.width * 0.55f, size.height * 0.76f)
                    lineTo(size.width * 0.46f, size.height * 0.90f)
                }
                drawPath(path = bolt, color = ink, style = stroke)
            }
        }
    }
}
