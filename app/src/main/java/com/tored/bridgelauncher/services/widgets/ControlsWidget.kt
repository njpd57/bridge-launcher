package com.tored.bridgelauncher.services.widgets

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import android.widget.RemoteViews
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R

/** Flashlight, sound mode and volume, as big buttons. Android lets no app read or set
 * the cover screen's brightness. */
class ControlsWidget : CoverWidget()
{
    override fun draw(context: Context): RemoteViews
    {
        val settings = (context.applicationContext as BridgeLauncherApplication).services.quickSettingsHolder
        val audio = context.getSystemService(AudioManager::class.java)
        val views = RemoteViews(context.packageName, R.layout.cover_controls)

        with(CoverWidgetActionReceiver)
        {
            views.onTap(context, R.id.cover_torch, TORCH)
            views.onTap(context, R.id.cover_ringer, RINGER)
            views.onTap(context, R.id.cover_volume_down, VOLUME_DOWN)
            views.onTap(context, R.id.cover_volume_up, VOLUME_UP)
        }

        views.setImageViewResource(
            R.id.cover_torch,
            if (settings.isFlashlightOn.value) R.drawable.cover_torch_on else R.drawable.cover_torch_off,
        )

        val (icon, label) = when (audio.ringerMode)
        {
            AudioManager.RINGER_MODE_SILENT -> R.drawable.cover_mute_on to "Silencio"
            AudioManager.RINGER_MODE_VIBRATE -> R.drawable.cover_vibrate_on to "Vibrar"
            else -> R.drawable.cover_bell_off to "Sonido"
        }
        views.setImageViewResource(R.id.cover_ringer, icon)
        views.setTextViewText(R.id.cover_ringer_label, label)

        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val volume = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        views.setProgressBar(R.id.cover_volume, 100, volume * 100 / max, false)

        return views
    }

    companion object
    {
        /** Sound, vibrate, silent; without Do Not Disturb access Android won't allow silent. */
        fun nextRingerMode(context: Context, mode: Int): Int
        {
            val canSilence = context.getSystemService(NotificationManager::class.java).isNotificationPolicyAccessGranted

            return when (mode)
            {
                AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                AudioManager.RINGER_MODE_VIBRATE ->
                    if (canSilence) AudioManager.RINGER_MODE_SILENT else AudioManager.RINGER_MODE_NORMAL
                else -> AudioManager.RINGER_MODE_NORMAL
            }
        }
    }
}
