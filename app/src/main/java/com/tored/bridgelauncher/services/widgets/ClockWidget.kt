package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R
import java.util.Date

/** The clock of iOS 6, which runs by itself, with the date and the next alarm. */
class ClockWidget : CoverWidget()
{
    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_clock)
        val alarm = (context.applicationContext as BridgeLauncherApplication).services.alarmHolder.nextAlarm.value

        if (alarm == null) views.setViewVisibility(R.id.cover_alarm, View.GONE)
        else
        {
            val time = Date(alarm.triggerTime)
            val day = DateFormat.format("EEE", time)

            views.setViewVisibility(R.id.cover_alarm, View.VISIBLE)
            views.setTextViewText(R.id.cover_alarm, "⏰ $day ${DateFormat.getTimeFormat(context).format(time)}")
        }

        return views
    }
}
