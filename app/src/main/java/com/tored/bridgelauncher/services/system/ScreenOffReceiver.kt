package com.tored.bridgelauncher.services.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import com.tored.bridgelauncher.services.lifecycleevents.LifecycleEventsHolder

/** Apart from [BridgeLauncherBroadcastReceiver], whose filter only matches package intents. */
class ScreenOffReceiver(
    private val _lifecycleEvents: LifecycleEventsHolder,
) : BroadcastReceiver()
{
    override fun onReceive(context: Context?, intent: Intent?)
    {
        if (intent?.action == Intent.ACTION_SCREEN_OFF)
            _lifecycleEvents.notifyScreenTurnedOff()
    }

    companion object
    {
        val intentFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)
    }
}
