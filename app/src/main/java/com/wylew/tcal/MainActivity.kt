package com.wylew.tcal

import android.Manifest
import android.content.ContentUris
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.CalendarContract
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.glance.appwidget.updateAll
import com.wylew.tcal.data.CalendarEvent
import com.wylew.tcal.data.CalendarSource
import com.wylew.tcal.ui.CalendarViewModel
import com.wylew.tcal.ui.TCalTheme
import com.wylew.tcal.ui.TuiTheme
import com.wylew.tcal.widget.TCalWidget
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.*

class MainActivity : ComponentActivity() {
    private val viewModel: CalendarViewModel by viewModels()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            viewModel.loadEvents()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val currentTheme by viewModel.theme.collectAsState()
            val selectedEvent by viewModel.selectedEvent.collectAsState()
            val sources by viewModel.calendarSources.collectAsState()
            var showFilter by remember { mutableStateOf(false) }
            var showSearch by remember { mutableStateOf(false) }
            
            LaunchedEffect(currentTheme) {
                updateWidgets()
            }

            TCalTheme(theme = currentTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        CalendarApp(
                            viewModel = viewModel,
                            onFilterClick = { showFilter = true },
                            onSearchClick = { showSearch = true },
                            onNewEntry = { createNewEvent() }
                        )
                        
                        selectedEvent?.let { event ->
                            EventDetailDialog(
                                event = event,
                                onDismiss = { viewModel.selectEvent(null) },
                                onEdit = { editEvent(it) },
                                onDelete = { deleteEvent(it) },
                                onView = { viewEvent(it) }
                            )
                        }

                        if (showFilter) {
                            SourceFilterDialog(
                                sources = sources,
                                onToggle = viewModel::toggleCalendarSource,
                                onDismiss = { showFilter = false }
                            )
                        }

                        if (showSearch) {
                            SearchDialog(
                                viewModel = viewModel,
                                onDismiss = { 
                                    showSearch = false
                                    viewModel.setSearchQuery("") 
                                }
                            )
                        }
                    }
                }
            }
        }

        checkPermissions()
    }

    private fun checkPermissions() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
        }
    }

    override fun onResume() {
        super.onResume()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED) {
            viewModel.loadEvents()
        }
    }
    
    private fun updateWidgets() {
        MainScope().launch {
            TCalWidget().updateAll(applicationContext)
        }
    }

    private fun viewEvent(event: CalendarEvent) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)
        val intent = Intent(Intent.ACTION_VIEW).setData(uri)
        startActivity(intent)
    }

    private fun editEvent(event: CalendarEvent) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)
        val intent = Intent(Intent.ACTION_EDIT).setData(uri)
        startActivity(intent)
    }

    private fun deleteEvent(event: CalendarEvent) {
        val uri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.id)
        contentResolver.delete(uri, null, null)
        viewModel.selectEvent(null)
    }

    private fun createNewEvent() {
        val intent = Intent(Intent.ACTION_INSERT)
            .setData(CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, System.currentTimeMillis())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, System.currentTimeMillis() + 3600000)
        startActivity(intent)
    }
}

@Composable
fun CalendarApp(
    viewModel: CalendarViewModel,
    onFilterClick: () -> Unit,
    onSearchClick: () -> Unit,
    onNewEntry: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val events by viewModel.events.collectAsState()
    val viewMode by viewModel.viewMode.collectAsState()
    val currentTheme by viewModel.theme.collectAsState()
    val indicators by viewModel.monthIndicators.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(12.dp)
    ) {
        Header(
            selectedDate = selectedDate,
            currentMode = viewMode,
            onModeChange = viewModel::setViewMode,
            currentTheme = currentTheme,
            onThemeChange = viewModel::setTheme,
            onTodayClick = { viewModel.selectDate(LocalDate.now()) },
            onFilterClick = onFilterClick,
            onSearchClick = onSearchClick
        )
        
        Spacer(modifier = Modifier.height(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (viewMode != CalendarViewModel.ViewMode.AGENDA) {
                Box(modifier = Modifier.wrapContentHeight()) {
                    when (viewMode) {
                        CalendarViewModel.ViewMode.MONTH -> MonthView(selectedDate, indicators, viewModel::selectDate)
                        CalendarViewModel.ViewMode.WEEK -> WeekView(selectedDate, viewModel::selectDate)
                        CalendarViewModel.ViewMode.DAY -> DayView(selectedDate, viewModel::selectDate)
                        else -> {}
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "--- AGENDA_STREAM [${selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE)}] ---",
                        color = MaterialTheme.colorScheme.secondary,
                        style = MaterialTheme.typography.labelSmall
                    )
                    ActionButton("NEW_ENTRY", color = MaterialTheme.colorScheme.tertiary) { onNewEntry() }
                }
                
                Spacer(modifier = Modifier.height(8.dp))
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "--- CONTINUOUS_SYSTEM_LOG ---",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelSmall
                    )
                    ActionButton("NEW_ENTRY", color = MaterialTheme.colorScheme.tertiary) { onNewEntry() }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Box(modifier = Modifier.weight(1f)) {
                AgendaList(events, onEventClick = viewModel::selectEvent)
            }
        }
    }
}

