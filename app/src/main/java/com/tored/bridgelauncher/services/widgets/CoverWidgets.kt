package com.tored.bridgelauncher.services.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.tored.bridgelauncher.BridgeLauncherApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/** Redraws the cover widgets when what they show changes, while Bridge runs. */
object CoverWidgets
{
    fun follow(context: Context)
    {
        val services = (context.applicationContext as BridgeLauncherApplication).services
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

        MusicWidget.follow(context)

        scope.launch { services.alarmHolder.nextAlarm.collect { ClockWidget().refresh(context) } }
        scope.launch { services.calendarHolder.changes.collect { CalendarWidget().refresh(context) } }

        val settings = services.quickSettingsHolder
        scope.launch {
            merge(settings.isFlashlightOn, settings.ringerMode, settings.musicVolume)
                .collect { ControlsWidget().refresh(context) }
        }

        scope.launch { services.notificationsHolder.changeEventFlow.collect { NotificationsWidget().refresh(context) } }
        scope.launch { services.contactsHolder.changes.collect { FavoritesWidget().refresh(context) } }

        // the text of notifications is hidden while locked
        val lock = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        listen(context, lock) {
            NotificationsWidget().refresh(context)
            FavoritesWidget().refresh(context)
        }

        var battery: Pair<Int, Boolean>? = null
        listen(context, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) {
            val now = BatteryWidget.read(it)
            if (now != battery)
            {
                battery = now
                BatteryWidget().refresh(context)
            }
        }

        // past events drop off, and the dates change
        val time = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        listen(context, time) {
            ClockWidget().refresh(context)
            CalendarWidget().refresh(context)
        }
    }

    private fun listen(context: Context, filter: IntentFilter, onReceive: (Intent) -> Unit)
    {
        ContextCompat.registerReceiver(
            context,
            object : BroadcastReceiver()
            {
                override fun onReceive(ctx: Context, intent: Intent) = onReceive(intent)
            },
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
    }
}
