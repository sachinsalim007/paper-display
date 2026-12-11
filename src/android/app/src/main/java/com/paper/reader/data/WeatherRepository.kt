package com.paper.reader.data

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class WeatherIconType {
    SUN,
    PARTLY_CLOUDY,
    CLOUDY,
    FOG,
    RAIN,
    SNOW,
    STORM
}

data class DailyForecastPoint(
    val dayLabel: String,
    val wmoCode: Int,
    val maxTemp: Int,
    val minTemp: Int,
    val precipProb: Int
)

data class WeatherSnapshot(
    val cityName: String,
    val latitude: Double,
    val longitude: Double,
    val currentTemp: Int,
    val highTemp: Int,
    val lowTemp: Int,
    val windSpeed: Int,
    val conditionLabel: String,
    val iconType: WeatherIconType,
    val upcomingHeadline: String,
    val upcomingIcon: WeatherIconType,
    val updatedLabel: String,
    val useFahrenheit: Boolean,
    val daily: List<DailyForecastPoint>
)

data class CitySearchResult(
    val name: String,
    val adminOrCountry: String,
    val latitude: Double,
    val longitude: Double
)

object WeatherParser {

    fun parseOpenMeteoResponse(
        jsonString: String,
        cityName: String,
        latitude: Double,
        longitude: Double,
        useFahrenheit: Boolean,
        updatedLabel: String
    ): WeatherSnapshot {
        val root = JSONObject(jsonString)
        val current = root.getJSONObject("current")
        val tempNow = current.getDouble("temperature_2m").roundToInt()
        val wmoNow = current.optInt("weather_code", 0)
        val windNow = current.optDouble("wind_speed_10m", 0.0).roundToInt()

        val dailyObj = root.getJSONObject("daily")
        val dates = dailyObj.getJSONArray("time")
        val codes = dailyObj.getJSONArray("weather_code")
        val maxArr = dailyObj.getJSONArray("temperature_2m_max")
        val minArr = dailyObj.getJSONArray("temperature_2m_min")
        val precipArr = dailyObj.optJSONArray("precipitation_probability_max")

        val dayFormatIn = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val dayFormatOut = SimpleDateFormat("EEE", Locale.getDefault())

        val dailyList = buildList {
            for (i in 0 until dates.length().coerceAtMost(6)) {
                val rawDate = dates.getString(i)
                val dayLabel = if (i == 0) {
                    "Today"
                } else {
                    runCatching {
                        val parsed = dayFormatIn.parse(rawDate)
                        if (parsed != null) dayFormatOut.format(parsed) else rawDate
                    }.getOrDefault(rawDate)
                }
                add(
                    DailyForecastPoint(
                        dayLabel = dayLabel,
                        wmoCode = codes.optInt(i, 0),
                        maxTemp = maxArr.optDouble(i, tempNow.toDouble()).roundToInt(),
                        minTemp = minArr.optDouble(i, tempNow.toDouble()).roundToInt(),
                        precipProb = precipArr?.optInt(i, 0) ?: 0
                    )
                )
            }
        }

        val todayHigh = dailyList.firstOrNull()?.maxTemp ?: tempNow
        val todayLow = dailyList.firstOrNull()?.minTemp ?: tempNow
        val (nowLabel, nowIcon) = describeWmoCode(wmoNow)
        val (upcomingText, upcomingIcon) = summarizeUpcoming(dailyList, nowIcon)

        return WeatherSnapshot(
            cityName = cityName,
            latitude = latitude,
            longitude = longitude,
            currentTemp = tempNow,
            highTemp = todayHigh,
            lowTemp = todayLow,
            windSpeed = windNow,
            conditionLabel = nowLabel,
            iconType = nowIcon,
            upcomingHeadline = upcomingText,
            upcomingIcon = upcomingIcon,
            updatedLabel = updatedLabel,
            useFahrenheit = useFahrenheit,
            daily = dailyList
        )
    }

    fun describeWmoCode(code: Int): Pair<String, WeatherIconType> = when (code) {
        0 -> "Clear" to WeatherIconType.SUN
        1 -> "Mainly Clear" to WeatherIconType.SUN
        2 -> "Partly Cloudy" to WeatherIconType.PARTLY_CLOUDY
        3 -> "Overcast" to WeatherIconType.CLOUDY
        45, 48 -> "Fog" to WeatherIconType.FOG
        51, 53, 55, 56, 57 -> "Drizzle" to WeatherIconType.RAIN
        61, 63, 65, 66, 67, 80, 81, 82 -> "Rain" to WeatherIconType.RAIN
        71, 73, 75, 77, 85, 86 -> "Snow" to WeatherIconType.SNOW
        95, 96, 99 -> "Thunderstorm" to WeatherIconType.STORM
        else -> "Cloudy" to WeatherIconType.CLOUDY
    }

