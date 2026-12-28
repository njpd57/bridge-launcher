package com.tored.bridgelauncher.services.widgets

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.os.PowerManager
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R
import com.tored.bridgelauncher.services.media.MediaPlaybackStateStringOptions
import com.tored.bridgelauncher.services.media.SerializableMediaSession
import kotlin.math.max
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** What is playing: its art filling the screen, between the bars of the iOS 6 player. */
class MusicWidget : CoverWidget()
{
    override fun draw(context: Context): RemoteViews
    {
        val media = (context.applicationContext as BridgeLauncherApplication).services.mediaSessionsHolder
        val session = media.session.value
        val art = media.art
        val views = RemoteViews(context.packageName, R.layout.cover_music)

        views.onTap(context, R.id.cover_previous_button, CoverWidgetActionReceiver.PREVIOUS)
        views.onTap(context, R.id.cover_play_button, CoverWidgetActionReceiver.PLAY_PAUSE)
        views.onTap(context, R.id.cover_next_button, CoverWidgetActionReceiver.NEXT)

        views.setTextViewText(R.id.cover_title, session?.title ?: "No suena nada")
        views.setTextViewText(R.id.cover_artist, session?.artist ?: "")
        views.setViewVisibility(R.id.cover_artist, if (session?.artist.isNullOrBlank()) View.GONE else View.VISIBLE)
        views.setImageViewResource(
            R.id.cover_play_button,
            if (session != null && isPlaying(session)) R.drawable.cover_pause else R.drawable.cover_play,
        )
        views.setViewVisibility(R.id.cover_controls, if (session != null) View.VISIBLE else View.GONE)

        if (session != null && art != null) views.setImageViewBitmap(R.id.cover_art, shrink(art))
        else views.setImageViewResource(R.id.cover_art, R.drawable.cover_no_art)

        drawTime(views, session)
        return views
    }

    /** The times run by themselves; the bar only moves when drawn again. */
    private fun drawTime(views: RemoteViews, session: SerializableMediaSession?)
    {
        val duration = session?.durationMs
        val from = session?.positionMs

        if (session == null || duration == null || from == null)
        {
            views.setViewVisibility(R.id.cover_time, View.GONE)
            return
        }

        val playing = isPlaying(session)
        val since = if (playing) ((System.currentTimeMillis() - session.positionUpdatedAt) * session.playbackSpeed).toLong() else 0
        val position = (from + since).coerceIn(0, duration)
        val now = SystemClock.elapsedRealtime()

        views.setViewVisibility(R.id.cover_time, View.VISIBLE)
        views.setChronometer(R.id.cover_elapsed, now - position, null, playing)
        views.setChronometerCountDown(R.id.cover_left, true)
        views.setChronometer(R.id.cover_left, now + (duration - position), "-%s", playing)
        views.setProgressBar(R.id.cover_progress, 1000, (position * 1000 / duration).toInt(), false)
    }

    companion object
    {
        /** A widget's images are limited in size. */
        private const val MAX_ART = 600
        private const val BAR_EVERY_MS = 5000L

        private fun isPlaying(session: SerializableMediaSession) = session.state == MediaPlaybackStateStringOptions.Playing

        private fun shrink(art: Bitmap): Bitmap
        {
            val side = max(art.width, art.height)
            if (side <= MAX_ART) return art

            return Bitmap.createScaledBitmap(art, art.width * MAX_ART / side, art.height * MAX_ART / side, true)
        }

        /** Keeps the widget up to date while Bridge runs. */
        fun follow(context: Context)
        {
            val app = context.applicationContext as BridgeLauncherApplication
            val widget = MusicWidget()
            val power = context.getSystemService(Context.POWER_SERVICE) as PowerManager

            CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
                app.services.mediaSessionsHolder.session.collectLatest { session ->
                    widget.refresh(context)

                    // move the bar along while there is someone to see it
                    while (session != null && isPlaying(session) && widget.idsOf(context).isNotEmpty())
                    {
                        delay(BAR_EVERY_MS)
                        if (power.isInteractive) widget.refresh(context)
                    }
                }
            }

            ContextCompat.registerReceiver(
                context,
                object : BroadcastReceiver()
                {
                    override fun onReceive(ctx: Context, intent: Intent) = widget.refresh(context)
                },
                IntentFilter(Intent.ACTION_SCREEN_ON),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
    }
}
