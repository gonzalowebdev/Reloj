package com.gonzalowebdev.reloj

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.TextStyle
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

object Styles {

    fun draw(style: String, x: Ctx, c: Canvas) {
        when (style) {
            "lcd" -> lcd(x, c)
            "flip" -> flip(x, c)
            "block" -> block(x, c)
            "pixel_blue" -> pixel(x, c, col(0x0B4DD8), col(0xFFFFFF), col(0x0A40B4), col(0xFFFFFF))
            "pixel_pink" -> pixel(x, c, col(0xF03E8A), col(0xFFFFFF), col(0xFF63A5), col(0xFFFFFF))
            "pixel_dark" -> pixel(x, c, col(0x0A0A0C), col(0x35F2A1), col(0x1B1B20), col(0x35F2A1))
            "datecard" -> datecard(x, c)
            "datecolor" -> datecolor(x, c)
            "neon" -> neon(x, c)
            "brutal" -> brutal(x, c)
            "swiss_wide" -> swissWide(x, c)
            "analog_swiss" -> analogSwiss(x, c)
            "analog_orange" -> analogOrange(x, c)
            "analog_night" -> analogNight(x, c)
            "analog_mono" -> analogMono(x, c)
            "analog_pill" -> analogPill(x, c)
            "dual" -> dual(x, c)
            "combo" -> combo(x, c)
            "tiles" -> tiles(x, c)
        }
    }

    private fun full(x: Ctx) = RectF(0f, 0f, x.w, x.h)

    // ------------------------------------------------------------------ LCD retro
    private fun lcd(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        fillR(c, full(x), m * 0.24f, col(0x232325))
        val strip = h / w > 0.62f
        val pad = m * 0.07f
        val lcd = RectF(pad, pad, w - pad, if (strip) h * 0.72f else h - pad)
        gradR(c, lcd, m * 0.15f, col(0xB9C894), col(0xA3B47E))
        strokeR(c, lcd, m * 0.15f, col(0x1F2A17), m * 0.014f)
        val ip = lcd.height() * 0.11f
        val showPills = w / h < 3f
        val timeRect: RectF
        if (showPills) {
            val ph = lcd.height() * 0.2f
            val top = lcd.top + ip
            val dateR = RectF(lcd.left + ip, top, lcd.left + ip + lcd.width() * 0.48f, top + ph)
            pillText(c, dateR, x.wd() + " " + x.day + " " + x.mon(), col(0x3D4B2E), col(0xCBD8AA))
            val batR = RectF(lcd.right - ip - lcd.width() * 0.26f, top, lcd.right - ip, top + ph)
            pillText(c, batR, x.battery.toString() + "%", col(0x3D4B2E), col(0xCBD8AA))
            timeRect = RectF(lcd.left + ip, top + ph + ip * 0.5f, lcd.right - ip, lcd.bottom - ip)
        } else {
            timeRect = inset(lcd, ip)
        }
        val sz = fitSize("88:88", timeRect, TF_MONO)
        txtS(c, "88:88", timeRect, sz, withAlpha(col(0x2F3B22), 0.17f), TF_MONO, AR, VM)
        txtS(c, x.time(), timeRect, sz, col(0x1E2815), TF_MONO, AR, VM)
        if (strip) {
            val sy0 = lcd.bottom + pad
            val sh = h - pad - sy0
            val cy = sy0 + sh / 2f
            val br = sh * 0.48f
            disc(c, pad + br, cy, br, col(0x2C2C2F))
            ring(c, pad + br, cy, br * 0.92f, col(0x3C3C40), br * 0.08f)
            disc(c, pad + br, cy, br * 0.2f, col(0x5A5A60))
            val pr = RectF(w * 0.42f, cy - br, w - pad, cy + br)
            fillR(c, pr, br, col(0x0B0B0C))
            val kx = pr.right - br
            disc(c, kx, cy, br * 0.86f, if (x.charging) col(0xFF4B2E) else col(0x2C2C2F))
            if (x.charging) fillR(c, RectF(kx - br * 0.26f, cy - br * 0.26f, kx + br * 0.26f, cy + br * 0.26f), br * 0.08f, col(0xFFFFFF))
        }
    }

