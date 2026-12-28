package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.Color
import android.provider.Settings
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R
import java.util.Calendar
import java.util.Date
import java.util.TimeZone

/** Today as a page of the iOS 6 calendar, with the next events. */
class CalendarWidget : CoverWidget()
{
    private data class Event(val title: String, val begin: Long, val allDay: Boolean, val color: String?)

    private class Row(val row: Int, val dot: Int, val time: Int, val title: Int)

    private val rows = listOf(
        Row(R.id.cover_event_0, R.id.cover_event_dot_0, R.id.cover_event_time_0, R.id.cover_event_title_0),
        Row(R.id.cover_event_1, R.id.cover_event_dot_1, R.id.cover_event_time_1, R.id.cover_event_title_1),
        Row(R.id.cover_event_2, R.id.cover_event_dot_2, R.id.cover_event_time_2, R.id.cover_event_title_2),
    )

    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_calendar)
        val events = if (isDemo(context)) demo() else upcoming(context)

        rows.forEachIndexed { i, row ->
            val event = events?.getOrNull(i)
            views.setViewVisibility(row.row, if (event == null) View.GONE else View.VISIBLE)
            if (event == null) return@forEachIndexed

            views.setTextViewText(row.title, event.title)
            views.setTextViewText(row.time, whenText(context, event))
            views.setInt(row.dot, "setColorFilter", parseColor(event.color))
        }

        views.setViewVisibility(R.id.cover_no_events, if (events.isNullOrEmpty()) View.VISIBLE else View.GONE)
        views.setTextViewText(
            R.id.cover_no_events,
            if (events == null) "Sin permiso de calendario" else "Sin próximos eventos",
        )

        return views
    }

    /** The events of the coming two weeks that haven't ended, or null without the permission. */
    private fun upcoming(context: Context): List<Event>?
    {
        val calendar = (context.applicationContext as BridgeLauncherApplication).services.calendarHolder
        if (!calendar.canRead) return null

        val now = System.currentTimeMillis()

        return calendar.getEvents(now, now + AHEAD_MS)
            .map { Event(it.title ?: "(Sin título)", if (it.allDay) localDay(it.begin) else it.begin, it.allDay, it.color) to it }
            .filter { (event, raw) -> (if (raw.allDay) localDay(raw.end) else raw.end) > now }
            .map { it.first }
            .sortedBy { it.begin }
            // the same holiday is often in two calendars
            .distinctBy { it.title to it.begin }
            .take(rows.size)
    }

    /** All-day events come as midnight UTC; this is the local midnight of that date. */
    private fun localDay(utc: Long): Long
    {
        val date = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utc }

        return Calendar.getInstance().apply {
            clear()
            set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    private fun whenText(context: Context, event: Event): CharSequence
    {
        val date = Date(event.begin)
        val today = DateFormat.format("yyyyMMdd", Date()).toString()
        // one that started days ago is still going on today
        val isToday = DateFormat.format("yyyyMMdd", date).toString() <= today

        return when
        {
            !isToday -> DateFormat.format("EEE d", date)
            event.allDay -> "Hoy"
            else -> DateFormat.getTimeFormat(context).format(date)
        }
    }

    private fun parseColor(color: String?) =
        try { Color.parseColor(color ?: DEFAULT_COLOR) }
        catch (ex: IllegalArgumentException) { Color.parseColor(DEFAULT_COLOR) }

    /**
     * Made-up events, to check the layout without capturing the user's: debug
     * builds only, with `settings put global bridge_cover_demo 1`.
     */
    private fun isDemo(context: Context) =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 &&
            Settings.Global.getInt(context.contentResolver, "bridge_cover_demo", 0) == 1

    private fun demo(): List<Event>
    {
        val now = System.currentTimeMillis()

        return listOf(
            Event("Reunión de ejemplo", now + 3_600_000, false, "#2A72D8"),
            Event("Un título de evento bastante largo de prueba", now + 90_000_000, false, "#34A853"),
            Event("Feriado inventado", now + 260_000_000, true, "#C0362C"),
        )
    }

    private companion object
    {
        const val AHEAD_MS = 14L * 24 * 60 * 60 * 1000
        const val DEFAULT_COLOR = "#2A72D8"
    }
}
