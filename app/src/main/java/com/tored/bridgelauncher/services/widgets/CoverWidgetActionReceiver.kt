package com.tored.bridgelauncher.services.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.session.PlaybackState
import android.util.Log
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.services.system.BridgeNotificationListenerService

private const val TAG = "CoverWidgets"

/** The taps on the cover widgets. Not exported: other apps can't send them. */
class CoverWidgetActionReceiver : BroadcastReceiver()
{
    override fun onReceive(context: Context, intent: Intent)
    {
        try
        {
            act(context, intent.action ?: return, intent.getStringExtra(EXTRA_KEY))
        }
        catch (ex: Exception)
        {
            // a permission taken back, or no camera free for the flashlight
            Log.w(TAG, "Could not do ${intent.action}", ex)
        }
    }

    private fun act(context: Context, action: String, key: String?)
    {
        val services = (context.applicationContext as BridgeLauncherApplication).services
        val controller = services.mediaSessionsHolder.controller
        val settings = services.quickSettingsHolder
        val audio = context.getSystemService(AudioManager::class.java)

        when (action)
        {
            PREVIOUS -> controller?.transportControls?.skipToPrevious()
            NEXT -> controller?.transportControls?.skipToNext()
            PLAY_PAUSE -> controller?.let {
                if (it.playbackState?.state == PlaybackState.STATE_PLAYING) it.transportControls.pause()
                else it.transportControls.play()
            }

            TORCH -> settings.setFlashlightOn(!settings.isFlashlightOn.value)
            RINGER -> settings.setRingerMode(ControlsWidget.nextRingerMode(context, audio.ringerMode))
            VOLUME_DOWN -> audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_LOWER, 0)
            VOLUME_UP -> audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_RAISE, 0)

            TIMER_1 -> CoverTimer.start(context, 1)
            TIMER_3 -> CoverTimer.start(context, 3)
            TIMER_5 -> CoverTimer.start(context, 5)
            TIMER_10 -> CoverTimer.start(context, 10)
            TIMER_STOP -> CoverTimer.stop(context)
            TIMER_DONE -> CoverTimer.ring(context)

            DISMISS -> key?.let { dismiss(context, listOf(it)) }
            CLEAR_ALL -> dismiss(context, services.notificationsHolder.notifications.filter { !it.isOngoing }.map { it.key })

            FAVORITE -> key?.let {
                if (it.startsWith("demo-")) FavoriteCall.ask(context, FavoriteCall.Pending(it.removePrefix("demo-"), "+56 9 0000 0000", true))
                else FavoriteCall.ask(context, it)
            }
            CALL -> FavoriteCall.place(context)
            CALL_CANCEL -> FavoriteCall.cancel(context)
        }

        // some changes are reported late, or not at all
        ControlsWidget().refresh(context)
    }

    /** Only what Android lets be dismissed; the list redraws when they're gone. */
    private fun dismiss(context: Context, keys: List<String>)
    {
        val holder = (context.applicationContext as BridgeLauncherApplication).services.notificationsHolder
        val listener = BridgeNotificationListenerService.instance ?: return

        keys.filter { holder[it]?.isClearable == true }.forEach { listener.cancelNotification(it) }
    }

    companion object
    {
        const val EXTRA_KEY = "key"
        private const val PREFIX = "com.tored.bridgelauncher.cover."
        const val PREVIOUS = PREFIX + "PREVIOUS"
        const val PLAY_PAUSE = PREFIX + "PLAY_PAUSE"
        const val NEXT = PREFIX + "NEXT"
        const val TORCH = PREFIX + "TORCH"
        const val RINGER = PREFIX + "RINGER"
        const val VOLUME_DOWN = PREFIX + "VOLUME_DOWN"
        const val VOLUME_UP = PREFIX + "VOLUME_UP"
        const val TIMER_1 = PREFIX + "TIMER_1"
        const val TIMER_3 = PREFIX + "TIMER_3"
        const val TIMER_5 = PREFIX + "TIMER_5"
        const val TIMER_10 = PREFIX + "TIMER_10"
        const val TIMER_STOP = PREFIX + "TIMER_STOP"
        const val TIMER_DONE = PREFIX + "TIMER_DONE"
        const val DISMISS = PREFIX + "DISMISS"
        const val CLEAR_ALL = PREFIX + "CLEAR_ALL"
        const val FAVORITE = PREFIX + "FAVORITE"
        const val CALL = PREFIX + "CALL"
        const val CALL_CANCEL = PREFIX + "CALL_CANCEL"

    }
}
