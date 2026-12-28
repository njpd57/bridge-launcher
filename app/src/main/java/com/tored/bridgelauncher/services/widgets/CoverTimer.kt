package com.tored.bridgelauncher.services.widgets

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.tored.bridgelauncher.R

private const val TAG = "CoverTimer"

/**
 * The timer of the cover screen: an exact alarm, then the alarm sound and a
 * buzz until stopped, or for a minute. Main thread only.
 */
object CoverTimer
{
    private const val PREFS = "cover_timer"
    private const val PREF_END = "end"
    private const val RING_MS = 60_000L
    private const val CHANNEL = "cover_timer"
    private const val NOTIFICATION_ID = 6001

    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var volumeKeys: BroadcastReceiver? = null

    val isRinging get() = ringtone != null || vibrator != null

    /** When the running timer ends, in epoch milliseconds, or null without one. */
    fun endsAt(context: Context): Long? =
        prefs(context).getLong(PREF_END, 0).takeIf { it > System.currentTimeMillis() }

    fun start(context: Context, minutes: Int)
    {
        stop(context)
        val end = System.currentTimeMillis() + minutes * 60_000L
        prefs(context).edit().putLong(PREF_END, end).apply()

        context.getSystemService(AlarmManager::class.java)
            .setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, end, alarm(context))
        TimerWidget().refresh(context)
    }

    fun ring(context: Context)
    {
        prefs(context).edit().remove(PREF_END).apply()

        try
        {
            val sound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            ringtone = RingtoneManager.getRingtone(context.applicationContext, sound)?.also {
                it.audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) it.isLooping = true
                it.play()
            }
        }
        catch (ex: Exception)
        {
            Log.w(TAG, "Could not play the alarm sound", ex)
        }

        vibrator = context.getSystemService(Vibrator::class.java)?.also {
            val pattern = longArrayOf(0, 600, 600)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) it.vibrate(VibrationEffect.createWaveform(pattern, 0))
            else @Suppress("DEPRECATION") it.vibrate(pattern, 0)
        }

        offerToStop(context.applicationContext)
        handler.postDelayed({ stop(context) }, RING_MS)
        TimerWidget().refresh(context)
    }

    /** Cancels the running timer, or silences the one that ended. */
    fun stop(context: Context)
    {
        handler.removeCallbacksAndMessages(null)
        context.getSystemService(NotificationManager::class.java).cancel(NOTIFICATION_ID)
        volumeKeys?.let { context.applicationContext.unregisterReceiver(it) }
        volumeKeys = null
        context.getSystemService(AlarmManager::class.java).cancel(alarm(context))
        prefs(context).edit().remove(PREF_END).apply()

        ringtone?.stop()
        ringtone = null
        vibrator?.cancel()
        vibrator = null

        TimerWidget().refresh(context)
    }

    /**
     * The widget is only one of the places to be looking: a notification with a
     * button to stop, over whatever is on screen, and the volume keys.
     */
    private fun offerToStop(context: Context)
    {
        val manager = context.getSystemService(NotificationManager::class.java)
        val stop = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, CoverWidgetActionReceiver::class.java).setAction(CoverWidgetActionReceiver.TIMER_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Temporizador", NotificationManager.IMPORTANCE_HIGH).apply {
                    // the sound and the buzz are ours, to loop until stopped
                    setSound(null, null)
                    enableVibration(false)
                }
            )

        // without the permission to notify this does nothing
        manager.notify(
            NOTIFICATION_ID,
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_bridge_white)
                .setContentTitle("Temporizador")
                .setContentText("¡Tiempo! Toca para detener")
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setContentIntent(stop)
                .addAction(0, "Detener", stop)
                .build(),
        )

        volumeKeys = object : BroadcastReceiver()
        {
            override fun onReceive(ctx: Context, intent: Intent) = stop(context)
        }.also {
            ContextCompat.registerReceiver(
                context,
                it,
                IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        }
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun alarm(context: Context) = PendingIntent.getBroadcast(
        context.applicationContext,
        0,
        Intent(context, CoverWidgetActionReceiver::class.java).setAction(CoverWidgetActionReceiver.TIMER_DONE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
