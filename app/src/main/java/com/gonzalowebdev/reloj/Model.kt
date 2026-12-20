package com.gonzalowebdev.reloj

import android.content.Context
import android.text.format.DateFormat
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle
import java.util.Locale

/** Husos horarios disponibles para el "segundo reloj". */
val ZONES: List<Pair<String, String>> = listOf(
    "Madrid" to "Europe/Madrid",
    "Londres" to "Europe/London",
    "París" to "Europe/Paris",
    "Berlín" to "Europe/Berlin",
    "Roma" to "Europe/Rome",
    "Moscú" to "Europe/Moscow",
    "Estambul" to "Europe/Istanbul",
    "Nueva York" to "America/New_York",
    "Los Ángeles" to "America/Los_Angeles",
    "Ciudad de México" to "America/Mexico_City",
    "Bogotá" to "America/Bogota",
    "Lima" to "America/Lima",
    "Santiago" to "America/Santiago",
    "São Paulo" to "America/Sao_Paulo",
    "Montevideo" to "America/Montevideo",
    "El Cairo" to "Africa/Cairo",
    "Johannesburgo" to "Africa/Johannesburg",
    "Dubái" to "Asia/Dubai",
    "Delhi" to "Asia/Kolkata",
    "Bangkok" to "Asia/Bangkok",
    "Singapur" to "Asia/Singapore",
    "Tokio" to "Asia/Tokyo",
    "Seúl" to "Asia/Seoul",
    "Sídney" to "Australia/Sydney",
    "Auckland" to "Pacific/Auckland",
    "UTC" to "UTC"
)

class Prefs(ctx: Context) {
    private val sp = ctx.applicationContext.getSharedPreferences("reloj", Context.MODE_PRIVATE)
    private val appCtx = ctx.applicationContext

    var h24: Boolean
        get() = if (sp.contains("h24")) sp.getBoolean("h24", true) else DateFormat.is24HourFormat(appCtx)
        set(v) { sp.edit().putBoolean("h24", v).apply() }

    var zone2: String
        get() = sp.getString("zone2", "Europe/Madrid") ?: "Europe/Madrid"
        set(v) { sp.edit().putString("zone2", v).apply() }

    var previewsVersion: Int
        get() = sp.getInt("previews_v", 0)
        set(v) { sp.edit().putInt("previews_v", v).apply() }
}

fun cityName(zoneId: String): String {
    for ((label, id) in ZONES) if (id == zoneId) return label
    val last = zoneId.substringAfterLast('/').replace('_', ' ')
    return if (last == "Cordoba") "Córdoba" else last
}

class Ctx(
    val w: Float,
    val h: Float,
    val now: ZonedDateTime,
    val other: ZonedDateTime,
    val h24: Boolean,
    val battery: Int,
    val charging: Boolean,
    val localCity: String,
    val otherCity: String,
    val locale: Locale
) {
    private fun hour12(t: ZonedDateTime) = (t.hour + 11) % 12 + 1

    fun hh(t: ZonedDateTime = now): String = if (h24) "%02d".format(t.hour) else hour12(t).toString()
    fun hh2(t: ZonedDateTime = now): String = "%02d".format(if (h24) t.hour else hour12(t))
    fun mm(t: ZonedDateTime = now): String = "%02d".format(t.minute)
    fun time(t: ZonedDateTime = now): String = hh(t) + ":" + mm(t)
    fun ampm(t: ZonedDateTime = now): String = if (t.hour < 12) "AM" else "PM"

    val day: Int get() = now.dayOfMonth

    private fun cap(s: String): String = s.trimEnd('.').replaceFirstChar { it.titlecase(locale) }

    fun wd(full: Boolean = false, t: ZonedDateTime = now): String =
        cap(t.dayOfWeek.getDisplayName(if (full) TextStyle.FULL else TextStyle.SHORT, locale))

    fun mon(full: Boolean = false, t: ZonedDateTime = now): String =
        cap(t.month.getDisplayName(if (full) TextStyle.FULL else TextStyle.SHORT, locale))

    fun spoken(): String = time() + ", " + wd(true) + " " + day + " " + mon(true)

    companion object {
        fun zoneOrDefault(id: String): ZoneId = try { ZoneId.of(id) } catch (e: Exception) { ZoneId.of("UTC") }
    }
}
