package com.paper.reader.data

import android.annotation.SuppressLint
import android.content.Context
import android.provider.CalendarContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PaperCalendarEvent(
    val id: String,
    val title: String,
    val location: String,
    val dateIso: String, // yyyy-MM-dd
    val timeLabel: String, // e.g. "11:30 AM"
    val sortMinutes: Int = 540,
    val isDeviceSynced: Boolean = false
)

data class CalendarDayCell(
    val year: Int,
    val monthZeroBased: Int,
    val dayOfMonth: Int,
    val dateIso: String,
    val inCurrentMonth: Boolean
)

object CalendarGridHelper {
    fun toIso(year: Int, monthZeroBased: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, monthZeroBased + 1, day)

    fun todayIso(now: Date = Date()): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now)

    /**
     * Generates a 7-column Monday-first month grid with leading/trailing days filled in.
     */
    fun buildMonthGrid(year: Int, monthZeroBased: Int): List<CalendarDayCell> {
        val cal = Calendar.getInstance(Locale.US).apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2 .. Sat=7
        val mondayOffset = (firstDayOfWeek + 5) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val totalCells = ((mondayOffset + daysInMonth + 6) / 7) * 7

        val cursor = (cal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -mondayOffset)
        }

        return buildList(totalCells) {
            repeat(totalCells) {
                val y = cursor.get(Calendar.YEAR)
                val m = cursor.get(Calendar.MONTH)
                val d = cursor.get(Calendar.DAY_OF_MONTH)
                add(
                    CalendarDayCell(
                        year = y,
                        monthZeroBased = m,
                        dayOfMonth = d,
                        dateIso = toIso(y, m, d),
                        inCurrentMonth = (y == year && m == monthZeroBased)
                    )
                )
                cursor.add(Calendar.DAY_OF_MONTH, 1)
            }
        }
    }

    fun formatMonthName(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM", Locale.getDefault()).format(cal.time)
    }

    fun formatSelectedDateHeading(dateIso: String): String {
        val parsed = runCatching {
            SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(dateIso)
        }.getOrNull() ?: Date()
        return SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(parsed)
    }

    fun parseTimeMinutes(timeLabel: String): Int {
        val clean = timeLabel.trim().uppercase(Locale.US)
        val match = Regex("""(\d{1,2}):(\d{2})\s*(AM|PM)?""").find(clean) ?: return 540
        var hour = match.groupValues[1].toIntOrNull() ?: 9
        val min = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3]
        if (amPm == "PM" && hour < 12) hour += 12
        if (amPm == "AM" && hour == 12) hour = 0
        return hour * 60 + min
    }
}

