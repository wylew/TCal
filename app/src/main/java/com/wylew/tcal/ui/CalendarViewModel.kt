package com.wylew.tcal.ui

import android.app.Application
import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wylew.tcal.data.CalendarDataSource
import com.wylew.tcal.data.CalendarEvent
import com.wylew.tcal.data.CalendarSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId

class CalendarViewModel(application: Application) : AndroidViewModel(application) {
    private val dataSource = CalendarDataSource(application)
    private val prefs = application.getSharedPreferences("tcal_prefs", Context.MODE_PRIVATE)

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate: StateFlow<LocalDate> = _selectedDate

    private val _events = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val events: StateFlow<List<CalendarEvent>> = _events

    private val _viewMode = MutableStateFlow(ViewMode.MONTH)
    val viewMode: StateFlow<ViewMode> = _viewMode

    private val _theme = MutableStateFlow(
        TuiTheme.valueOf(prefs.getString("selected_theme", TuiTheme.CATPPUCCIN.name) ?: TuiTheme.CATPPUCCIN.name)
    )
    val theme: StateFlow<TuiTheme> = _theme

    private val _selectedEvent = MutableStateFlow<CalendarEvent?>(null)
    val selectedEvent: StateFlow<CalendarEvent?> = _selectedEvent

    private val _calendarSources = MutableStateFlow<List<CalendarSource>>(emptyList())
    val calendarSources: StateFlow<List<CalendarSource>> = _calendarSources

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery

    private val _searchResults = MutableStateFlow<List<CalendarEvent>>(emptyList())
    val searchResults: StateFlow<List<CalendarEvent>> = _searchResults

    private val _monthIndicators = MutableStateFlow<Map<LocalDate, List<Int>>>(emptyMap())
    val monthIndicators: StateFlow<Map<LocalDate, List<Int>>> = _monthIndicators

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            loadEvents()
            loadMonthIndicators(_selectedDate.value)
        }
    }

    init {
        application.contentResolver.registerContentObserver(
            CalendarContract.Events.CONTENT_URI,
            true,
            observer
        )
        loadCalendarSources()
        loadEvents()
        loadMonthIndicators(LocalDate.now())
    }

    override fun onCleared() {
        super.onCleared()
        getApplication<Application>().contentResolver.unregisterContentObserver(observer)
    }

    fun selectDate(date: LocalDate) {
        val oldDate = _selectedDate.value
        _selectedDate.value = date
        loadEvents()
        if (oldDate.month != date.month || oldDate.year != date.year) {
            loadMonthIndicators(date)
        }
    }

    fun setViewMode(mode: ViewMode) {
        _viewMode.value = mode
        if (mode == ViewMode.AGENDA) {
            loadSchedule()
        }
    }

    fun setTheme(theme: TuiTheme) {
        _theme.value = theme
        prefs.edit().putString("selected_theme", theme.name).apply()
    }

    fun selectEvent(event: CalendarEvent?) {
        _selectedEvent.value = event
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.length >= 2) {
            performSearch(query)
        } else {
            _searchResults.value = emptyList()
        }
    }

    fun toggleCalendarSource(sourceId: Long) {
        _calendarSources.value = _calendarSources.value.map {
            if (it.id == sourceId) it.copy(visible = !it.visible) else it
        }
        loadEvents()
        loadMonthIndicators(_selectedDate.value)
    }

    private fun loadCalendarSources() {
        viewModelScope.launch {
            _calendarSources.value = dataSource.getCalendars()
            loadMonthIndicators(_selectedDate.value)
        }
    }

    fun loadEvents() {
        viewModelScope.launch {
            val visibleIds = _calendarSources.value.filter { it.visible }.map { it.id }
            val date = _selectedDate.value.atStartOfDay()
            _events.value = dataSource.getEventsForDate(date, if (visibleIds.isEmpty()) null else visibleIds)
        }
    }

    private fun loadMonthIndicators(date: LocalDate) {
        viewModelScope.launch {
            val yearMonth = YearMonth.from(date)
            val start = yearMonth.atDay(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val end = yearMonth.atEndOfMonth().atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            
            val sources = _calendarSources.value
            val visibleIds = sources.filter { it.visible }.map { it.id }
            val monthEvents = dataSource.getEventsForRange(start, end, if (visibleIds.isEmpty()) null else visibleIds)
            
            val calendarColorMap = sources.associate { it.id to it.color }
            
            _monthIndicators.value = monthEvents.groupBy { it.start.toLocalDate() }
                .mapValues { entry -> 
                    entry.value.mapNotNull { event -> 
                        calendarColorMap[event.calendarId] 
                    }.distinct() 
                }
        }
    }

    private fun performSearch(query: String) {
        viewModelScope.launch {
            val visibleIds = _calendarSources.value.filter { it.visible }.map { it.id }
            _searchResults.value = dataSource.searchEvents(query, if (visibleIds.isEmpty()) null else visibleIds)
        }
    }

    private fun loadSchedule() {
        viewModelScope.launch {
            val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val end = LocalDate.now().plusMonths(3).atTime(23, 59, 59).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val visibleIds = _calendarSources.value.filter { it.visible }.map { it.id }
            _events.value = dataSource.getEventsForRange(start, end, if (visibleIds.isEmpty()) null else visibleIds)
        }
    }

    enum class ViewMode {
        MONTH, WEEK, DAY, AGENDA
    }
}
