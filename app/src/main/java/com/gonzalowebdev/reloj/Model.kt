package com.gonzalowebdev.reloj

import android.content.Context
import java.time.ZoneId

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

    var zone2: String
        get() = sp.getString("zone2", "Europe/Madrid") ?: "Europe/Madrid"
        set(v) { sp.edit().putString("zone2", v).apply() }
}

fun cityName(zoneId: String): String {
    for ((label, id) in ZONES) if (id == zoneId) return label
    val last = zoneId.substringAfterLast('/').replace('_', ' ')
    return if (last == "Cordoba") "Córdoba" else last
}

fun localCity(): String = cityName(ZoneId.systemDefault().id)