class CalendarRepository(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _localEvents = MutableStateFlow(loadLocalEvents())
    private val _deviceEvents = MutableStateFlow<List<PaperCalendarEvent>>(emptyList())

    val events: StateFlow<List<PaperCalendarEvent>>
        get() = _mergedEvents
    private val _mergedEvents = MutableStateFlow(mergeEvents(_localEvents.value, _deviceEvents.value))

    fun addEvent(title: String, location: String, dateIso: String, timeLabel: String) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        val cleanTime = timeLabel.trim().ifBlank { "9:00 AM" }
        val event = PaperCalendarEvent(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            location = location.trim().ifBlank { "Paper Calendar" },
            dateIso = dateIso,
            timeLabel = cleanTime,
            sortMinutes = CalendarGridHelper.parseTimeMinutes(cleanTime),
            isDeviceSynced = false
        )
        _localEvents.update { current ->
            val next = current + event
            saveLocalEvents(next)
            next
        }
        refreshMerged()
    }

    fun deleteEvent(eventId: String) {
        _localEvents.update { current ->
            val next = current.filterNot { it.id == eventId }
            saveLocalEvents(next)
            next
        }
        refreshMerged()
    }

    @SuppressLint("MissingPermission")
    fun syncDeviceCalendar(): Int {
        val results = mutableListOf<PaperCalendarEvent>()
        val nowMs = System.currentTimeMillis()
        val windowStart = nowMs - 14L * 86_400_000L
        val windowEnd = nowMs + 60L * 86_400_000L

        runCatching {
            val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
                .appendPath(windowStart.toString())
                .appendPath(windowEnd.toString())
                .build()
            val projection = arrayOf(
                CalendarContract.Instances.EVENT_ID,
                CalendarContract.Instances.TITLE,
                CalendarContract.Instances.EVENT_LOCATION,
                CalendarContract.Instances.BEGIN,
                CalendarContract.Instances.ALL_DAY
            )
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC"
            )?.use { cursor ->
                val idxId = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                val idxTitle = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                val idxLoc = cursor.getColumnIndex(CalendarContract.Instances.EVENT_LOCATION)
                val idxBegin = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                val idxAllDay = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)

                val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
                val cal = Calendar.getInstance()

                while (cursor.moveToNext() && results.size < 80) {
                    val title = if (idxTitle >= 0) cursor.getString(idxTitle) else null
                    if (title.isNullOrBlank()) continue
                    val beginMs = if (idxBegin >= 0) cursor.getLong(idxBegin) else continue
                    val allDay = idxAllDay >= 0 && cursor.getInt(idxAllDay) == 1
                    val loc = (if (idxLoc >= 0) cursor.getString(idxLoc) else null).orEmpty()
                    val eventId = if (idxId >= 0) cursor.getLong(idxId) else results.size.toLong()

                    val d = Date(beginMs)
                    cal.time = d
                    val minutes = if (allDay) 0 else cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
                    results.add(
                        PaperCalendarEvent(
                            id = "sys_${eventId}_$beginMs",
                            title = title,
                            location = loc.ifBlank { "Phone Calendar" },
                            dateIso = isoFmt.format(d),
                            timeLabel = if (allDay) "All day" else timeFmt.format(d),
                            sortMinutes = minutes,
                            isDeviceSynced = true
                        )
                    )
                }
            }
        }
        _deviceEvents.value = results
        refreshMerged()
        return results.size
    }

    fun nextUpcomingEvent(now: Date = Date()): PaperCalendarEvent? {
        val today = CalendarGridHelper.todayIso(now)
        val cal = Calendar.getInstance().apply { time = now }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return _mergedEvents.value
            .filter { it.dateIso > today || (it.dateIso == today && it.sortMinutes >= nowMinutes - 60) }
            .minWithOrNull(compareBy<PaperCalendarEvent> { it.dateIso }.thenBy { it.sortMinutes })
    }

    private fun refreshMerged() {
        _mergedEvents.value = mergeEvents(_localEvents.value, _deviceEvents.value)
    }

    private fun mergeEvents(
        local: List<PaperCalendarEvent>,
        device: List<PaperCalendarEvent>
    ): List<PaperCalendarEvent> {
        return (local + device)
            .sortedWith(compareBy<PaperCalendarEvent> { it.dateIso }.thenBy { it.sortMinutes })
    }

    private fun loadLocalEvents(): List<PaperCalendarEvent> {
        val raw = prefs.getString(KEY_EVENTS_JSON, null)
        if (raw != null) {
            runCatching {
                val arr = JSONArray(raw)
                return buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.getJSONObject(i)
                        add(
                            PaperCalendarEvent(
                                id = o.getString("id"),
                                title = o.getString("title"),
                                location = o.optString("location", ""),
                                dateIso = o.getString("dateIso"),
                                timeLabel = o.optString("timeLabel", "9:00 AM"),
                                sortMinutes = o.optInt("sortMinutes", 540),
                                isDeviceSynced = false
                            )
                        )
                    }
                }
            }
        }
        return seedDefaultEvents().also { saveLocalEvents(it) }
    }

    private fun saveLocalEvents(events: List<PaperCalendarEvent>) {
        val arr = JSONArray()
        events.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("title", e.title)
                    put("location", e.location)
                    put("dateIso", e.dateIso)
                    put("timeLabel", e.timeLabel)
                    put("sortMinutes", e.sortMinutes)
                }
            )
        }
        prefs.edit().putString(KEY_EVENTS_JSON, arr.toString()).apply()
    }

    private fun seedDefaultEvents(): List<PaperCalendarEvent> {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        val today = isoFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_MONTH, 2)
        val inTwoDays = isoFmt.format(cal.time)
        cal.add(Calendar.DAY_OF_MONTH, 3)
        val inFiveDays = isoFmt.format(cal.time)

        return listOf(
            PaperCalendarEvent(
                id = "seed_cal_1",
                title = "Library return",
                location = "Main branch",
                dateIso = today,
                timeLabel = "11:30 AM",
                sortMinutes = 11 * 60 + 30
            ),
            PaperCalendarEvent(
                id = "seed_cal_2",
                title = "Book club",
                location = "Reading room",
                dateIso = today,
                timeLabel = "5:30 PM",
                sortMinutes = 17 * 60 + 30
            ),
            PaperCalendarEvent(
                id = "seed_cal_3",
                title = "Quiet coffee & reading",
                location = "Corner café",
                dateIso = inTwoDays,
                timeLabel = "9:00 AM",
                sortMinutes = 9 * 60
            ),
            PaperCalendarEvent(
                id = "seed_cal_4",
                title = "Weekly review",
                location = "Desk",
                dateIso = inFiveDays,
                timeLabel = "4:00 PM",
                sortMinutes = 16 * 60
            )
        )
    }

    companion object {
        private const val PREFS_NAME = "paper_calendar_prefs"
        private const val KEY_EVENTS_JSON = "calendar_events_json"
    }
}
