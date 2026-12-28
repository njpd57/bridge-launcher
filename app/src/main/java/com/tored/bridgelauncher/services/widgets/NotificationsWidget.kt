package com.tored.bridgelauncher.services.widgets

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import android.os.PowerManager
import android.text.format.DateFormat
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R
import com.tored.bridgelauncher.services.notifications.toSerializable
import java.util.Date

/**
 * The notifications, as on the Notification Center of iOS 6. The cover screen
 * is in view of anyone, so their text is hidden while the phone is locked.
 */
class NotificationsWidget : CoverWidget()
{
    private class Note(
        val key: String,
        val packageName: String,
        val title: String,
        val text: String,
        val time: Long,
        val clearable: Boolean,
    )

    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_notifications)
        val demo = isDemo(context)
        val notes = if (demo) demoNotes(context) else notes(context)
        // with the screen off it may not be locked yet, but will be when looked at again
        val hidden = !demo && (context.getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
                !context.getSystemService(PowerManager::class.java).isInteractive)

        views.onTap(context, R.id.cover_clear_all, CoverWidgetActionReceiver.CLEAR_ALL)
        views.setViewVisibility(R.id.cover_clear_all, if (notes.any { it.clearable }) View.VISIBLE else View.GONE)

        val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        views.setViewVisibility(R.id.cover_empty, if (notes.isEmpty() || !supported) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.cover_empty, if (supported) "Sin notificaciones" else "Necesita Android 12")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        {
            val items = RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1).setHasStableIds(true)
            val icons = mutableMapOf<String, Bitmap?>()

            notes.forEach { note ->
                val row = RemoteViews(context.packageName, R.layout.cover_notification)

                icons.getOrPut(note.packageName) { appIcon(context, note.packageName) }
                    ?.let { row.setImageViewBitmap(R.id.cover_app_icon, it) }
                row.setTextViewText(R.id.cover_note_title, note.title)
                row.setTextViewText(R.id.cover_note_time, timeOf(context, note.time))
                row.setTextViewText(R.id.cover_note_text, if (hidden) "Mensaje oculto" else note.text)
                row.setViewVisibility(R.id.cover_note_dismiss, if (note.clearable) View.VISIBLE else View.INVISIBLE)
                row.setOnClickFillInIntent(R.id.cover_note_dismiss, Intent().putExtra(CoverWidgetActionReceiver.EXTRA_KEY, note.key))

                items.addItem(note.key.hashCode().toLong(), row)
            }

            views.setRemoteAdapter(R.id.cover_list, items.build())
            views.onItemTap(context, R.id.cover_list, CoverWidgetActionReceiver.DISMISS)
        }

        return views
    }

    private fun notes(context: Context): List<Note>
    {
        val holder = (context.applicationContext as BridgeLauncherApplication).services.notificationsHolder

        return holder.notifications
            .map { it.toSerializable() }
            .filter { !it.isGroupSummary && !it.isMedia && !it.isOngoing }
            .sortedByDescending { it.postTime }
            .take(MAX)
            .map {
                Note(it.key, it.packageName, it.title ?: appName(context, it.packageName), it.text ?: "", it.postTime, it.isClearable)
            }
    }

    private fun demoNotes(context: Context): List<Note>
    {
        val now = System.currentTimeMillis()

        return listOf(
            Note("demo-1", context.packageName, "Ana Ejemplo", "¿Almorzamos mañana? Este mensaje es de prueba", now - 120_000, true),
            Note("demo-2", "com.android.settings", "Pedro Modelo", "Te mandé las fotos", now - 3_600_000, true),
            Note("demo-3", context.packageName, "Reunión de ejemplo", "15:00 - 16:00", now - 90_000_000, true),
            Note("demo-4", "com.android.settings", "Aviso inventado", "Para comprobar que la lista se desplaza", now - 95_000_000, true),
            Note("demo-5", context.packageName, "Sofía Ensayo", "La quinta", now - 99_000_000, true),
        )
    }

    private fun appName(context: Context, packageName: String): String = try
    {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }
    catch (ex: Exception)
    {
        packageName
    }

    private fun appIcon(context: Context, packageName: String): Bitmap? = try
    {
        val icon = context.packageManager.getApplicationIcon(packageName)

        Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888).also {
            icon.setBounds(0, 0, ICON_PX, ICON_PX)
            icon.draw(Canvas(it))
        }
    }
    catch (ex: Exception)
    {
        null
    }

    private fun timeOf(context: Context, time: Long): CharSequence
    {
        val date = Date(time)

        return if (DateFormat.format("yyyyMMdd", date) == DateFormat.format("yyyyMMdd", Date()))
            DateFormat.getTimeFormat(context).format(date)
        else
            DateFormat.format("EEE", date)
    }

    private companion object
    {
        const val MAX = 20
        const val ICON_PX = 72
    }
}
