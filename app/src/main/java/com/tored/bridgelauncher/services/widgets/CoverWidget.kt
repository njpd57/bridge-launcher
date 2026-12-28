package com.tored.bridgelauncher.services.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews

/**
 * A widget of the cover screen of Galaxy Z Flip phones. Each one is a page of
 * its own there: a widget can't be swiped within.
 */
abstract class CoverWidget : AppWidgetProvider()
{
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray)
    {
        update(context, appWidgetManager, appWidgetIds)
    }

    protected abstract fun draw(context: Context): RemoteViews

    fun refresh(context: Context)
    {
        val ids = idsOf(context)
        if (ids.isNotEmpty()) update(context, AppWidgetManager.getInstance(context), ids)
    }

    /** Bridge is the home screen: a widget that fails to draw mustn't take it down. */
    private fun update(context: Context, manager: AppWidgetManager, ids: IntArray)
    {
        try
        {
            manager.updateAppWidget(ids, draw(context))
        }
        catch (ex: Exception)
        {
            Log.e("CoverWidgets", "Could not draw ${javaClass.simpleName}", ex)
        }
    }

    fun idsOf(context: Context): IntArray =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, javaClass))

    /** A tap that reaches [CoverWidgetActionReceiver] as the given action. */
    protected fun RemoteViews.onTap(context: Context, viewId: Int, action: String) = setOnClickPendingIntent(
        viewId,
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, CoverWidgetActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    )
}