    // ------------------------------------------------------------------ Flip
    private fun flip(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        fillR(c, full(x), m * 0.22f, col(0x2A2A2D))
        strokeR(c, inset(full(x), m * 0.013f), m * 0.21f, col(0x6A6A6F), m * 0.026f)
        val pad = m * 0.12f
        val gap = m * 0.04f
        val cw = (w - 2 * pad - gap) / 2f
        val ch = min(h - 2 * pad, cw * 1.18f)
        val top = (h - ch) / 2f
        val probe = inset(RectF(0f, 0f, cw, ch), cw * 0.1f, ch * 0.13f)
        val sz = fitSize("88", probe, TF_COND)
        val texts = listOf(x.hh2(), x.mm())
        for (i in 0..1) {
            val left = pad + i * (cw + gap)
            val card = RectF(left, top, left + cw, top + ch)
            val rad = cw * 0.09f
            fillR(c, card, rad, col(0x3C3C40))
            c.save()
            c.clipRect(card.left, card.centerY(), card.right, card.bottom)
            fillR(c, card, rad, col(0x333336))
            c.restore()
            txtS(c, texts[i], card, sz, col(0xF4F4F6), TF_COND, AC, VM)
            ln(c, card.left, card.centerY(), card.right, card.centerY(), col(0x131315), ch * 0.022f, false)
            val hw = cw * 0.035f
            val hh = ch * 0.07f
            fillR(c, RectF(card.left - hw, card.centerY() - hh, card.left + hw, card.centerY() + hh), hw * 0.6f, col(0x1A1A1C))
            fillR(c, RectF(card.right - hw, card.centerY() - hh, card.right + hw, card.centerY() + hh), hw * 0.6f, col(0x1A1A1C))
            if (i == 0 && !x.h24) {
                val lr = RectF(card.left + cw * 0.09f, card.bottom - ch * 0.2f, card.left + cw * 0.45f, card.bottom - ch * 0.07f)
                txt(c, x.ampm(), lr, col(0x8D8D94), TF_MEDIUM, AL, VM)
            }
        }
    }

    // ------------------------------------------------------------------ Bloque de color
    private fun block(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val hr = x.now.hour
        val bg: Int
        val fg: Int
        val dim: Int
        if (hr in 5..11) {
            bg = col(0xFF3014); fg = col(0x120804); dim = col(0x9B1F0B)
        } else if (hr in 12..19) {
            bg = col(0xFF7F11); fg = col(0x120A02); dim = col(0xA25106)
        } else {
            bg = col(0x050505); fg = col(0xD4D4D8); dim = col(0x56565B)
        }
        fillR(c, full(x), m * 0.28f, bg)
        val pad = m * 0.12f
        if (w / h < 1.35f) {
            val top = RectF(pad, pad * 0.7f, w - pad, h / 2f)
            val bot = RectF(pad, h / 2f, w - pad, h - pad * 0.7f)
            val sz = fitSize("00", top, TF_BOLD)
            txtS(c, x.hh2(), top, sz, fg, TF_BOLD, AC, VM)
            txtS(c, x.mm(), bot, sz, fg, TF_BOLD, AC, VM)
        } else {
            val lw = min(w * 0.18f, h * 0.9f)
            val l1 = RectF(pad, h * 0.2f, pad + lw, h * 0.5f)
            val l2 = RectF(pad, h * 0.5f, pad + lw, h * 0.8f)
            val a: String
            val b: String
            val aOn: Boolean
            if (x.h24) {
                a = x.wd(); b = x.day.toString(); aOn = true
            } else {
                a = "AM"; b = "PM"; aOn = x.now.hour < 12
            }
            val ls = min(fitSize("AM", l1, TF_MEDIUM), fitSize("AM", l2, TF_MEDIUM))
            txtS(c, a, l1, ls, if (aOn) fg else dim, TF_MEDIUM, AL, VM)
            txtS(c, b, l2, ls, if (aOn && !x.h24) dim else if (x.h24) dim else fg, TF_MEDIUM, AL, VM)
            val tr = RectF(pad + lw + pad * 0.3f, h * 0.1f, w - pad, h * 0.9f)
            txt(c, x.time(), tr, fg, TF_SANS, AR, VM)
        }
    }

