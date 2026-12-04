package com.cal.app.data

import android.content.Context
import com.cal.app.data.local.Attendee
import com.cal.app.data.local.CalendarDao
import com.cal.app.data.local.CalendarDatabase
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity
import com.cal.app.data.remote.GoogleCalendarApi
import com.cal.app.data.remote.GoogleCalendarMapper.toEntity
import com.cal.app.data.remote.GoogleCalendarMapper.toWriteRequest
import com.cal.app.data.settings.DisplaySettings
import com.cal.app.data.settings.DisplaySettingsRepository
import com.cal.app.data.settings.ThemeMode
import com.cal.app.data.settings.WeekStartDay
import com.cal.app.util.DeviceCalendarImporter
import com.cal.app.util.IcsImporter
import com.cal.app.util.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import retrofit2.HttpException
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

class CalendarRepository(
    private val context: Context,
    private val dao: CalendarDao,
    private val settingsRepo: DisplaySettingsRepository,
    private val api: GoogleCalendarApi
) {
    val calendars: Flow<List<CalendarEntity>> = dao.observeCalendars()
    val visibleEvents: Flow<List<EventEntity>> = dao.observeVisibleEvents()
    val allEvents: Flow<List<EventEntity>> = dao.observeAllEvents()
    val displaySettings: Flow<DisplaySettings> = settingsRepo.settings

    suspend fun ensureSeededIfEmpty() = withContext(Dispatchers.IO) {
        if (dao.getAllCalendars().isNotEmpty()) return@withContext
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)

        val seedCalendars = listOf(
            CalendarEntity(id = "work", summary = "Work", colorHex = "#4736D1", isSelected = true, isPrimary = true),
            CalendarEntity(id = "personal", summary = "Personal", colorHex = "#E04F33", isSelected = true),
            CalendarEntity(id = "family", summary = "Family", colorHex = "#5E8B00", isSelected = true),
            CalendarEntity(id = "birthdays", summary = "Birthdays", colorHex = "#D92D7A", isSelected = true),
            CalendarEntity(id = "holidays_ma", summary = "Holidays · Morocco", colorHex = "#2F80ED", isSelected = false, isReadOnly = true)
        )
        dao.upsertCalendars(seedCalendars)

        fun millis(dayOffset: Long, hour: Int, minute: Int): Long {
            return today.plusDays(dayOffset)
                .atTime(LocalTime.of(hour, minute))
                .atZone(zone)
                .toInstant()
                .toEpochMilli()
        }

        val sprintAttendees = listOf(
            Attendee("yassine@example.com", "Yassine", "accepted"),
            Attendee("salma@example.com", "Salma", "accepted"),
            Attendee("omar@example.com", "Omar", "accepted"),
            Attendee("hiba@example.com", "Hiba", "accepted"),
            Attendee("karim@example.com", "Karim", "accepted"),
            Attendee("nadia@example.com", "Nadia", "tentative"),
            Attendee("tarek@example.com", "Tarek", "needsAction")
        )

        val seedEvents = listOf(
            EventEntity(
                id = "seed_standup",
                calendarId = "work",
                title = "Stand-up",
                startEpochMillis = millis(0, 9, 30),
                endEpochMillis = millis(0, 10, 15),
                location = "Video call",
                meetingUrl = "https://meet.google.com/abc-defg-hij",
                rrule = "RRULE:FREQ=WEEKLY",
                alertMinutesBefore = 10
            ),
            EventEntity(
                id = "seed_lunch",
                calendarId = "personal",
                title = "Lunch with Yassine",
                startEpochMillis = millis(0, 12, 0),
                endEpochMillis = millis(0, 13, 0),
                location = "Café Clock",
                alertMinutesBefore = 15
            ),
            EventEntity(
                id = "seed_sprint",
                calendarId = "work",
                title = "Sprint review",
                startEpochMillis = millis(0, 14, 30),
                endEpochMillis = millis(0, 16, 0),
                location = "Video call",
                meetingUrl = "https://meet.google.com/sprint-review-demo",
                description = "Demo the PDF branding feature and collect feedback before the release.",
                alertMinutesBefore = 15,
                attendeesJson = GoogleCalendarApi.json.encodeToString(sprintAttendees)
            ),
            EventEntity(
                id = "seed_football",
                calendarId = "personal",
                title = "Five-a-side football",
                startEpochMillis = millis(0, 19, 0),
                endEpochMillis = millis(0, 20, 30),
                location = "Maarif pitch",
                rrule = "RRULE:FREQ=WEEKLY",
                alertMinutesBefore = 30
            ),
            EventEntity(
                id = "seed_family_lunch",
                calendarId = "family",
                title = "Family lunch",
                startEpochMillis = millis(1, 13, 0),
                endEpochMillis = millis(1, 15, 0),
                location = "Mama's house",
                alertMinutesBefore = 30
            ),
            EventEntity(
                id = "seed_long_run",
                calendarId = "personal",
                title = "Long run",
                startEpochMillis = millis(2, 7, 30),
                endEpochMillis = millis(2, 9, 0),
                location = "Corniche",
                alertMinutesBefore = 15
            ),
            EventEntity(
                id = "seed_plan_week",
                calendarId = "work",
                title = "Plan the week",
                startEpochMillis = millis(2, 21, 0),
                endEpochMillis = millis(2, 21, 45),
                location = "Reminder",
                alertMinutesBefore = 10
            ),
            EventEntity(
                id = "seed_client_demo",
                calendarId = "work",
                title = "Client demo",
                startEpochMillis = millis(3, 11, 0),
                endEpochMillis = millis(3, 12, 0),
                location = "Video call",
                meetingUrl = "https://meet.google.com/client-demo-call",
                alertMinutesBefore = 15
            ),
            EventEntity(
                id = "seed_birthday",
                calendarId = "birthdays",
                title = "Yassine's Birthday",
                startEpochMillis = today.plusDays(6).atStartOfDay(zone).toInstant().toEpochMilli(),
                endEpochMillis = today.plusDays(7).atStartOfDay(zone).toInstant().toEpochMilli(),
                isAllDay = true,
                rrule = "RRULE:FREQ=YEARLY",
                alertMinutesBefore = 60
            ),
            EventEntity(
                id = "seed_holiday_ma",
                calendarId = "holidays_ma",
                title = "Independence Manifesto Day",
                startEpochMillis = LocalDate.of(today.year, 1, 11).atStartOfDay(zone).toInstant().toEpochMilli(),
                endEpochMillis = LocalDate.of(today.year, 1, 12).atStartOfDay(zone).toInstant().toEpochMilli(),
                isAllDay = true,
                rrule = "RRULE:FREQ=YEARLY",
                alertMinutesBefore = null
            )
        )
        dao.upsertEvents(seedEvents)
    }

    suspend fun syncWithGoogle(accessToken: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val bearer = "Bearer $accessToken"
            val remoteCalendars = mutableListOf<CalendarEntity>()
            var calPage: String? = null
            var idx = 0
            do {
                val res = api.listCalendars(bearer, calPage)
                res.items.forEach { entry ->
                    remoteCalendars += entry.toEntity(idx++)
                }
                calPage = res.nextPageToken
            } while (calPage != null)

            if (remoteCalendars.isNotEmpty()) {
                val existingMap = dao.getAllCalendars().associateBy { it.id }
                val merged = remoteCalendars.map { remote ->
                    val existing = existingMap[remote.id]
                    remote.copy(
                        isSelected = existing?.isSelected ?: remote.isSelected,
                        syncToken = existing?.syncToken
                    )
                }
                dao.upsertCalendars(merged)
            }

            val timeMin = LocalDate.now().minusMonths(3)
                .atStartOfDay(ZoneId.systemDefault())
                .toOffsetDateTime()
                .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

            var syncedEventCount = 0
            for (cal in remoteCalendars) {
                syncedEventCount += syncCalendarEvents(bearer, cal, timeMin)
            }
            settingsRepo.setGoogleConnected(true)
            syncedEventCount
        }
    }

    private suspend fun syncCalendarEvents(
        bearer: String,
        cal: CalendarEntity,
        timeMin: String
    ): Int {
        var pageToken: String? = null
        var nextSyncToken: String? = cal.syncToken
        val fetched = mutableListOf<EventEntity>()

        try {
            do {
                val res = api.listEvents(
                    bearerToken = bearer,
                    calendarId = cal.id,
                    singleEvents = false,
                    timeMin = if (cal.syncToken == null) timeMin else null,
                    pageToken = pageToken,
                    syncToken = cal.syncToken
                )
                res.items.forEach { dto ->
                    if (dto.status == "cancelled") {
                        dao.deleteEventById(dto.id)
                    } else {
                        dto.toEntity(cal.id)?.let { fetched += it }
                    }
                }
                pageToken = res.nextPageToken
                if (res.nextSyncToken != null) nextSyncToken = res.nextSyncToken
            } while (pageToken != null)
        } catch (e: HttpException) {
            if (e.code() == 410 && cal.syncToken != null) {
                dao.upsertCalendar(cal.copy(syncToken = null))
                return syncCalendarEvents(bearer, cal.copy(syncToken = null), timeMin)
            }
            throw e
        }

        if (fetched.isNotEmpty()) dao.upsertEvents(fetched)
        if (nextSyncToken != cal.syncToken) {
            dao.upsertCalendar(cal.copy(syncToken = nextSyncToken))
        }
        return fetched.size
    }

    suspend fun getEventById(id: String): EventEntity? = withContext(Dispatchers.IO) {
        dao.getEventById(id)
    }

    suspend fun saveEvent(
        event: EventEntity,
        isNew: Boolean,
        addGoogleMeet: Boolean = false,
        accessToken: String? = null
    ): EventEntity = withContext(Dispatchers.IO) {
        var finalEvent = event.copy(
            id = if (event.id.isBlank()) "local_${UUID.randomUUID()}" else event.id,
            pendingSync = accessToken == null
        )

        val cal = dao.getCalendarById(finalEvent.calendarId)
        if (!accessToken.isNullOrBlank() && cal?.isRemote == true && !cal.isReadOnly) {
            val bearer = "Bearer $accessToken"
            val req = finalEvent.toWriteRequest(addGoogleMeet = addGoogleMeet)
            runCatching {
                val remote = if (isNew || finalEvent.id.startsWith("local_")) {
                    api.insertEvent(bearer, cal.id, body = req)
                } else {
                    api.patchEvent(bearer, cal.id, finalEvent.id, body = req)
                }
                remote.toEntity(cal.id)?.let { mapped ->
                    if (finalEvent.id != mapped.id) {
                        dao.deleteEventById(finalEvent.id)
                    }
                    finalEvent = mapped
                }
            }
        }

        dao.upsertEvent(finalEvent)
        ReminderScheduler.schedule(context, finalEvent)
        finalEvent
    }

    suspend fun deleteEvent(
        event: EventEntity,
        accessToken: String? = null
    ) = withContext(Dispatchers.IO) {
        ReminderScheduler.cancel(context, event.id)
        dao.deleteEventById(event.id)
        val cal = dao.getCalendarById(event.calendarId)
        if (!accessToken.isNullOrBlank() && cal?.isRemote == true && !event.id.startsWith("local_")) {
            runCatching {
                api.deleteEvent("Bearer $accessToken", cal.id, event.id)
            }
        }
    }

    suspend fun setCalendarVisibility(id: String, selected: Boolean) = withContext(Dispatchers.IO) {
        dao.setCalendarSelected(id, selected)
    }

    suspend fun createCalendar(summary: String, colorHex: String) = withContext(Dispatchers.IO) {
        val entity = CalendarEntity(
            id = "local_cal_${UUID.randomUUID()}",
            summary = summary.trim(),
            colorHex = colorHex,
            isSelected = true
        )
        dao.upsertCalendar(entity)
    }

    suspend fun updateCalendar(calendar: CalendarEntity) = withContext(Dispatchers.IO) {
        dao.upsertCalendar(calendar)
    }

    suspend fun deleteCalendar(id: String) = withContext(Dispatchers.IO) {
        dao.deleteEventsByCalendar(id)
        dao.deleteCalendar(id)
    }

    suspend fun importIcs(icsContent: String, calendarName: String): Int = withContext(Dispatchers.IO) {
        val calId = "ics_cal_${UUID.randomUUID()}"
        val events = IcsImporter.parseEvents(icsContent, calId)
        if (events.isEmpty()) return@withContext 0
        dao.upsertCalendar(
            CalendarEntity(
                id = calId,
                summary = calendarName.ifBlank { "Imported Calendar" },
                colorHex = "#2F80ED",
                isSelected = true
            )
        )
        dao.upsertEvents(events)
        events.size
    }

    suspend fun importDeviceCalendars(): Int = withContext(Dispatchers.IO) {
        val (cals, events) = DeviceCalendarImporter.importFromDeviceProvider(context)
        if (cals.isEmpty()) return@withContext 0
        dao.upsertCalendars(cals)
        dao.upsertEvents(events)
        events.size
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = settingsRepo.setOnboardingCompleted(completed)
    suspend fun setWeekStartDay(day: WeekStartDay) = settingsRepo.setWeekStartDay(day)
    suspend fun setShowHijriDates(show: Boolean) = settingsRepo.setShowHijriDates(show)
    suspend fun setShowWeekNumbers(show: Boolean) = settingsRepo.setShowWeekNumbers(show)
    suspend fun setThemeMode(mode: ThemeMode) = settingsRepo.setThemeMode(mode)

    companion object {
        fun create(context: Context): CalendarRepository {
            val db = CalendarDatabase.getInstance(context)
            return CalendarRepository(
                context = context.applicationContext,
                dao = db.calendarDao(),
                settingsRepo = DisplaySettingsRepository(context.applicationContext),
                api = GoogleCalendarApi.create()
            )
        }
    }
}
