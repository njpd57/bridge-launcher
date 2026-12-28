package com.tored.bridgelauncher.services.widgets

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import com.tored.bridgelauncher.BridgeLauncherApplication

/**
 * The call a tap on a favorite asks about. It is only placed by a second tap,
 * and the question goes away by itself. Kept in memory only. Main thread only.
 */
object FavoriteCall
{
    class Pending(val name: String, val number: String, val isDemo: Boolean)

    private const val ASK_MS = 10_000L
    private val handler = Handler(Looper.getMainLooper())

    var pending: Pending? = null
        private set

    fun ask(context: Context, call: Pending)
    {
        handler.removeCallbacksAndMessages(null)
        pending = call
        handler.postDelayed({ cancel(context) }, ASK_MS)
        FavoritesWidget().refresh(context)
    }

    /** The default number of the favorite with that key, if it still is one. */
    fun ask(context: Context, lookupKey: String)
    {
        val contacts = (context.applicationContext as BridgeLauncherApplication).services.contactsHolder
        val contact = contacts.getContacts(null, true, null).firstOrNull { it.lookupKey == lookupKey } ?: return
        val number = contact.phoneNumbers.firstOrNull()?.number ?: return

        ask(context, Pending(contact.name, number, false))
    }

    /** Needs the permission to call; without it, or with sample data, nothing happens. */
    fun place(context: Context)
    {
        val call = pending ?: return
        cancel(context)

        val contacts = (context.applicationContext as BridgeLauncherApplication).services.contactsHolder
        if (call.isDemo || !contacts.canCall) return

        context.getSystemService(TelecomManager::class.java).placeCall(Uri.fromParts("tel", call.number, null), null)
    }

    fun cancel(context: Context)
    {
        handler.removeCallbacksAndMessages(null)
        pending = null
        FavoritesWidget().refresh(context)
    }
}
