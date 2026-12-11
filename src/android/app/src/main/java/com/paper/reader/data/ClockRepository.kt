package com.paper.reader.data

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class PaperAlarm(
    val id: String,
    val hour24: Int,
    val minute: Int,
    val label: String,
    val daysLabel: String,
    val enabled: Boolean
)

data class WorldClockCity(
    val city: String,
    val zoneId: String
)

object ClockFormatHelper {

    fun formatTime12h(hour24: Int, minute: Int): Pair<String, String> {
        val h = hour24.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        val amPm = if (h >= 12) "PM" else "AM"
        val displayH = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d", displayH, m) to amPm
    }

    fun formatStopwatch(elapsedMs: Long): String {
        val safe = elapsedMs.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val minutes = totalSeconds / 60L
        val seconds = totalSeconds % 60L
        val centis = (safe % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val hours = safe / 3600
        val minutes = (safe % 3600) / 60
        val seconds = safe % 60
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Returns clockwise degrees from 12 o'clock for hour and minute hands.
     */
    fun computeHandAngles(hour24: Int, minute: Int, second: Int = 0): Pair<Float, Float> {
        val minuteAngle = (minute + second / 60f) * 6f
        val hourAngle = ((hour24 % 12) + minute / 60f) * 30f
        return hourAngle to minuteAngle
    }
}

class ClockRepository(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _alarms = MutableStateFlow(loadAlarms())
    val alarms: StateFlow<List<PaperAlarm>> = _alarms.asStateFlow()

    val worldCities: List<WorldClockCity> = listOf(
        WorldClockCity("London", "Europe/London"),
        WorldClockCity("New York", "America/New_York"),
        WorldClockCity("Dubai", "Asia/Dubai"),
        WorldClockCity("Tokyo", "Asia/Tokyo")
    )

    fun toggleAlarm(alarmId: String, enabled: Boolean) {
        _alarms.update { list ->
            list.map { if (it.id == alarmId) it.copy(enabled = enabled) else it }.also(::saveAlarms)
        }
    }

    fun addAlarm(hour24: Int, minute: Int, label: String, daysLabel: String = "Daily") {
        val alarm = PaperAlarm(
            id = UUID.randomUUID().toString(),
            hour24 = hour24.coerceIn(0, 23),
            minute = minute.coerceIn(0, 59),
            label = label.trim().ifBlank { "Paper Alarm" },
            daysLabel = daysLabel,
            enabled = true
        )
        _alarms.update { list ->
            (list + alarm).sortedWith(compareBy<PaperAlarm> { it.hour24 }.thenBy { it.minute }).also(::saveAlarms)
        }
    }

    fun deleteAlarm(alarmId: String) {
        _alarms.update { list ->
            list.filterNot { it.id == alarmId }.also(::saveAlarms)
        }
    }

    fun launchSystemSetAlarm(alarm: PaperAlarm): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, alarm.hour24)
            putExtra(AlarmClock.EXTRA_MINUTES, alarm.minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, alarm.label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchSystemSetTimer(seconds: Int, label: String): Boolean {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds.coerceAtLeast(1))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun loadAlarms(): List<PaperAlarm> {
        val raw = prefs.getString(KEY_ALARMS_JSON, null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                return buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            PaperAlarm(
                                id = o.getString("id"),
                                hour24 = o.getInt("hour24"),
                                minute = o.getInt("minute"),
                                label = o.optString("label", "Alarm"),
                                daysLabel = o.optString("daysLabel", "Daily"),
                                enabled = o.optBoolean("enabled", true)
                            )
                        )
                    }
                }
            }
        }
        return listOf(
            PaperAlarm("seed_alarm_1", 6, 30, "Morning reading", "Weekdays", true),
            PaperAlarm("seed_alarm_2", 7, 30, "Desk chime", "Daily", false),
            PaperAlarm("seed_alarm_3", 22, 0, "Wind down & Paper Mode", "Every night", true)
        ).also(::saveAlarms)
    }

    private fun saveAlarms(list: List<PaperAlarm>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("hour24", a.hour24)
                    put("minute", a.minute)
                    put("label", a.label)
                    put("daysLabel", a.daysLabel)
                    put("enabled", a.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_ALARMS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "paper_clock_prefs"
        private const val KEY_ALARMS_JSON = "alarms_json"
    }
}