    fun summarizeUpcoming(daily: List<DailyForecastPoint>, fallbackIcon: WeatherIconType): Pair<String, WeatherIconType> {
        for (i in 1 until daily.size) {
            val day = daily[i]
            val (_, icon) = describeWmoCode(day.wmoCode)
            if (icon == WeatherIconType.RAIN || icon == WeatherIconType.STORM || icon == WeatherIconType.SNOW || day.precipProb >= 50) {
                val word = when (icon) {
                    WeatherIconType.STORM -> "Storm"
                    WeatherIconType.SNOW -> "Snow"
                    else -> "Rain"
                }
                val whenStr = if (i == 1) "tomorrow" else "in ${i}d"
                val outIcon = if (icon == WeatherIconType.STORM || icon == WeatherIconType.SNOW) icon else WeatherIconType.RAIN
                return "$word $whenStr" to outIcon
            }
        }
        val tomorrow = daily.getOrNull(1)
        return if (tomorrow != null) {
            val (cond, icon) = describeWmoCode(tomorrow.wmoCode)
            "$cond tomorrow" to icon
        } else {
            "Steady" to fallbackIcon
        }
    }
}

class WeatherRepository(private val context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSavedLocation(): Triple<String, Double, Double> {
        val city = prefs.getString(KEY_CITY, null) ?: "Dubai"
        val lat = prefs.getFloat(KEY_LAT, 25.2048f).toDouble()
        val lon = prefs.getFloat(KEY_LON, 55.2708f).toDouble()
        return Triple(city, lat, lon)
    }

    fun loadUseFahrenheit(): Boolean = prefs.getBoolean(KEY_FAHRENHEIT, false)

    fun saveUseFahrenheit(value: Boolean) {
        prefs.edit().putBoolean(KEY_FAHRENHEIT, value).apply()
    }

    fun saveLocation(city: String, lat: Double, lon: Double) {
        prefs.edit()
            .putString(KEY_CITY, city)
            .putFloat(KEY_LAT, lat.toFloat())
            .putFloat(KEY_LON, lon.toFloat())
            .apply()
    }

    fun loadCachedWeather(): WeatherSnapshot? {
        val json = prefs.getString(KEY_CACHED_JSON, null) ?: return null
        val (city, lat, lon) = loadSavedLocation()
        val updated = prefs.getString(KEY_CACHED_TIME, "Cached") ?: "Cached"
        val useF = prefs.getBoolean(KEY_CACHED_FAHRENHEIT, loadUseFahrenheit())
        return runCatching {
            WeatherParser.parseOpenMeteoResponse(json, city, lat, lon, useF, updated)
        }.getOrNull()
    }

    suspend fun fetchLiveWeather(
        city: String,
        lat: Double,
        lon: Double,
        useFahrenheit: Boolean
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val tempUnit = if (useFahrenheit) "fahrenheit" else "celsius"
            val windUnit = if (useFahrenheit) "mph" else "kmh"
            val urlStr = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=$lat&longitude=$lon" +
                "&current=temperature_2m,weather_code,wind_speed_10m" +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
                "&timezone=auto" +
                "&temperature_unit=$tempUnit" +
                "&wind_speed_unit=$windUnit"

            val body = httpGet(urlStr)
            val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
            val updated = "Updated ${timeFmt.format(Date())}"
            val snapshot = WeatherParser.parseOpenMeteoResponse(
                jsonString = body,
                cityName = city,
                latitude = lat,
                longitude = lon,
                useFahrenheit = useFahrenheit,
                updatedLabel = updated
            )

            saveLocation(city, lat, lon)
            prefs.edit()
                .putString(KEY_CACHED_JSON, body)
                .putString(KEY_CACHED_TIME, updated)
                .putBoolean(KEY_CACHED_FAHRENHEIT, useFahrenheit)
                .apply()

            snapshot
        }
    }

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val urlStr = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=en&format=json"
            val body = httpGet(urlStr)
            val root = JSONObject(body)
            val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.getString("name")
                    val admin = obj.optString("admin1", "")
                    val country = obj.optString("country", "")
                    val sub = listOf(admin, country).filter { it.isNotBlank() }.joinToString(", ")
                    add(
                        CitySearchResult(
                            name = name,
                            adminOrCountry = sub,
                            latitude = obj.getDouble("latitude"),
                            longitude = obj.getDouble("longitude")
                        )
                    )
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveDeviceLocation(): Triple<String, Double, Double>? = withContext(Dispatchers.IO) {
        val lm = context.getSystemService(LocationManager::class.java) ?: return@withContext null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var bestLoc: Location? = null
        for (provider in providers) {
            val loc = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (bestLoc == null || loc.time > bestLoc.time)) {
                bestLoc = loc
            }
        }
        val loc = bestLoc ?: return@withContext null
        val city = runCatching {
            @Suppress("DEPRECATION")
            val addresses = Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
            val addr = addresses?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Current Location"
        Triple(city, loc.latitude, loc.longitude)
    }

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code: $text")
            }
            text
        } finally {
            conn.disconnect()
        }
    }

    companion object {
        private const val PREFS_NAME = "paper_weather_cache"
        private const val KEY_CITY = "weather_city"
        private const val KEY_LAT = "weather_lat"
        private const val KEY_LON = "weather_lon"
        private const val KEY_FAHRENHEIT = "weather_fahrenheit"
        private const val KEY_CACHED_JSON = "weather_cached_json"
        private const val KEY_CACHED_TIME = "weather_cached_time"
        private const val KEY_CACHED_FAHRENHEIT = "weather_cached_fahrenheit"
    }
}
