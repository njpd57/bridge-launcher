package com.tored.bridgelauncher.services.calllog

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CallLog.Calls
import androidx.core.content.ContextCompat
import kotlinx.serialization.Serializable

@Serializable
data class SerializableCall(
    /** Empty for a hidden number. */
    val number: String,
    /** The contact's name when the call was logged, if there was one. */
    val name: String?,
    /** "incoming", "outgoing", "missed", "rejected" or "other". */
    val type: String,
    /** Milliseconds. */
    val date: Long,
    /** Seconds. */
    val duration: Long,
)

/** The device's call history (needs READ_CALL_LOG). Read on demand and never kept. */
class CallLogHolder(
    private val _context: Context,
)
{
    val canRead: Boolean
        get() = ContextCompat.checkSelfPermission(_context, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED

    /** The latest [limit] calls, the newest first. */
    fun getCalls(limit: Int): List<SerializableCall>
    {
        if (!canRead) throw SecurityException("Bridge doesn't have the call log permission.")

        val projection = arrayOf(Calls.NUMBER, Calls.CACHED_NAME, Calls.TYPE, Calls.DATE, Calls.DURATION)
        val calls = mutableListOf<SerializableCall>()

        _context.contentResolver.query(Calls.CONTENT_URI, projection, null, null, "${Calls.DATE} DESC")?.use { c ->
            while (calls.size < limit && c.moveToNext())
            {
                calls += SerializableCall(
                    number = c.getString(0).orEmpty(),
                    name = c.getString(1)?.takeIf { it.isNotBlank() },
                    type = when (c.getInt(2))
                    {
                        Calls.INCOMING_TYPE -> "incoming"
                        Calls.OUTGOING_TYPE -> "outgoing"
                        Calls.MISSED_TYPE -> "missed"
                        Calls.REJECTED_TYPE -> "rejected"
                        else -> "other"
                    },
                    date = c.getLong(3),
                    duration = c.getLong(4),
                )
            }
        }

        return calls
    }
}
