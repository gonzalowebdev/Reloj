package com.gonzalowebdev.reloj

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.widget.RemoteViews

/** Un widget concreto: layout nativo + tamaño en celdas. La lista [ALL_WIDGETS] se genera en Providers.kt. */
class Spec(
    val id: String,
    val cls: String,
    val layout: Int,
    val group: String,
    val label: String,
    val wc: Int,
    val hc: Int,
    val zones: Boolean
) {
    val widthDp: Int get() = 70 * wc - 30
    val heightDp: Int get() = 70 * hc - 30
}

object Updater {

    fun specFor(cls: String): Spec? = ALL_WIDGETS.firstOrNull { it.cls == cls }

    private fun clickIntent(ctx: Context): PendingIntent {
        val i = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val target = if (i.resolveActivity(ctx.packageManager) != null) i
        else Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, 0, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Arma el RemoteViews. La hora la dibujan TextClock / AnalogClock: las actualiza el sistema, no esta app. */
    fun build(ctx: Context, spec: Spec): RemoteViews {
        val rv = RemoteViews(ctx.packageName, spec.layout)
        rv.setOnClickPendingIntent(R.id.root, clickIntent(ctx))
        if (spec.zones) {
            val zone = Prefs(ctx).zone2
            rv.setString(R.id.clock_other, "setTimeZone", zone)
            rv.setTextViewText(R.id.city_other, cityName(zone))
            rv.setTextViewText(R.id.city_local, localCity())
        }
        return rv
    }

    fun updateAll(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        for (spec in ALL_WIDGETS) {
            val ids = mgr.getAppWidgetIds(ComponentName(ctx.packageName, spec.cls))
            for (id in ids) mgr.updateAppWidget(id, build(ctx, spec))
        }
    }
}

open class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val spec = Updater.specFor(javaClass.name) ?: return
        for (id in appWidgetIds) appWidgetManager.updateAppWidget(id, Updater.build(context, spec))
    }
}

class ZoneReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        Updater.updateAll(context)
    }
}
