package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.tored.bridgelauncher.BridgeLauncherApplication
import com.tored.bridgelauncher.R
import kotlin.math.max

/** The starred contacts, to call with two taps. */
class FavoritesWidget : CoverWidget()
{
    private class Favorite(val lookupKey: String, val name: String, val number: String, val hasPhoto: Boolean)

    override fun draw(context: Context): RemoteViews
    {
        val views = RemoteViews(context.packageName, R.layout.cover_favorites)
        val contacts = (context.applicationContext as BridgeLauncherApplication).services.contactsHolder
        val demo = isDemo(context)
        val favorites = when
        {
            demo -> listOf("Ana Ejemplo", "Pedro Modelo", "Sofía Ensayo", "Zoe Prueba", "Carlos Ficticio")
                .map { Favorite("demo-$it", it, "+56 9 0000 0000", false) }

            contacts.canRead -> contacts.getContacts(null, true, MAX)
                .map { Favorite(it.lookupKey, it.name, it.phoneNumbers.first().number, it.hasPhoto) }

            else -> null
        }

        val call = FavoriteCall.pending
        views.setViewVisibility(R.id.cover_favorites_list, if (call == null) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.cover_confirm, if (call == null) View.GONE else View.VISIBLE)
        views.onTap(context, R.id.cover_call, CoverWidgetActionReceiver.CALL)
        views.onTap(context, R.id.cover_call_cancel, CoverWidgetActionReceiver.CALL_CANCEL)

        if (call != null)
        {
            views.setTextViewText(R.id.cover_confirm_name, "¿Llamar a ${call.name}?")
            views.setTextViewText(R.id.cover_confirm_number, call.number)
        }

        val supported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val message = when
        {
            !supported -> "Necesita Android 12"
            favorites == null -> "Sin permiso de contactos"
            favorites.isEmpty() -> "Marca un contacto con la estrella en Contactos y aparecerá aquí"
            !demo && !contacts.canCall -> "Falta el permiso para llamar"
            else -> null
        }
        views.setViewVisibility(R.id.cover_empty, if (message == null) View.GONE else View.VISIBLE)
        views.setTextViewText(R.id.cover_empty, message ?: "")

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
        {
            val items = RemoteViews.RemoteCollectionItems.Builder().setViewTypeCount(1).setHasStableIds(true)

            if (message == null) favorites?.forEach { favorite ->
                val tile = RemoteViews(context.packageName, R.layout.cover_favorite)
                val photo = if (favorite.hasPhoto) contacts.getPhoto(favorite.lookupKey) else null

                tile.setImageViewBitmap(R.id.cover_photo, picture(photo, favorite.name))
                tile.setTextViewText(R.id.cover_name, favorite.name)
                tile.setOnClickFillInIntent(R.id.cover_favorite, Intent().putExtra(CoverWidgetActionReceiver.EXTRA_KEY, favorite.lookupKey))

                items.addItem(favorite.lookupKey.hashCode().toLong(), tile)
            }

            views.setRemoteAdapter(R.id.cover_list, items.build())
            views.onItemTap(context, R.id.cover_list, CoverWidgetActionReceiver.FAVORITE)
        }

        return views
    }

    /** The photo cut to a rounded square, or the initial on blue. */
    private fun picture(photo: ByteArray?, name: String): Bitmap
    {
        val result = Bitmap.createBitmap(PHOTO_PX, PHOTO_PX, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val box = RectF(0f, 0f, PHOTO_PX.toFloat(), PHOTO_PX.toFloat())
        val source = photo?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }

        if (source != null)
        {
            val scale = max(PHOTO_PX / source.width.toFloat(), PHOTO_PX / source.height.toFloat())
            val scaled = Bitmap.createScaledBitmap(source, (source.width * scale).toInt(), (source.height * scale).toInt(), true)
            paint.shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        else paint.shader = LinearGradient(0f, 0f, 0f, box.bottom, 0xFF9FB4D4.toInt(), 0xFF4B668F.toInt(), Shader.TileMode.CLAMP)

        canvas.drawRoundRect(box, RADIUS, RADIUS, paint)

        if (source == null)
        {
            paint.shader = null
            paint.color = 0xFFFFFFFF.toInt()
            paint.textSize = PHOTO_PX * 0.55f
            paint.textAlign = Paint.Align.CENTER
            paint.typeface = Typeface.DEFAULT_BOLD
            canvas.drawText(name.take(1).uppercase(), box.centerX(), box.centerY() - (paint.ascent() + paint.descent()) / 2, paint)
        }

        return result
    }

    private companion object
    {
        /** A widget's images are limited in size. */
        const val MAX = 12
        const val PHOTO_PX = 180
        const val RADIUS = 34f
    }
}
