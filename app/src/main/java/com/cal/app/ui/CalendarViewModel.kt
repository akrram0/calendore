package com.cal.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cal.app.data.CalendarRepository
import com.cal.app.data.local.CalendarEntity
import com.cal.app.data.local.EventEntity
import com.cal.app.data.settings.DisplaySettings
import com.cal.app.data.settings.ThemeMode
import com.cal.app.data.settings.WeekStartDay
import com.cal.app.ui.components.CalendarMode
import com.cal.app.ui.components.MainTab
import com.cal.app.util.EventOccurrence
import com.cal.app.util.RecurrenceHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

data class MainUiState(
    val calendars: List<CalendarEntity> = emptyList(),
    val visibleEvents: List<EventEntity> = emptyList(),
    val allEvents: List<EventEntity> = emptyList(),
    val settings: DisplaySettings = DisplaySettings(),
    val selectedTab: MainTab = MainTab.CALENDAR,
    val calendarMode: CalendarMode = CalendarMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val isSyncing: Boolean = false,
    val accessToken: String? = null,
    val statusMessage: String? = null
)

private data class NavState(
    val selectedTab: MainTab = MainTab.CALENDAR,
    val calendarMode: CalendarMode = CalendarMode.MONTH,
    val selectedDate: LocalDate = LocalDate.now(),
    val visibleMonth: YearMonth = YearMonth.now(),
    val isSyncing: Boolean = false,
    val accessToken: String? = null,
    val statusMessage: String? = null
)

class CalendarViewModel(
    private val repository: CalendarRepository
) : ViewModel() {

    private val navState = MutableStateFlow(NavState())

    val uiState: StateFlow<MainUiState> = combine(
        repository.calendars,
        repository.visibleEvents,
        repository.allEvents,
        repository.displaySettings,
        navState
    ) { calendars, visibleEvents, allEvents, settings, nav ->
        MainUiState(
            calendars = calendars,
            visibleEvents = visibleEvents,
            allEvents = allEvents,
            settings = settings,
            selectedTab = nav.selectedTab,
            calendarMode = nav.calendarMode,
            selectedDate = nav.selectedDate,
            visibleMonth = nav.visibleMonth,
            isSyncing = nav.isSyncing,
            accessToken = nav.accessToken,
            statusMessage = nav.statusMessage
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeededIfEmpty()
        }
    }

    fun selectTab(tab: MainTab) {
        navState.update { it.copy(selectedTab = tab) }
    }

    fun setCalendarMode(mode: CalendarMode) {
        navState.update { it.copy(calendarMode = mode) }
    }

    fun selectDate(date: LocalDate) {
        navState.update {
            it.copy(
                selectedDate = date,
                visibleMonth = YearMonth.from(date)
            )
        }
    }

    fun changeMonth(deltaMonths: Long) {
        navState.update {
            val nextMonth = it.visibleMonth.plusMonths(deltaMonths)
            val clampedDay = it.selectedDate.dayOfMonth.coerceAtMost(nextMonth.lengthOfMonth())
            it.copy(
                visibleMonth = nextMonth,
                selectedDate = nextMonth.atDay(clampedDay)
            )
        }
    }

    fun jumpToToday() {
        val today = LocalDate.now()
        navState.update {
            it.copy(
                selectedDate = today,
                visibleMonth = YearMonth.from(today)
            )
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch { repository.setOnboardingCompleted(true) }
    }

    fun onGoogleTokenAcquired(token: String) {
        navState.update { it.copy(accessToken = token, isSyncing = true) }
        viewModelScope.launch {
            val result = repository.syncWithGoogle(token)
            repository.setOnboardingCompleted(true)
            navState.update { state ->
                state.copy(
                    isSyncing = false,
                    statusMessage = result.fold(
                        onSuccess = { count -> "Synced $count events from Google Calendar" },
                        onFailure = { err -> "Sync note: ${err.localizedMessage ?: "offline cache active"}" }
                    )
                )
            }
        }
    }

    fun showMessage(msg: String) {
        navState.update { it.copy(statusMessage = msg) }
    }

    fun clearMessage() {
        navState.update { it.copy(statusMessage = null) }
    }

    fun toggleCalendarVisibility(id: String, selected: Boolean) {
        viewModelScope.launch { repository.setCalendarVisibility(id, selected) }
    }

    fun createCalendar(name: String, colorHex: String) {
        if (name.isBlank()) return
        viewModelScope.launch { repository.createCalendar(name, colorHex) }
    }

    fun updateCalendar(calendar: CalendarEntity) {
        viewModelScope.launch { repository.updateCalendar(calendar) }
    }

    fun deleteCalendar(id: String) {
        viewModelScope.launch { repository.deleteCalendar(id) }
    }

    fun saveEvent(
        event: EventEntity,
        isNew: Boolean,
        addGoogleMeet: Boolean,
        onSaved: (EventEntity) -> Unit = {}
    ) {
        viewModelScope.launch {
            val saved = repository.saveEvent(
                event = event,
                isNew = isNew,
                addGoogleMeet = addGoogleMeet,
                accessToken = navState.value.accessToken
            )
            onSaved(saved)
        }
    }

    fun deleteEvent(event: EventEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteEvent(event, navState.value.accessToken)
            onDeleted()
        }
    }

    fun importIcs(content: String, name: String) {
        viewModelScope.launch {
            val count = repository.importIcs(content, name)
            repository.setOnboardingCompleted(true)
            navState.update {
                it.copy(
                    statusMessage = if (count > 0) "Imported $count events" else "No events found in .ics file"
                )
            }
        }
    }

    fun importDeviceCalendars() {
        viewModelScope.launch {
            val count = repository.importDeviceCalendars()
            repository.setOnboardingCompleted(true)
            navState.update {
                it.copy(
                    statusMessage = if (count > 0) "Imported $count device calendar events" else "No device events found"
                )
            }
        }
    }

    fun setWeekStartDay(day: WeekStartDay) {
        viewModelScope.launch { repository.setWeekStartDay(day) }
    }

    fun setShowHijriDates(show: Boolean) {
        viewModelScope.launch { repository.setShowHijriDates(show) }
    }

    fun setShowWeekNumbers(show: Boolean) {
        viewModelScope.launch { repository.setShowWeekNumbers(show) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun findConflicts(
        startMillis: Long,
        endMillis: Long,
        excludeEventId: String?
    ): List<EventOccurrence> {
        val zone = ZoneId.systemDefault()
        val dayStart = startMillis - 86_400_000L
        val dayEnd = endMillis + 86_400_000L
        val expanded = RecurrenceHelper.expandEvents(
            events = uiState.value.visibleEvents,
            rangeStartMillis = dayStart,
            rangeEndMillis = dayEnd,
            zoneId = zone
        )
        return RecurrenceHelper.findConflicts(expanded, startMillis, endMillis, excludeEventId)
    }

    class Factory(private val repository: CalendarRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return CalendarViewModel(repository) as T
        }
    }
}