@Composable
fun Header(
    selectedDate: LocalDate, 
    currentMode: CalendarViewModel.ViewMode, 
    onModeChange: (CalendarViewModel.ViewMode) -> Unit,
    currentTheme: TuiTheme,
    onThemeChange: (TuiTheme) -> Unit,
    onTodayClick: () -> Unit,
    onFilterClick: () -> Unit,
    onSearchClick: () -> Unit
) {
    Column(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.outline).padding(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "SYSTEM_STATUS: OK",
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelSmall
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search",
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.size(18.dp).clickable { onSearchClick() }
                )
                Text(
                    text = "[ SOURCES ]",
                    color = MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clickable { onFilterClick() }
                )
                Text(
                    text = "[ TODAY ]",
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.clickable { onTodayClick() }
                )
            }
        }
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy")).uppercase(),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleLarge,
            fontSize = 18.sp
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val modes = listOf(
                Triple("MONTH", CalendarViewModel.ViewMode.MONTH, MaterialTheme.colorScheme.primary),
                Triple("WEEK", CalendarViewModel.ViewMode.WEEK, MaterialTheme.colorScheme.secondary),
                Triple("DAY", CalendarViewModel.ViewMode.DAY, MaterialTheme.colorScheme.tertiary),
                Triple("LOG", CalendarViewModel.ViewMode.AGENDA, MaterialTheme.colorScheme.onSurfaceVariant)
            )
            modes.forEach { (label, mode, color) ->
                ViewModeButton(label, currentMode == mode, color) { onModeChange(mode) }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(text = "PALETTE: ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TuiTheme.values().forEach { theme ->
                    ThemeButton(theme.name, currentTheme == theme) { onThemeChange(theme) }
                }
            }
        }
    }
}

