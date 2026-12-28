package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.R

/** Timers that start with one tap: see [CoverTimer]. */
class TimerWidget : CoverWidget()
{
    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_timer)
        val end = CoverTimer.endsAt(context)
        val ringing = CoverTimer.isRinging

        fun visible(id: Int, shown: Boolean) = views.setViewVisibility(id, if (shown) View.VISIBLE else View.GONE)

        visible(R.id.cover_timer_presets, !ringing && end == null)
        visible(R.id.cover_timer_running, !ringing && end != null)
        visible(R.id.cover_timer_ringing, ringing)

        with(CoverWidgetActionReceiver)
        {
            views.onTap(context, R.id.cover_timer_1, TIMER_1)
            views.onTap(context, R.id.cover_timer_3, TIMER_3)
            views.onTap(context, R.id.cover_timer_5, TIMER_5)
            views.onTap(context, R.id.cover_timer_10, TIMER_10)
            views.onTap(context, R.id.cover_timer_cancel, TIMER_STOP)
            views.onTap(context, R.id.cover_timer_stop, TIMER_STOP)
        }

        if (end != null)
        {
            views.setChronometerCountDown(R.id.cover_countdown, true)
            views.setChronometer(
                R.id.cover_countdown,
                SystemClock.elapsedRealtime() + (end - System.currentTimeMillis()),
                null,
                true,
            )
        }

        return views
    }
}
