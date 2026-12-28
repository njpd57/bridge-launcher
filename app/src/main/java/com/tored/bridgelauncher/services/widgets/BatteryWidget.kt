package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.R
import kotlin.math.max

/** The big battery of the iOS 6 lock screen. */
class BatteryWidget : CoverWidget()
{
    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_battery)
        val intent = context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val (level, charging) = read(intent)
        val low = level <= LOW && !charging

        views.setViewVisibility(R.id.cover_charge_ok, if (low) View.GONE else View.VISIBLE)
        views.setViewVisibility(R.id.cover_charge_low, if (low) View.VISIBLE else View.GONE)
        views.setInt(if (low) R.id.cover_charge_low else R.id.cover_charge_ok, "setImageLevel", level * 100)
        views.setTextViewText(R.id.cover_percent, "$level %")
        views.setTextViewText(R.id.cover_charging, if (charging) "Cargando" else if (low) "Batería baja" else "Batería")

        return views
    }

    companion object
    {
        private const val LOW = 20

        /** Level in percent, and whether it is plugged in. */
        fun read(intent: Intent?): Pair<Int, Boolean>
        {
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) ?: 0
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100

            return (level * 100 / max(1, scale)) to ((intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0)
        }
    }
}