@Composable
fun SearchDialog(
    viewModel: CalendarViewModel,
    onDismiss: () -> Unit
) {
    val searchQuery by viewModel.searchQuery.collectAsState()
    val searchResults by viewModel.searchResults.collectAsState()

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp)) {
            Column {
                Text(text = "--- DATABASE_QUERY_INTERFACE ---", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(12.dp))
                
                Box(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.tertiary).padding(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "QUERY> ", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = viewModel::setSearchQuery,
                            textStyle = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                Box(modifier = Modifier.weight(1f)) {
                    AgendaList(searchResults) {
                        viewModel.selectEvent(it)
                        onDismiss()
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                ActionButton("TERMINATE_SESSION", Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.outline) { onDismiss() }
            }
        }
    }
}

@Composable
fun SourceFilterDialog(
    sources: List<CalendarSource>,
    onToggle: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(modifier = Modifier.fillMaxWidth(0.8f).background(MaterialTheme.colorScheme.background).border(1.dp, MaterialTheme.colorScheme.secondary).padding(16.dp)) {
            Column {
                Text(text = "--- CALENDAR_SOURCES ---", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(12.dp))
                LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                    items(sources) { source ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { onToggle(source.id) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (source.visible) "[X]" else "[ ]",
                                color = if (source.visible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                style = MaterialTheme.typography.labelSmall
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = source.name.uppercase(),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                ActionButton("CLOSE", Modifier.fillMaxWidth(), color = MaterialTheme.colorScheme.outline) { onDismiss() }
            }
        }
    }
}

@Composable
fun ViewModeButton(label: String, isSelected: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .border(1.dp, color, RectangleShape)
            .background(if (isSelected) color else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        val textColor = if (isSelected) MaterialTheme.colorScheme.background else color
        Text(
            text = if (isSelected) ">$label" else " $label",
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}

@Composable
fun ThemeButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    val color = if (isSelected) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    Text(
        text = if (isSelected) "[$label]" else " $label ",
        color = color,
        style = MaterialTheme.typography.labelSmall,
        fontSize = 9.sp,
        modifier = Modifier.clickable { onClick() }
    )
}

@Composable
fun MonthView(selectedDate: LocalDate, indicators: Map<LocalDate, List<Int>>, onDateSelected: (LocalDate) -> Unit) {
    val yearMonth = YearMonth.from(selectedDate)
    val daysInMonth = yearMonth.lengthOfMonth()
    val firstOfMonth = yearMonth.atDay(1)
    val dayOfWeekOffset = (firstOfMonth.dayOfWeek.value % 7)

    Column(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.primary).padding(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))) {
            listOf("SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT").forEach { day ->
                Text(
                    text = day,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp
                )
            }
        }
        
        val totalCells = ((daysInMonth + dayOfWeekOffset + 6) / 7) * 7
        for (row in 0 until (totalCells / 7)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                for (col in 0 until 7) {
                    val dayIndex = row * 7 + col - dayOfWeekOffset + 1
                    if (dayIndex in 1..daysInMonth) {
                        val date = yearMonth.atDay(dayIndex)
                        val isSelected = date == selectedDate
                        val isToday = date == LocalDate.now()
                        val dayIndicators = indicators[date] ?: emptyList()
                        val hasEvents = dayIndicators.isNotEmpty()
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.2f)
                                .border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.1f))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable { onDateSelected(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = dayIndex.toString(),
                                    color = if (isSelected) MaterialTheme.colorScheme.background else if (isToday) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (hasEvents) {
                                    Row(
                                        modifier = Modifier.padding(top = 2.dp),
                                        horizontalArrangement = Arrangement.spacedBy(1.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        dayIndicators.take(3).forEach { colorInt ->
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .background(Color(colorInt), CircleShape)
                                            )
                                        }
                                        if (dayIndicators.size > 3) {
                                            Text(
                                                text = "+",
                                                color = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.tertiary,
                                                fontSize = 6.sp,
                                                lineHeight = 6.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1.2f))
                    }
                }
            }
        }
    }
}

@Composable
fun WeekView(selectedDate: LocalDate, onDateSelected: (LocalDate) -> Unit) {
    val startOfWeek = selectedDate.minusDays(selectedDate.dayOfWeek.value % 7L)
    Column(modifier = Modifier.border(1.dp, MaterialTheme.colorScheme.secondary)) {
        for (i in 0 until 7) {
            val date = startOfWeek.plusDays(i.toLong())
            val isSelected = date == selectedDate
            val isToday = date == LocalDate.now()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .border(0.5.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f))
                    .background(
                        when {
                            isSelected -> MaterialTheme.colorScheme.secondary
                            isToday -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.1f)
                            else -> Color.Transparent
                        }
                    )
                    .clickable { onDateSelected(date) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).uppercase(),
                    modifier = Modifier.width(60.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = date.dayOfMonth.toString().padStart(2, '0'),
                    color = if (isSelected) MaterialTheme.colorScheme.background else if (isToday) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                    style = MaterialTheme.typography.bodyLarge
                )
                if (isToday) {
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = "<< CURRENT_TIMESTAMP",
                        color = if (isSelected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.tertiary,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 8.sp
                    )
                }
            }
        }
    }
}

