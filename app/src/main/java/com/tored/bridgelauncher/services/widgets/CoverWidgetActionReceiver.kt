package com.tored.bridgelauncher.services.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.session.PlaybackState
import com.tored.bridgelauncher.BridgeLauncherApplication

/** The taps on the cover widgets. Not exported: other apps can't send them. */
class CoverWidgetActionReceiver : BroadcastReceiver()
{
    override fun onReceive(context: Context, intent: Intent)
    {
        val controller = (context.applicationContext as BridgeLauncherApplication).services.mediaSessionsHolder.controller ?: return
        val controls = controller.transportControls

        when (intent.action)
        {
            PREVIOUS -> controls.skipToPrevious()
            NEXT -> controls.skipToNext()
            PLAY_PAUSE ->
                if (controller.playbackState?.state == PlaybackState.STATE_PLAYING) controls.pause() else controls.play()
        }
    }

    companion object
    {
        const val PREVIOUS = "com.tored.bridgelauncher.cover.PREVIOUS"
        const val PLAY_PAUSE = "com.tored.bridgelauncher.cover.PLAY_PAUSE"
        const val NEXT = "com.tored.bridgelauncher.cover.NEXT"
    }
}
