package com.gonzalowebdev.reloj

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.BatteryManager
import android.provider.AlarmClock
import android.widget.RemoteViews
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/** Un widget concreto: estilo visual + tamaño en celdas. La lista [ALL_WIDGETS] se genera en Providers.kt. */
class Spec(
    val cls: String,
    val style: String,
    val wc: Int,
    val hc: Int,
    val label: String
) {
    val widthDp: Int get() = 70 * wc - 30
    val heightDp: Int get() = 70 * hc - 30
}

object Renderer {

    fun render(ctx: Context, style: String, wPx: Int, hPx: Int): Bitmap {
        val prefs = Prefs(ctx)
        val now = ZonedDateTime.now()
        val other = now.withZoneSameInstant(Ctx.zoneOrDefault(prefs.zone2))
        val bat = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        var level = 100
        var charging = false
        if (bat != null) {
            val l = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val s = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (l >= 0 && s > 0) level = (l * 100f / s).toInt()
            val st = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        }
        val x = Ctx(
            wPx.toFloat(), hPx.toFloat(), now, other, prefs.h24, level, charging,
            cityName(ZoneId.systemDefault().id), cityName(prefs.zone2), Locale.getDefault()
        )
        val bmp = Bitmap.createBitmap(max(wPx, 8), max(hPx, 8), Bitmap.Config.ARGB_8888)
        Styles.draw(style, x, Canvas(bmp))
        return bmp
    }

    fun description(ctx: Context): String {
        val prefs = Prefs(ctx)
        val now = ZonedDateTime.now()
        val x = Ctx(0f, 0f, now, now, prefs.h24, 0, false, "", "", Locale.getDefault())
        return x.spoken()
    }
}

object Updater {
    private const val MAX_SIDE = 900f

    fun specFor(cls: String): Spec? = ALL_WIDGETS.firstOrNull { it.cls == cls }

    private fun sizePx(ctx: Context, mgr: AppWidgetManager, id: Int, spec: Spec): Pair<Int, Int> {
        val o = mgr.getAppWidgetOptions(id)
        val land = ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        var wdp = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
        var hdp = if (land) o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) else o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        if (wdp <= 0) wdp = spec.widthDp
        if (hdp <= 0) hdp = spec.heightDp
        val d = ctx.resources.displayMetrics.density
        var w = wdp * d
        var h = hdp * d
        val big = max(w, h)
        if (big > MAX_SIDE) {
            val k = MAX_SIDE / big
            w *= k
            h *= k
        }
        return Pair(max(w.toInt(), 16), max(h.toInt(), 16))
    }

    fun clickIntent(ctx: Context): PendingIntent {
        val i = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ok = i.resolveActivity(ctx.packageManager) != null
        val target = if (ok) i else Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return PendingIntent.getActivity(ctx, 0, target, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun update(ctx: Context, mgr: AppWidgetManager, id: Int, spec: Spec) {
        try {
            val (w, h) = sizePx(ctx, mgr, id, spec)
            val bmp = Renderer.render(ctx, spec.style, w, h)
            val rv = RemoteViews(ctx.packageName, R.layout.widget)
            rv.setImageViewBitmap(R.id.img, bmp)
            rv.setContentDescription(R.id.img, Renderer.description(ctx))
            rv.setOnClickPendingIntent(R.id.img, clickIntent(ctx))
            mgr.updateAppWidget(id, rv)
        } catch (e: Throwable) {
            // Nunca romper la pantalla de inicio por un error de dibujo.
        }
    }

    /** Devuelve cuántos widgets hay colocados. */
    fun updateAll(ctx: Context): Int {
        val mgr = AppWidgetManager.getInstance(ctx)
        var count = 0
        for (spec in ALL_WIDGETS) {
            val ids = mgr.getAppWidgetIds(ComponentName(ctx.packageName, spec.cls))
            for (id in ids) {
                update(ctx, mgr, id, spec)
                count++
            }
        }
        return count
    }

    fun countWidgets(ctx: Context): Int {
        val mgr = AppWidgetManager.getInstance(ctx)
        var n = 0
        for (spec in ALL_WIDGETS) n += mgr.getAppWidgetIds(ComponentName(ctx.packageName, spec.cls)).size
        return n
    }
}

object Scheduler {
    const val ACTION_TICK = "com.gonzalowebdev.reloj.TICK"

    private fun pending(ctx: Context): PendingIntent {
        val i = Intent(ctx, TickReceiver::class.java).setAction(ACTION_TICK)
        return PendingIntent.getBroadcast(ctx, 0, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Programa el próximo cambio de minuto. Alarma NO despertadora: con la pantalla apagada no gasta batería y se ejecuta al prender. */
    fun schedule(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val next = (now / 60000L + 1L) * 60000L + 150L
        val pi = pending(ctx)
        try {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC, next, pi)
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC, next, pi)
        }
    }

    fun cancel(ctx: Context) {
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(pending(ctx))
    }
}

class TickReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val n = Updater.updateAll(context)
        if (n > 0) Scheduler.schedule(context) else Scheduler.cancel(context)
    }
}

open class BaseWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val spec = Updater.specFor(javaClass.name)
        if (spec != null) for (id in appWidgetIds) Updater.update(context, appWidgetManager, id, spec)
        Scheduler.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int, newOptions: android.os.Bundle?) {
        val spec = Updater.specFor(javaClass.name)
        if (spec != null) Updater.update(context, appWidgetManager, appWidgetId, spec)
    }

    override fun onEnabled(context: Context) {
        Scheduler.schedule(context)
    }

    override fun onDisabled(context: Context) {
        if (Updater.countWidgets(context) == 0) Scheduler.cancel(context)
    }
}