    // ------------------------------------------------------------------ Pixel / matriz de puntos
    private fun pixel(x: Ctx, c: Canvas, bg: Int, on: Int, off: Int, fg: Int) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        fillR(c, full(x), m * 0.26f, bg)
        val pad = m * 0.09f
        val area = inset(full(x), pad)
        if (w / h < 1.35f) {
            val lw = area.width() * 0.5f
            val l = RectF(area.left, area.top, area.left + lw, area.bottom)
            val g = RectF(area.left + lw + pad * 0.4f, area.top, area.right, area.bottom)
            txt(c, x.mon() + ".", RectF(l.left, l.top, l.right, l.top + l.height() * 0.2f), fg, TF_MEDIUM, AL, VM)
            txt(c, x.day.toString(), RectF(l.left, l.top + l.height() * 0.22f, l.right, l.top + l.height() * 0.74f), fg, TF_BLACK, AL, VM)
            txt(c, x.wd(true), RectF(l.left, l.top + l.height() * 0.78f, l.right, l.bottom), fg, TF_MEDIUM, AL, VM)
            dots(c, g, listOf(x.hh2(), x.mm()), on, off)
        } else {
            val dateW = if (w / h > 3.2f) 0f else min(area.width() * 0.3f, area.height() * 1.5f)
            if (dateW > 0f) {
                txt(c, x.wd(), RectF(area.left, area.top, area.left + dateW, area.centerY()), fg, TF_MEDIUM, AL, VM)
                txt(c, x.day.toString() + " " + x.mon(), RectF(area.left, area.centerY(), area.left + dateW, area.bottom), fg, TF_MEDIUM, AL, VM)
            }
            val g = RectF(area.left + dateW, area.top, area.right, area.bottom)
            dots(c, g, listOf(x.hh2() + ":" + x.mm()), on, off)
        }
    }

    // ------------------------------------------------------------------ Tarjeta de fecha clara
    private fun datecard(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val fg = col(0x232320)
        val mute = col(0x7C7B74)
        fillR(c, full(x), m * 0.2f, col(0xE9E8E3))
        val pad = m * 0.09f
        val area = inset(full(x), pad)
        val wide = w / h >= 1.5f
        val l = if (wide) RectF(area.left, area.top, area.left + area.width() * 0.56f, area.bottom) else area
        val bottomReserve = if (wide) 0f else l.height() * 0.18f
        txt(c, x.wd(true), RectF(l.left, l.top, l.right, l.top + l.height() * 0.14f), mute, TF_MEDIUM, AL, VM)
        txt(c, x.day.toString(), RectF(l.left, l.top + l.height() * 0.17f, l.right, l.top + l.height() * 0.6f), fg, TF_MEDIUM, AL, VM)
        txt(c, x.mon().uppercase(x.locale), RectF(l.left, l.top + l.height() * 0.62f, l.right, l.bottom - bottomReserve), fg, TF_MEDIUM, AL, VM)
        if (wide) {
            val lx = l.right + pad * 0.5f
            ln(c, lx, area.top + area.height() * 0.1f, lx, area.bottom - area.height() * 0.1f, withAlpha(fg, 0.35f), m * 0.012f, false)
            val r = RectF(lx + pad * 0.7f, area.top, area.right, area.bottom)
            val rh = r.height() / 2f
            val rows = listOf(Pair(x.time(), x.localCity), Pair(x.time(x.other), x.otherCity))
            for (i in 0..1) {
                val top = r.top + i * rh
                txt(c, rows[i].first, RectF(r.left, top + rh * 0.04f, r.right, top + rh * 0.64f), fg, TF_MEDIUM, AL, VM)
                txt(c, rows[i].second, RectF(r.left, top + rh * 0.66f, r.right, top + rh * 0.92f), mute, TF_MEDIUM, AL, VM)
            }
        } else {
            val tr = RectF(area.right - area.width() * 0.5f, area.bottom - area.height() * 0.16f, area.right, area.bottom)
            txt(c, x.time(), tr, fg, TF_MEDIUM, AR, VM)
        }
    }

    // ------------------------------------------------------------------ Tarjeta de fecha de color (por día)
    private val PAL: List<Pair<Int, Int>> = listOf(
        Pair(0xB9B1D6, 0x433A6B), // lunes
        Pair(0xD99AA7, 0x5A2330), // martes
        Pair(0x9ED0CC, 0x0F5551), // miércoles
        Pair(0xE8B96B, 0x5A3B0A), // jueves
        Pair(0xC6D49A, 0x3F4D14), // viernes
        Pair(0xA7C4E8, 0x173E6B), // sábado
        Pair(0xF0A98A, 0x6B2A10)  // domingo
    )

    private fun datecolor(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val pal = PAL[x.now.dayOfWeek.value - 1]
        val bg = col(pal.first)
        val fg = col(pal.second)
        fillR(c, full(x), m * 0.24f, bg)
        val pad = m * 0.1f
        val area = inset(full(x), pad)
        if (w / h >= 1.5f) {
            val l = RectF(area.left, area.top, area.left + area.width() * 0.46f, area.bottom)
            txt(c, x.day.toString(), RectF(l.left, l.top, l.right, l.top + l.height() * 0.68f), fg, TF_MEDIUM, AL, VM)
            txt(c, x.mon().uppercase(x.locale), RectF(l.left, l.top + l.height() * 0.7f, l.right, l.bottom), fg, TF_MEDIUM, AL, VM)
            val r = RectF(area.left + area.width() * 0.5f, area.top, area.right, area.bottom)
            txt(c, x.wd(true), RectF(r.left, r.top, r.right, r.top + r.height() * 0.26f), withAlpha(fg, 0.8f), TF_MEDIUM, AR, VM)
            txt(c, x.time(), RectF(r.left, r.top + r.height() * 0.3f, r.right, r.top + r.height() * 0.86f), fg, TF_MEDIUM, AR, VM)
        } else {
            txt(c, x.wd(true), RectF(area.left, area.top, area.right, area.top + area.height() * 0.14f), withAlpha(fg, 0.8f), TF_MEDIUM, AL, VM)
            txt(c, x.day.toString(), RectF(area.left, area.top + area.height() * 0.17f, area.right, area.top + area.height() * 0.6f), fg, TF_MEDIUM, AL, VM)
            txt(c, x.mon().uppercase(x.locale), RectF(area.left, area.top + area.height() * 0.62f, area.right, area.top + area.height() * 0.8f), fg, TF_MEDIUM, AL, VM)
            val tr = RectF(area.right - area.width() * 0.5f, area.bottom - area.height() * 0.17f, area.right, area.bottom)
            pillText(c, tr, x.time(), withAlpha(fg, 0.16f), fg)
        }
    }

    // ------------------------------------------------------------------ Neón
    private fun neon(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val neon = col(0x34F4FF)
        fillR(c, full(x), m * 0.28f, col(0x060608))
        strokeR(c, inset(full(x), m * 0.01f), m * 0.27f, withAlpha(neon, 0.18f), m * 0.02f)
        val pad = m * 0.13f
        val area = inset(full(x), pad, pad * 0.9f)
        val showLabel = h >= w * 0.4f
        val tr: RectF
        if (showLabel) {
            txt(c, x.wd(true) + " " + x.day + " " + x.mon(), RectF(area.left, area.top, area.right, area.top + area.height() * 0.2f), withAlpha(neon, 0.6f), TF_MEDIUM, AC, VM)
            tr = RectF(area.left, area.top + area.height() * 0.26f, area.right, area.bottom)
        } else {
            tr = area
        }
        txt(c, x.time(), tr, neon, TF_MEDIUM, AC, VM, glow = 0.16f)
    }

    // ------------------------------------------------------------------ Brutalista
    private fun brutal(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val card = col(0xDDDDDA)
        val ink = col(0x0B0B0B)
        val mute = col(0x6B6B68)
        val accent = col(0xB5562A)
        fillR(c, full(x), m * 0.2f, col(0x0A0A0A))
        val g = m * 0.03f
        val area = inset(full(x), g * 1.5f)
        val rTime: RectF
        val rBat: RectF
        val rDate: RectF
        if (w / h >= 1.5f) {
            val split = area.width() * 0.55f
            rTime = RectF(area.left, area.top, area.left + split - g / 2f, area.bottom)
            rBat = RectF(rTime.right + g, area.top, area.right, area.centerY() - g / 2f)
            rDate = RectF(rBat.left, area.centerY() + g / 2f, area.right, area.bottom)
        } else {
            val usable = area.height() - 2 * g
            val ht = usable * 0.42f
            val hb = usable * 0.29f
            rTime = RectF(area.left, area.top, area.right, area.top + ht)
            rBat = RectF(area.left, rTime.bottom + g, area.right, rTime.bottom + g + hb)
            rDate = RectF(area.left, rBat.bottom + g, area.right, area.bottom)
        }
        val rad = m * 0.07f
        // Hora
        fillR(c, rTime, rad, card)
        var p = rTime.height() * 0.1f
        txt(c, "Hora", RectF(rTime.left + p, rTime.top + p, rTime.right - p, rTime.top + rTime.height() * 0.24f), mute, TF_MEDIUM, AL, VM)
        txt(c, x.time(), RectF(rTime.left + p, rTime.top + rTime.height() * 0.28f, rTime.right - p, rTime.bottom - p), ink, TF_MEDIUM, AL, VM)
        // Batería
        fillR(c, rBat, rad, card)
        batteryCard(c, rBat, x.battery, ink, mute)
        // Fecha
        fillR(c, rDate, rad, card)
        p = rDate.height() * 0.1f
        txt(c, x.wd(true), RectF(rDate.left + p, rDate.top + p, rDate.right - p * 3f, rDate.top + rDate.height() * 0.34f), mute, TF_MEDIUM, AL, VM)
        txt(c, x.day.toString() + " " + x.mon(true).lowercase(x.locale), RectF(rDate.left + p, rDate.top + rDate.height() * 0.38f, rDate.right - p, rDate.bottom - p), ink, TF_MEDIUM, AL, VM)
        disc(c, rDate.right - p * 1.6f, rDate.top + p * 1.6f, rDate.height() * 0.07f, accent)
    }

    private fun batteryCard(c: Canvas, r: RectF, pct: Int, ink: Int, mute: Int) {
        val p = r.height() * 0.1f
        val tr: RectF
        if (r.width() / r.height() > 2.1f) {
            val lw = r.width() * 0.42f
            txt(c, "Batería", RectF(r.left + p, r.top + p, r.left + lw, r.top + r.height() * 0.3f), mute, TF_MEDIUM, AL, VM)
            txt(c, "$pct%", RectF(r.left + p, r.top + r.height() * 0.34f, r.left + lw, r.bottom - p), ink, TF_MEDIUM, AL, VM)
            tr = RectF(r.left + r.width() * 0.46f, r.top + p * 1.3f, r.right - p, r.bottom - p * 1.3f)
        } else {
            txt(c, "Batería", RectF(r.left + p, r.top + p, r.right - p, r.top + r.height() * 0.26f), mute, TF_MEDIUM, AL, VM)
            txt(c, "$pct%", RectF(r.left + p, r.top + r.height() * 0.28f, r.left + r.width() * 0.5f, r.top + r.height() * 0.64f), ink, TF_MEDIUM, AL, VM)
            tr = RectF(r.left + p, r.top + r.height() * 0.68f, r.right - p, r.bottom - p)
        }
        val n = 20
        val filled = (pct / 100f * n).roundToInt()
        val tw = tr.width() / n
        for (i in 0 until n) {
            val cx = tr.left + i * tw + tw / 2f
            ln(c, cx, tr.top, cx, tr.bottom, if (i < filled) ink else withAlpha(mute, 0.55f), tw * 0.38f, false)
        }
    }

    // ------------------------------------------------------------------ Suizo (cuadrícula tipo aeropuerto)
    private fun swissWide(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val dark = col(0x262626)
        val orange = col(0xFF4A14)
        val green = col(0x12C060)
        val cream = col(0xEDEDE8)
        fillR(c, full(x), m * 0.16f, col(0xE6E6E1))
        val g = m * 0.04f
        val area = inset(full(x), g * 1.2f)
        val aw = area.width()
        val b1 = RectF(area.left, area.top, area.left + aw * 0.40f, area.bottom)
        val b2 = RectF(b1.right + g, area.top, b1.right + g + aw * 0.27f, area.bottom)
        val b3 = RectF(b2.right + g, area.top, area.right, area.bottom)
        val r0 = g * 1.3f

        // Bloque 1: cabecera naranja + cuerpo oscuro
        val hh = b1.height() * 0.26f
        val head = RectF(b1.left, b1.top, b1.right, b1.top + hh)
        fillR(c, head, r0, orange)
        val hp = hh * 0.18f
        txt(c, x.localCity, RectF(head.left + hp * 1.5f, head.top + hp, head.centerX(), head.bottom - hp), cream, TF_MEDIUM, AL, VM)
        txt(c, x.wd() + " " + x.day, RectF(head.centerX(), head.top + hp, head.right - hp * 1.5f, head.bottom - hp), cream, TF_MEDIUM, AR, VM)
        val body = RectF(b1.left, head.bottom + g * 0.5f, b1.right, b1.bottom)
        fillR(c, body, r0, dark)
        val bp = body.height() * 0.09f
        txt(c, x.time(), RectF(body.left + bp * 1.4f, body.top + bp, body.right - bp * 1.4f, body.top + body.height() * 0.58f), cream, TF_MEDIUM, AL, VM)
        val rowH = body.height() * 0.17f
        val ry1 = body.top + body.height() * 0.64f
        val ry2 = ry1 + rowH + bp * 0.4f
        val mid = body.left + body.width() * 0.56f
        val mute = col(0x9A9A96)
        txt(c, x.otherCity, RectF(body.left + bp * 1.4f, ry1, mid, ry1 + rowH), mute, TF_MEDIUM, AL, VM)
        txt(c, x.time(x.other), RectF(mid, ry1, body.right - bp * 1.4f, ry1 + rowH), cream, TF_MEDIUM, AR, VM)
        txt(c, x.wd(true), RectF(body.left + bp * 1.4f, ry2, mid, ry2 + rowH), mute, TF_MEDIUM, AL, VM)
        txt(c, x.day.toString() + " " + x.mon(), RectF(mid, ry2, body.right - bp * 1.4f, ry2 + rowH), cream, TF_MEDIUM, AR, VM)

        // Bloque 2: reloj analógico
        fillR(c, b2, r0, dark)
        val cx = b2.centerX()
        val cy = b2.centerY()
        val r = min(b2.width(), b2.height()) * 0.46f
        swissFace(c, x.now, cx, cy, r, cream, green)

        // Bloque 3: calendario del mes
        fillR(c, b3, r0, green)
        val gr = inset(b3, b3.height() * 0.07f)
        val cw = gr.width() / 7f
        val chh = gr.height() / 7f
        val sz = min(chh * 0.6f, cw * 0.62f)
        val ink = col(0x07240F)
        for (i in 1..7) {
            val letter = DayOfWeek.of(i).getDisplayName(TextStyle.NARROW, x.locale).uppercase(x.locale)
            val cell = RectF(gr.left + (i - 1) * cw, gr.top, gr.left + i * cw, gr.top + chh)
            txtS(c, letter, cell, sz, withAlpha(ink, 0.6f), TF_MEDIUM, AC, VM)
        }
        val first = LocalDate.of(x.now.year, x.now.month, 1)
        val offset = first.dayOfWeek.value - 1
        val len = x.now.toLocalDate().lengthOfMonth()
        for (d in 1..len) {
            val idx = offset + d - 1
            val row = 1 + idx / 7
            val colI = idx % 7
            val cell = RectF(gr.left + colI * cw, gr.top + row * chh, gr.left + (colI + 1) * cw, gr.top + (row + 1) * chh)
            if (d == x.day) {
                disc(c, cell.centerX(), cell.centerY(), min(cw, chh) * 0.47f, dark)
                txtS(c, d.toString(), cell, sz, cream, TF_MEDIUM, AC, VM)
            } else {
                txtS(c, d.toString(), cell, sz, ink, TF_MEDIUM, AC, VM)
            }
        }
    }

    private fun swissFace(c: Canvas, t: ZonedDateTime, cx: Float, cy: Float, r: Float, face: Int, accent: Int) {
        val ink = col(0x1E1E1E)
        disc(c, cx, cy, r, face)
        ticks(c, cx, cy, r * 0.97f, col(0x8A8A86), ink, r * 0.04f, r * 0.08f, r * 0.012f, r * 0.03f)
        val probe = RectF(0f, 0f, r * 0.26f, r * 0.22f)
        val sz = fitSize("12", probe, TF_MEDIUM)
        val nr = r * 0.72f
        val labels = listOf("12" to 0, "3" to 90, "6" to 180, "9" to 270)
        for ((s, a) in labels) {
            val p = polar(cx, cy, a.toFloat(), nr)
            txtS(c, s, RectF(p.x - r * 0.13f, p.y - r * 0.11f, p.x + r * 0.13f, p.y + r * 0.11f), sz, ink, TF_MEDIUM, AC, VM)
        }
        disc(c, cx, cy, r * 0.22f, accent)
        hand(c, cx, cy, hourAngle(t), r * 0.5f, 0f, r * 0.1f, ink)
        hand(c, cx, cy, minuteAngle(t), r * 0.8f, 0f, r * 0.075f, ink)
        disc(c, cx, cy, r * 0.06f, ink)
    }

    // ------------------------------------------------------------------ Analógicos
    private fun analogSwiss(x: Ctx, c: Canvas) {
        val m = min(x.w, x.h)
        fillR(c, full(x), m * 0.22f, col(0x262626))
        swissFace(c, x.now, x.w / 2f, x.h / 2f, m * 0.43f, col(0xE9E9E4), col(0x12C060))
    }

    private fun analogOrange(x: Ctx, c: Canvas) {
        val m = min(x.w, x.h)
        val cx = x.w / 2f
        val cy = x.h / 2f
        val r = m * 0.44f
        val ink = col(0x1B0A06)
        fillR(c, full(x), m * 0.24f, col(0x151515))
        disc(c, cx, cy, r, col(0xFF3A14))
        ticks(c, cx, cy, r * 0.97f, ink, ink, r * 0.05f, r * 0.1f, r * 0.012f, r * 0.03f)
        val probe = RectF(0f, 0f, r * 0.3f, r * 0.2f)
        val sz = fitSize("60", probe, TF_MEDIUM)
        val labels = listOf("60" to 0, "15" to 90, "30" to 180, "45" to 270)
        for ((s, a) in labels) {
            val p = polar(cx, cy, a.toFloat(), r * 0.72f)
            txtS(c, s, RectF(p.x - r * 0.16f, p.y - r * 0.1f, p.x + r * 0.16f, p.y + r * 0.1f), sz, ink, TF_MEDIUM, AC, VM)
        }
        txt(c, x.localCity.take(3).uppercase(x.locale), RectF(cx - r * 0.2f, cy + r * 0.22f, cx + r * 0.2f, cy + r * 0.38f), withAlpha(ink, 0.85f), TF_MEDIUM, AC, VM)
        hand(c, cx, cy, hourAngle(x.now), r * 0.5f, r * 0.08f, r * 0.075f, col(0xFFFFFF))
        hand(c, cx, cy, minuteAngle(x.now), r * 0.8f, r * 0.12f, r * 0.05f, col(0xFFFFFF))
        disc(c, cx, cy, r * 0.06f, col(0xFFFFFF))
    }

    private fun analogNight(x: Ctx, c: Canvas) {
        val m = min(x.w, x.h)
        val cx = x.w / 2f
        val cy = x.h / 2f
        val r = m * 0.44f
        val green = col(0x3DFF8A)
        fillR(c, full(x), m * 0.24f, col(0x000000))
        ring(c, cx, cy, r, col(0x2A2A2E), r * 0.02f)
        ticks(c, cx, cy, r * 0.94f, col(0x5A5A60), col(0xE8E8EA), r * 0.04f, r * 0.1f, r * 0.012f, r * 0.03f)
        txt(c, x.wd() + " " + x.day, RectF(cx - r * 0.3f, cy + r * 0.34f, cx + r * 0.3f, cy + r * 0.5f), col(0x8A8A90), TF_MEDIUM, AC, VM)
        hand(c, cx, cy, hourAngle(x.now), r * 0.5f, r * 0.1f, r * 0.075f, green)
        hand(c, cx, cy, minuteAngle(x.now), r * 0.8f, r * 0.12f, r * 0.05f, green)
        disc(c, cx, cy, r * 0.07f, col(0x000000))
        ring(c, cx, cy, r * 0.07f, green, r * 0.025f)
    }

    private fun analogMono(x: Ctx, c: Canvas) {
        val m = min(x.w, x.h)
        val cx = x.w / 2f
        val cy = x.h / 2f
        val r = m * 0.5f
        val ink = col(0x1C1C1C)
        disc(c, cx, cy, r, col(0xF4F3EF))
        ticks(c, cx, cy, r * 0.93f, ink, ink, r * 0.04f, r * 0.09f, r * 0.012f, r * 0.035f, false)
        txt(c, x.day.toString(), RectF(cx - r * 0.16f, cy + r * 0.38f, cx + r * 0.16f, cy + r * 0.56f), col(0x6A6A66), TF_MEDIUM, AC, VM)
        hand(c, cx, cy, hourAngle(x.now), r * 0.48f, r * 0.08f, r * 0.075f, ink)
        hand(c, cx, cy, minuteAngle(x.now), r * 0.78f, r * 0.1f, r * 0.055f, ink)
        disc(c, cx, cy, r * 0.07f, col(0xFF4A14))
    }

    private fun analogPill(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        fillR(c, full(x), h / 2f, col(0x0E0E10))
        val ar = h * 0.42f
        val cx = h * 0.5f
        val cy = h / 2f
        disc(c, cx, cy, ar, col(0x232327))
        ticks(c, cx, cy, ar * 0.95f, col(0x8A8A90), col(0x8A8A90), ar * 0.14f, ar * 0.14f, ar * 0.05f, ar * 0.05f, false)
        hand(c, cx, cy, hourAngle(x.now), ar * 0.5f, 0f, ar * 0.09f, col(0xFFFFFF))
        hand(c, cx, cy, minuteAngle(x.now), ar * 0.78f, 0f, ar * 0.07f, col(0xFFFFFF))
        disc(c, cx, cy, ar * 0.08f, col(0xFF4A3D))
        val tr = RectF(h * 1.05f, h * 0.14f, w - h * 0.4f, h * 0.86f)
        val l1 = RectF(tr.left, tr.top, tr.right, tr.centerY())
        val l2 = RectF(tr.left, tr.centerY(), tr.right, tr.bottom)
        val s1 = x.wd() + ","
        val s2 = x.day.toString() + " " + x.mon()
        val sz = min(fitSize(s1, l1, TF_BOLD), fitSize(s2, l2, TF_BOLD))
        txtS(c, s1, l1, sz, col(0xFFFFFF), TF_BOLD, AL, VM)
        txtS(c, s2, l2, sz, col(0xFFFFFF), TF_BOLD, AL, VM)
    }

    // ------------------------------------------------------------------ Reloj dual
    private fun dual(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        val path = Path()
        path.addRoundRect(full(x), m * 0.26f, m * 0.26f, Path.Direction.CW)
        val horiz = w / h >= 1.8f
        val a: RectF
        val b: RectF
        if (horiz) {
            a = RectF(0f, 0f, w / 2f, h)
            b = RectF(w / 2f, 0f, w, h)
        } else {
            a = RectF(0f, 0f, w, h / 2f)
            b = RectF(0f, h / 2f, w, h)
        }
        c.save()
        c.clipPath(path)
        fillR(c, a, 0f, col(0xA6D3F5))
        fillR(c, b, 0f, col(0x1B0F6E))
        c.restore()
        dualHalf(c, a, x.localCity, x.time(), if (x.h24) "" else x.ampm(), col(0x0B1B2B))
        dualHalf(c, b, x.otherCity, x.time(x.other), if (x.h24) "" else x.ampm(x.other), col(0xFFFFFF))
    }

    private fun dualHalf(c: Canvas, r: RectF, city: String, time: String, tag: String, fg: Int) {
        val p = min(r.width(), r.height()) * 0.1f
        val left = r.left + p * 1.4f
        val right = r.right - p * 1.4f
        val lab = RectF(left, r.top + p, right, r.top + r.height() * 0.3f)
        if (tag.isEmpty()) {
            txt(c, city, lab, withAlpha(fg, 0.75f), TF_MEDIUM, AL, VM)
        } else {
            txt(c, city, RectF(lab.left, lab.top, lab.centerX() + lab.width() * 0.1f, lab.bottom), withAlpha(fg, 0.75f), TF_MEDIUM, AL, VM)
            txt(c, tag, RectF(lab.centerX() + lab.width() * 0.2f, lab.top, lab.right, lab.bottom), withAlpha(fg, 0.75f), TF_MEDIUM, AR, VM)
        }
        txt(c, time, RectF(left, r.top + r.height() * 0.32f, right, r.bottom - p * 1.2f), fg, TF_BOLD, AL, VM)
    }

    // ------------------------------------------------------------------ Combo analógico + digital
    private fun combo(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        gradR(c, full(x), m * 0.24f, col(0x151A3A), col(0x4A2250), true)
        val pad = m * 0.1f
        val ar = min(h * 0.4f, w * 0.3f)
        val cx = pad + ar
        val cy = h / 2f
        disc(c, cx, cy, ar, withAlpha(col(0x05060F), 0.5f))
        ring(c, cx, cy, ar, withAlpha(col(0xFFFFFF), 0.2f), ar * 0.02f)
        ticks(c, cx, cy, ar * 0.94f, withAlpha(col(0xFFFFFF), 0.4f), col(0xFFFFFF), ar * 0.04f, ar * 0.1f, ar * 0.012f, ar * 0.03f)
        hand(c, cx, cy, hourAngle(x.now), ar * 0.5f, ar * 0.08f, ar * 0.07f, col(0xFFFFFF))
        hand(c, cx, cy, minuteAngle(x.now), ar * 0.8f, ar * 0.1f, ar * 0.05f, col(0xFF8A3D))
        disc(c, cx, cy, ar * 0.06f, col(0xFF8A3D))
        val rx = cx + ar + pad
        val rr = w - pad
        txt(c, x.time(), RectF(rx, h * 0.12f, rr, h * 0.6f), col(0xFFFFFF), TF_MEDIUM, AL, VM)
        txt(c, x.wd(true) + ", " + x.day + " " + x.mon(), RectF(rx, h * 0.63f, rr, h * 0.79f), withAlpha(col(0xFFFFFF), 0.72f), TF_MEDIUM, AL, VM)
        val bar = RectF(rx, h * 0.855f, rr, h * 0.855f + h * 0.05f)
        fillR(c, bar, bar.height() / 2f, withAlpha(col(0xFFFFFF), 0.2f))
        val frac = (x.battery / 100f).coerceIn(0.02f, 1f)
        fillR(c, RectF(bar.left, bar.top, bar.left + bar.width() * frac, bar.bottom), bar.height() / 2f, if (x.charging) col(0x4DE38A) else col(0xFF8A3D))
    }

    // ------------------------------------------------------------------ Mosaico de tarjetas
    private fun tiles(x: Ctx, c: Canvas) {
        val w = x.w
        val h = x.h
        val m = min(w, h)
        fillR(c, full(x), m * 0.26f, col(0x050505))
        val g = m * 0.035f
        val area = inset(full(x), g * 1.4f)
        val rad = m * 0.16f
        val ink = col(0x0A0A0A)
        // Tarjeta grande: hora
        val big = RectF(area.left, area.top, area.left + area.width() * 0.58f, area.bottom)
        fillR(c, big, rad, col(0x5BB8FF))
        var p = big.height() * 0.1f
        txt(c, x.wd() + ", " + x.day + " " + x.mon(), RectF(big.left + p, big.top + p, big.right - p, big.top + big.height() * 0.22f), withAlpha(ink, 0.8f), TF_MEDIUM, AL, VM)
        txt(c, x.time(), RectF(big.left + p, big.top + big.height() * 0.26f, big.right - p, big.bottom - big.height() * 0.24f), ink, TF_LIGHT, AL, VM)
        txt(c, x.localCity, RectF(big.left + p, big.bottom - big.height() * 0.2f, big.right - p, big.bottom - p), withAlpha(ink, 0.8f), TF_MEDIUM, AL, VM)
        // Derecha
        val rx = big.right + g
        val topH = (area.height() - g) * 0.46f
        val half = (area.right - rx - g) / 2f
        val t1 = RectF(rx, area.top, rx + half, area.top + topH)
        val t2 = RectF(rx + half + g, area.top, area.right, area.top + topH)
        val t3 = RectF(rx, t1.bottom + g, area.right, area.bottom)
        val srad = rad * 0.7f
        // Fecha naranja
        fillR(c, t1, srad, col(0xFF8F1F))
        p = t1.height() * 0.12f
        txt(c, x.wd(), RectF(t1.left + p, t1.top + p, t1.right - p, t1.centerY()), ink, TF_MEDIUM, AL, VM)
        txt(c, x.day.toString(), RectF(t1.left + p, t1.centerY(), t1.right - p, t1.bottom - p), ink, TF_MEDIUM, AL, VM)
        // Batería
        fillR(c, t2, srad, col(0x0C0C0E))
        strokeR(c, t2, srad, col(0x2A2A2E), m * 0.01f)
        val bcx = t2.centerX()
        val bcy = t2.centerY()
        val br = min(t2.width(), t2.height()) * 0.33f
        val sw = br * 0.28f
        val tp = newPaint(col(0x2E2E32), Paint.Style.STROKE)
        tp.strokeWidth = sw
        c.drawCircle(bcx, bcy, br, tp)
        val pp = newPaint(if (x.charging) col(0x4DE38A) else col(0xFFFFFF), Paint.Style.STROKE)
        pp.strokeWidth = sw
        pp.strokeCap = Paint.Cap.ROUND
        c.drawArc(RectF(bcx - br, bcy - br, bcx + br, bcy + br), -90f, 360f * x.battery / 100f, false, pp)
        txt(c, x.battery.toString(), RectF(bcx - br * 0.6f, bcy - br * 0.4f, bcx + br * 0.6f, bcy + br * 0.4f), col(0xFFFFFF), TF_MEDIUM, AC, VM)
        // Segundo huso
        fillR(c, t3, srad, col(0xFF3014))
        p = t3.height() * 0.12f
        val ah = t3.height() * 0.42f
        val acx = t3.right - p - ah
        val acy = t3.centerY()
        val tx = RectF(t3.left + p, t3.top + p, acx - ah - p * 0.5f, t3.bottom - p)
        val dk = col(0x1A0803)
        txt(c, x.otherCity, RectF(tx.left, tx.top, tx.right, tx.top + tx.height() * 0.4f), dk, TF_BOLD, AL, VM)
        txt(c, x.time(x.other), RectF(tx.left, tx.top + tx.height() * 0.46f, tx.right, tx.bottom), dk, TF_MEDIUM, AL, VM)
        ticks(c, acx, acy, ah, withAlpha(dk, 0.6f), dk, ah * 0.07f, ah * 0.14f, ah * 0.025f, ah * 0.05f)
        hand(c, acx, acy, hourAngle(x.other), ah * 0.5f, 0f, ah * 0.1f, col(0xFFFFFF))
        hand(c, acx, acy, minuteAngle(x.other), ah * 0.78f, 0f, ah * 0.07f, col(0xFFFFFF))
        disc(c, acx, acy, ah * 0.08f, dk)
    }
}
