package com.wylew.tcal.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.*
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.*
import androidx.glance.layout.*
import androidx.glance.text.*
import androidx.glance.unit.ColorProvider
import com.wylew.tcal.MainActivity
import com.wylew.tcal.data.CalendarDataSource
import com.wylew.tcal.data.CalendarEvent
import com.wylew.tcal.ui.TuiTheme
import com.wylew.tcal.ui.getTuiColorScheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

class TCalWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dataSource = CalendarDataSource(context)
        val prefs = context.getSharedPreferences("tcal_prefs", Context.MODE_PRIVATE)
        val themeName = prefs.getString("selected_theme", TuiTheme.CATPPUCCIN.name) ?: TuiTheme.CATPPUCCIN.name
        val theme = TuiTheme.valueOf(themeName)
        
        val events = try {
            dataSource.getEventsForDate(LocalDateTime.now())
        } catch (e: Exception) {
            emptyList()
        }
        
        provideContent {
            TuiWidgetContent(events, theme)
        }
    }

    @Composable
    private fun TuiWidgetContent(events: List<CalendarEvent>, theme: TuiTheme) {
        val colorScheme = getTuiColorScheme(theme)
        val primary = ColorProvider(colorScheme.primary)
        val secondary = ColorProvider(colorScheme.secondary)
        val tertiary = ColorProvider(colorScheme.tertiary)
        val background = ColorProvider(colorScheme.background)
        val onSurface = ColorProvider(colorScheme.onSurface)
        val outline = ColorProvider(colorScheme.outline)

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(background)
                .padding(8.dp)
                .clickable(actionStartActivity<MainActivity>())
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Text(
                    text = "TCAL_OS_${theme.name}",
                    style = TextStyle(color = outline, fontSize = 10.sp, fontWeight = FontWeight.Normal)
                )
            }
            Text(
                text = "[ SYSTEM_AGENDA ]",
                style = TextStyle(color = primary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            )
            
            Spacer(modifier = GlanceModifier.height(8.dp))

            if (events.isEmpty()) {
                Box(
                    modifier = GlanceModifier.fillMaxSize().padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "> NO_RECORDS_FOUND",
                        style = TextStyle(color = secondary, fontSize = 12.sp)
                    )
                }
            } else {
                events.take(5).forEach { event ->
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = ">> ${event.title.uppercase()}",
                                style = TextStyle(color = onSurface, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                modifier = GlanceModifier.defaultWeight()
                            )
                            if (!event.calendarName.isNullOrEmpty()) {
                                Spacer(modifier = GlanceModifier.width(4.dp))
                                Text(
                                    text = event.calendarName.uppercase().take(10),
                                    style = TextStyle(
                                        color = background,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center
                                    ),
                                    modifier = GlanceModifier
                                        .background(outline)
                                        .padding(horizontal = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "   ${event.start.format(DateTimeFormatter.ofPattern("hh:mm a"))} - ${event.end.format(DateTimeFormatter.ofPattern("hh:mm a"))}",
                            style = TextStyle(color = tertiary, fontSize = 10.sp)
                        )
                    }
                }
            }
            
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                text = "LOG_TIME: ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("hh:mm:ss a"))}",
                style = TextStyle(color = outline, fontSize = 10.sp)
            )
        }
    }
}

class TCalWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TCalWidget()
}
