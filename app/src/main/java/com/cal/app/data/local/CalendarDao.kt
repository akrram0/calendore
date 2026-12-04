package com.cal.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarDao {
    @Query("SELECT * FROM calendars ORDER BY isPrimary DESC, summary ASC")
    fun observeCalendars(): Flow<List<CalendarEntity>>

    @Query("SELECT * FROM calendars")
    suspend fun getAllCalendars(): List<CalendarEntity>

    @Query("SELECT * FROM calendars WHERE id = :id")
    suspend fun getCalendarById(id: String): CalendarEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendar(calendar: CalendarEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCalendars(calendars: List<CalendarEntity>)

    @Query("UPDATE calendars SET isSelected = :isSelected WHERE id = :id")
    suspend fun setCalendarSelected(id: String, isSelected: Boolean)

    @Query("DELETE FROM calendars WHERE id = :id")
    suspend fun deleteCalendar(id: String)

    @Query("DELETE FROM calendars WHERE isRemote = 1")
    suspend fun deleteRemoteCalendars()

    @Query(
        """
        SELECT e.* FROM events e
        INNER JOIN calendars c ON e.calendarId = c.id
        WHERE c.isSelected = 1
        ORDER BY e.startEpochMillis ASC
        """
    )
    fun observeVisibleEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY startEpochMillis ASC")
    fun observeAllEvents(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getEventById(id: String): EventEntity?

    @Query("SELECT * FROM events WHERE calendarId = :calendarId")
    suspend fun getEventsForCalendar(calendarId: String): List<EventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvent(event: EventEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEvents(events: List<EventEntity>)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEventById(id: String)

    @Query("DELETE FROM events WHERE calendarId = :calendarId")
    suspend fun deleteEventsByCalendar(calendarId: String)

    @Query("SELECT COUNT(*) FROM events")
    suspend fun countEvents(): Int
}