@Composable
fun DayView(selectedDate: LocalDate, onDateSelected: (LocalDate) -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().height(160.dp).border(1.dp, MaterialTheme.colorScheme.tertiary).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "[ PREV ]",
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.clickable { onDateSelected(selectedDate.minusDays(1)) },
                style = MaterialTheme.typography.labelSmall
            )
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = selectedDate.format(DateTimeFormatter.ofPattern("dd")).uppercase(),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleLarge,
                fontSize = 56.sp
            )
            Spacer(modifier = Modifier.width(24.dp))
            Text(
                text = "[ NEXT ]",
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.clickable { onDateSelected(selectedDate.plusDays(1)) },
                style = MaterialTheme.typography.labelSmall
            )
        }
        Text(
            text = selectedDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.US).uppercase(),
            color = MaterialTheme.colorScheme.tertiary,
            style = MaterialTheme.typography.titleLarge
        )
    }
}

@Composable
fun AgendaList(events: List<CalendarEvent>, onEventClick: (CalendarEvent) -> Unit) {
    if (events.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)), contentAlignment = Alignment.Center) {
            Text(
                text = "> NO_RECORDS_IN_MEMORY",
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(events) { event ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline)
                        .clickable { onEventClick(event) }
                        .padding(8.dp)
                        .background(MaterialTheme.colorScheme.surface)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = ">> ${event.title.uppercase()}",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (!event.calendarName.isNullOrEmpty()) {
                            Box(modifier = Modifier.background(MaterialTheme.colorScheme.outline).padding(horizontal = 4.dp)) {
                                Text(
                                    text = event.calendarName.uppercase(),
                                    color = MaterialTheme.colorScheme.background,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (event.allDay) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "[ INF_LOOP ]",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row {
                        Text(
                            text = "  START: ",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = event.start.format(DateTimeFormatter.ofPattern("hh:mm a")),
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = "END: ",
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.labelSmall
                        )
                        Text(
                            text = event.end.format(DateTimeFormatter.ofPattern("hh:mm a")),
                            color = MaterialTheme.colorScheme.tertiary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    if (!event.description.isNullOrBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Text(
                            text = "  DATA_DUMP: ${event.description}",
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 10.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        }
    }
}

@Composable
fun EventDetailDialog(
    event: CalendarEvent,
    onDismiss: () -> Unit,
    onEdit: (CalendarEvent) -> Unit,
    onDelete: (CalendarEvent) -> Unit,
    onView: (CalendarEvent) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .background(MaterialTheme.colorScheme.background)
                .border(2.dp, MaterialTheme.colorScheme.primary)
                .padding(16.dp)
        ) {
            Column {
                Text(
                    text = "--- EVENT_DETAIL_READOUT ---",
                    color = MaterialTheme.colorScheme.outline,
                    style = MaterialTheme.typography.labelSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = event.title.uppercase(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleLarge,
                    lineHeight = 28.sp
                )
                
                Spacer(modifier = Modifier.height(12.dp))
                
                DetailRow("START", event.start.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy, hh:mm a")), MaterialTheme.colorScheme.primary)
                DetailRow("END", event.end.format(DateTimeFormatter.ofPattern("EEEE, dd MMMM yyyy, hh:mm a")), MaterialTheme.colorScheme.primary)
                DetailRow("CALENDAR", event.calendarName ?: "SYSTEM_DEFAULT", MaterialTheme.colorScheme.secondary)
                
                if (!event.description.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "DESCRIPTION_LOG:", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                    Box(modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)).padding(8.dp)) {
                        Text(
                            text = event.description,
                            color = MaterialTheme.colorScheme.onBackground,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("VIEW", Modifier.weight(1f)) { onView(event) }
                    ActionButton("EDIT", Modifier.weight(1f)) { onEdit(event) }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ActionButton("DELETE", Modifier.weight(1f), color = MaterialTheme.colorScheme.error) { onDelete(event) }
                    ActionButton("CLOSE", Modifier.weight(1f), color = MaterialTheme.colorScheme.outline) { onDismiss() }
                }
            }
        }
    }
}

@Composable
fun DetailRow(label: String, value: String, color: Color) {
    Row(modifier = Modifier.padding(vertical = 2.dp)) {
        Text(text = "$label: ", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        Text(text = value, color = MaterialTheme.colorScheme.onBackground, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
fun ActionButton(label: String, modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.primary, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .border(1.dp, color, RectangleShape)
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "[$label]", color = color, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
    }
}
