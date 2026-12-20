#!/usr/bin/env python3
"""Genera todos los widgets (layouts, drawables, XML de provider, manifest, Providers.kt).
Los relojes son vistas NATIVAS (TextClock / AnalogClock): las actualiza el sistema, la app no gasta batería.
Uso: python3 tools/gen.py"""
import math
import os
import re
import shutil
import textwrap

BASE = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
MAIN = os.path.join(BASE, "app", "src", "main")
RES = os.path.join(MAIN, "res")
KT = os.path.join(MAIN, "java", "com", "gonzalowebdev", "reloj")

# ------------------------------------------------------------------ paleta (una sola para todo)
INK = "#111112"
PAPER = "#E9E7E1"
ORANGE = "#FF5A1F"
GREEN = "#19C26B"
NIGHT = "#0B0B0C"

F_COND_L = "@font/barlow_condensed_light"
F_COND_M = "@font/barlow_condensed_medium"
F_COND_SB = "@font/barlow_condensed_semibold"
F_COND_B = "@font/barlow_condensed_bold"
F_BAR_R = "@font/barlow_regular"
F_BAR_M = "@font/barlow_medium"
F_BAR_SB = "@font/barlow_semibold"
F_MONO = "@font/dm_mono_medium"

# ------------------------------------------------------------------ helpers XML
drawables = {}   # nombre -> xml
layouts = {}     # nombre -> xml


def node(tag, attrs, kids=()):
    s = "<" + tag
    for k, v in attrs.items():
        s += '\n    %s="%s"' % (k, v)
    if kids:
        s += ">\n" + textwrap.indent("\n".join(kids), "    ") + "\n</" + tag + ">"
    else:
        s += " />"
    return s


def dp(v):
    return v if isinstance(v, str) else "%gdp" % v


def box(t):
    if t is None:
        return None
    if isinstance(t, (int, float)):
        return (t, t, t, t)
    if len(t) == 2:
        return (t[0], t[1], t[0], t[1])
    return t


def common(w, h, wt=None, lg=None, mg=None, pad=None, bg=None, g=None, id=None):
    d = {}
    if id:
        d["android:id"] = "@+id/" + id
    d["android:layout_width"] = w
    d["android:layout_height"] = h
    if wt is not None:
        d["android:layout_weight"] = str(wt)
    if lg:
        d["android:layout_gravity"] = lg
    m = box(mg)
    if m:
        for k, v in zip(("Start", "Top", "End", "Bottom"), m):
            if v:
                d["android:layout_margin" + k] = dp(v)
    p = box(pad)
    if p:
        for k, v in zip(("Start", "Top", "End", "Bottom"), p):
            d["android:padding" + k] = dp(v)
    if bg:
        d["android:background"] = "@drawable/" + bg if not bg.startswith("#") else bg
    if g:
        d["android:gravity"] = g
    return d


def dims(o, wt, w=None, h=None):
    """Dimensiones de un hijo según el contenedor ('v' vertical, 'h' horizontal, 'f' frame)."""
    if o == "v":
        return (w or "match_parent", h or "0dp") if wt is not None else (w or "match_parent", h or "wrap_content")
    if o == "h":
        return (w or "0dp", h or "match_parent") if wt is not None else (w or "wrap_content", h or "match_parent")
    return (w or "match_parent", h or "match_parent")


def VL(kids, w="match_parent", h="match_parent", **kw):
    d = common(w, h, **kw)
    d["android:orientation"] = "vertical"
    return node("LinearLayout", d, kids)


def HL(kids, w="match_parent", h="match_parent", **kw):
    d = common(w, h, **kw)
    d["android:orientation"] = "horizontal"
    return node("LinearLayout", d, kids)


def FR(kids, w="match_parent", h="match_parent", **kw):
    return node("FrameLayout", common(w, h, **kw), kids)


def VIEW(w, h, bg, **kw):
    return node("FrameLayout", common(w, h, bg=bg, **kw))


AUTO = {
    "android:autoSizeTextType": "uniform",
    "android:autoSizeMinTextSize": "6sp",
    "android:autoSizeMaxTextSize": "240sp",
    "android:autoSizeStepGranularity": "1sp",
}


def text_attrs(d, font, color, g, size, caps, shadow):
    d["android:fontFamily"] = font
    d["android:textColor"] = color
    d["android:gravity"] = g
    d["android:includeFontPadding"] = "false"
    d["android:maxLines"] = "1"
    if size:
        d["android:textSize"] = "%gsp" % size
    else:
        d.update(AUTO)
    if caps:
        d["android:textAllCaps"] = "true"
    if shadow:
        d["android:shadowColor"] = shadow[0]
        d["android:shadowRadius"] = str(shadow[1])
        d["android:shadowDx"] = "0"
        d["android:shadowDy"] = "0"


def TC(fmt, font, color, o="f", wt=None, g="center", size=None, caps=False, shadow=None, id=None,
       tz=None, w=None, h=None, **kw):
    w, h = dims(o, wt, w, h)
    d = common(w, h, wt=wt, id=id, **kw)
    f12, f24 = (fmt, fmt) if isinstance(fmt, str) else fmt
    d["android:format12Hour"] = f12
    d["android:format24Hour"] = f24
    if tz:
        d["android:timeZone"] = tz
    text_attrs(d, font, color, g, size, caps, shadow)
    return node("TextClock", d)


def TV(text, font, color, o="f", wt=None, g="center", size=None, caps=False, shadow=None, id=None,
       w=None, h=None, alpha=None, **kw):
    w, h = dims(o, wt, w, h)
    d = common(w, h, wt=wt, id=id, **kw)
    d["android:text"] = text
    text_attrs(d, font, color, g, size, caps, shadow)
    return node("TextView", d)


def ANALOG(dial, hh, hm, **kw):
    d = common("match_parent", "match_parent", **kw)
    d["android:dial"] = "@drawable/" + dial
    d["android:hand_hour"] = "@drawable/" + hh
    d["android:hand_minute"] = "@drawable/" + hm
    return node("AnalogClock", d)


def ROOT(kids, bg, pad=None):
    d = {"xmlns:android": "http://schemas.android.com/apk/res/android"}
    d.update(common("match_parent", "match_parent", id="root", bg=bg, pad=pad))
    return node("FrameLayout", d, kids)


def argb(rgb, a):
    return "#%02X%s" % (int(a * 255), rgb.lstrip("#"))


# ------------------------------------------------------------------ drawables
def shape(name, solid=None, r=None, corners=None, stroke=None, grad=None, oval=False):
    kids = []
    if grad:
        kids.append(node("gradient", {"android:startColor": grad[0], "android:endColor": grad[1], "android:angle": str(grad[2])}))
    elif solid:
        kids.append(node("solid", {"android:color": solid}))
    if stroke:
        kids.append(node("stroke", {"android:width": dp(stroke[0]), "android:color": stroke[1]}))
    if corners:
        a = {}
        for k, v in zip(("topLeft", "topRight", "bottomRight", "bottomLeft"), corners):
            a["android:%sRadius" % k] = dp(v)
        kids.append(node("corners", a))
    elif r is not None and not oval:
        kids.append(node("corners", {"android:radius": dp(r)}))
    attrs = {"xmlns:android": "http://schemas.android.com/apk/res/android",
             "android:shape": "oval" if oval else "rectangle"}
    drawables[name] = '<?xml version="1.0" encoding="utf-8"?>\n' + node("shape", attrs, kids) + "\n"


def vector(name, paths):
    attrs = {"xmlns:android": "http://schemas.android.com/apk/res/android",
             "android:width": "400dp", "android:height": "400dp",
             "android:viewportWidth": "200", "android:viewportHeight": "200"}
    drawables[name] = '<?xml version="1.0" encoding="utf-8"?>\n' + node("vector", attrs, paths) + "\n"


def vpath(data, fill=None, stroke=None, sw=None, cap="butt"):
    a = {"android:pathData": data}
    a["android:fillColor"] = fill if fill else "#00000000"
    if stroke:
        a["android:strokeColor"] = stroke
        a["android:strokeWidth"] = str(sw)
        a["android:strokeLineCap"] = cap
    return node("path", a)


def circle(r, cx=100, cy=100):
    return "M%g,%gm-%g,0a%g,%g 0 1,1 %g,0a%g,%g 0 1,1 -%g,0" % (cx, cy, r, r, r, 2 * r, r, r, 2 * r)


def tick_data(kind, r_out=93, minor=7, major=14):
    """kind: 'minor' | 'five' | 'quarter'"""
    out = []
    for i in range(60):
        q = i % 15 == 0
        f = i % 5 == 0
        if kind == "minor" and f:
            continue
        if kind == "five" and (not f or q):
            continue
        if kind == "quarter" and not q:
            continue
        ln = minor if kind == "minor" else major
        a = math.radians(i * 6 - 90)
        x1, y1 = 100 + r_out * math.cos(a), 100 + r_out * math.sin(a)
        x2, y2 = 100 + (r_out - ln) * math.cos(a), 100 + (r_out - ln) * math.sin(a)
        out.append("M%.2f,%.2fL%.2f,%.2f" % (x1, y1, x2, y2))
    return "".join(out)


def hands(prefix, color, hub_fill=None, hub_stroke=None, hw=9, mw=6):
    vector(prefix + "_h", [vpath("M100,114L100,58", stroke=color, sw=hw, cap="round")])
    mp = [vpath("M100,116L100,24", stroke=color, sw=mw, cap="round")]
    if hub_fill:
        mp.append(vpath(circle(7), fill=hub_fill, stroke=hub_stroke, sw=2.5 if hub_stroke else None))
    vector(prefix + "_m", mp)


# ------------------------------------------------------------------ diseños
widgets = []   # (id, grupo, etiqueta, wc, hc, descripción, zones)


def reg(wid, group, wc, hc, desc, xml, zones=False):
    layouts["w_" + wid] = '<?xml version="1.0" encoding="utf-8"?>\n' + xml + "\n"
    widgets.append((wid, group, "%s %d×%d" % (group, wc, hc), wc, hc, desc, zones))


def design_flip():
    shape("flip_bg", solid="#2A2A2D", r=26, stroke=(1.5, "#5E5E64"))
    shape("flip_top", solid="#3D3D41", corners=(10, 10, 0, 0))
    shape("flip_bot", solid="#323235", corners=(0, 0, 10, 10))
    shape("flip_hinge", solid="#18181A", r=2)

    def card(fmt, left, small):
        kids = [
            VL([VIEW("match_parent", "0dp", "flip_top", wt=1), VIEW("match_parent", "0dp", "flip_bot", wt=1)]),
            TC(fmt, F_COND_SB, "#F4F4F6", pad=(5, 4, 5, 2) if small else (4, 3, 4, 1)),
            VIEW("match_parent", "1.5dp", "#111113", lg="center_vertical"),
        ]
        if not small:
            kids.append(VIEW("5dp", "16dp", "flip_hinge", lg="start|center_vertical" if left else "end|center_vertical"))
        return FR(kids, w="0dp", wt=1, mg=(0, 0, 3, 0) if left else (3, 0, 0, 0))

    for wc, hc, pad in ((2, 2, (11, 15)), (4, 2, (14, 11))):
        body = HL([card(("hh", "HH"), True, wc == 2), card("mm", False, wc == 2)])
        reg("flip_%dx%d" % (wc, hc), "Flip", wc, hc, "Reloj de tarjetas giratorias", ROOT([body], "flip_bg", pad))


def design_bloque():
    variants = [
        ("naranja", "Bloque Naranja", "#FF5A1F", "#14100E", "#8F2E0A"),
        ("negro", "Bloque Negro", "#0C0C0D", "#E9E7E2", "#66666B"),
        ("verde", "Bloque Verde", "#19C26B", "#06150D", "#0B6B38"),
    ]
    for key, group, bg, fg, dim in variants:
        shape("block_" + key, solid=bg, r=30)
        for wc, hc in ((2, 1), (4, 1)):
            lw = "30dp" if wc == 2 else "46dp"
            left = VL([
                TC("EEE", F_BAR_SB, fg, "v", 1, g="start|center_vertical", caps=True),
                TC("d", F_BAR_SB, dim, "v", 1, g="start|center_vertical"),
            ], w=lw, pad=(0, 2, 0, 2))
            time = TC(("h:mm", "HH:mm"), F_BAR_M, fg, "h", 1, g="end|center_vertical", pad=(4, 0, 0, 2))
            reg("bloque_%s_%dx%d" % (key, wc, hc), group, wc, hc, "Hora grande sobre un bloque de color",
                ROOT([HL([left, time])], "block_" + key, (16, 3, 16, 3) if wc == 2 else (22, 3, 22, 3)))
        stack = VL([
            TC(("hh", "HH"), F_COND_B, fg, "v", 1, mg=(0, 0, 0, -7)),
            TC("mm", F_COND_B, fg, "v", 1, mg=(0, -7, 0, 0)),
        ])
        reg("bloque_%s_2x2" % key, group, 2, 2, "Hora grande sobre un bloque de color", ROOT([stack], "block_" + key, (10, 6, 10, 6)))


def design_lcd():
    shape("lcd_body", solid="#232325", r=26, stroke=(1, "#3C3C40"))
    shape("lcd_screen", grad=("#C3D29E", "#A5B781", 270), r=16, stroke=(1.5, "#3A4629"))
    shape("lcd_pill", solid="#3F4D30", r=20)
    shape("lcd_btn", solid="#2D2D30", oval=True, stroke=(1.5, "#444448"))
    shape("lcd_toggle", solid="#0B0B0C", r=20)
    shape("lcd_knob", solid=ORANGE, oval=True)
    ghost_c = "#0E1E2915"
    for wc, hc in ((2, 2), (4, 2)):
        pill = TC("EEE d MMM" if wc == 4 else "EEE d", F_MONO, "#D8E5B6", "h", None, size=10, bg="lcd_pill", pad=(10, 0, 10, 0), w="wrap_content")
        top = HL([pill, VIEW("0dp", "match_parent", None, wt=1)], h="20dp")
        timebox = FR([
            TV("88:88", F_MONO, ghost_c, "f"),
            TC(("hh:mm", "HH:mm"), F_MONO, "#1E2915", "f"),
        ], h="0dp", wt=1, mg=(0, 2, 0, 0))
        screen = FR([VL([top, timebox])], h="0dp", wt=1, bg="lcd_screen", pad=(10, 7, 10, 6))
        strip = HL([
            VIEW("20dp", "20dp", "lcd_btn"),
            VIEW("0dp", "20dp", None, wt=1),
            FR([VIEW("16dp", "16dp", "lcd_knob", lg="end|center_vertical", mg=(0, 0, 2, 0))], w="58dp", h="20dp", bg="lcd_toggle"),
        ], h="20dp", mg=(2, 7, 2, 0))
        reg("lcd_%dx%d" % (wc, hc), "LCD Retro", wc, hc, "Pantalla LCD verde estilo calculadora",
            ROOT([VL([screen, strip])], "lcd_body", 8))


PASTELS = [
    ("lavanda", "Fecha Lavanda", "#BDB5DB", "#3B3163"),
    ("rosa", "Fecha Rosa", "#E8A9B7", "#5A2130"),
    ("menta", "Fecha Menta", "#A3D8CB", "#0E4A43"),
    ("durazno", "Fecha Durazno", "#F4B896", "#6A2C0F"),
]


def design_fecha():
    for key, group, bg, fg in PASTELS:
        shape("fecha_" + key, solid=bg, r=30)
        shape("fecha_pill_" + key, solid=argb(fg, 0.16), r=20)
        # 2x2
        row = HL([
            TC("MMM", F_BAR_SB, fg, "h", 1, g="start|center_vertical", caps=True),
            TC(("h:mm", "HH:mm"), F_BAR_SB, fg, "h", None, size=11, w="44dp", bg="fecha_pill_" + key, pad=(0, 1, 0, 1)),
        ], h="0dp", wt=1.25)
        body = VL([
            TC("EEEE", F_BAR_M, argb(fg, 0.8), "v", 0.9, g="start|center_vertical"),
            TC("d", F_COND_SB, fg, "v", 3.3, g="start|center_vertical", pad=(0, 0, 0, 0)),
            row,
        ])
        reg("fecha_%s_2x2" % key, group, 2, 2, "Fecha grande con la hora", ROOT([body], "fecha_" + key, (15, 12, 14, 12)))
        # 4x2
        left = VL([
            TC("d", F_COND_SB, fg, "v", 3, g="start|center_vertical"),
            TC("MMMM", F_BAR_SB, fg, "v", 1, g="start|center_vertical", caps=True),
        ], w="0dp", wt=1.1)
        right = VL([
            TC("EEEE", F_BAR_M, argb(fg, 0.8), "v", 1, g="end|center_vertical"),
            TC(("h:mm", "HH:mm"), F_COND_M, fg, "v", 2.3, g="end|center_vertical"),
        ], w="0dp", wt=1, mg=(8, 0, 0, 0))
        reg("fecha_%s_4x2" % key, group, 4, 2, "Fecha grande con la hora", ROOT([HL([left, right])], "fecha_" + key, (18, 12, 18, 12)))


def design_neon():
    cy = "#5EF6FF"
    shape("neon_bg", solid="#07070A", r=30, stroke=(1.5, "#1B454B"))
    glow = (cy, 16)
    for wc, hc in ((2, 1), (4, 1)):
        reg("neon_%dx%d" % (wc, hc), "Neón", wc, hc, "Hora con brillo neón",
            ROOT([TC(("h:mm", "HH:mm"), F_COND_M, cy, shadow=glow)], "neon_bg", (12, 3, 12, 4)))
    body = VL([
        TC("EEEE d MMMM", F_BAR_M, "#7FD8DE", "v", 0.8, caps=True),
        TC(("h:mm", "HH:mm"), F_COND_M, cy, "v", 3, shadow=glow),
    ])
    reg("neon_4x2", "Neón", 4, 2, "Hora con brillo neón", ROOT([body], "neon_bg", (14, 12, 14, 10)))


def analog_assets():
    # Suizo: esfera crema, eje verde
    vector("dial_swiss", [
        vpath(circle(97), fill="#E9E7E1"),
        vpath(circle(21), fill=GREEN),
        vpath(tick_data("minor", 94, 5), stroke="#8C8A84", sw=1.1),
        vpath(tick_data("five", 94, 11), stroke="#1E1E1E", sw=3),
        vpath(tick_data("quarter", 94, 17), stroke="#1E1E1E", sw=5),
    ])
    hands("hand_swiss", "#1E1E1E", hub_fill="#1E1E1E", hw=10, mw=7)
    # Naranja
    vector("dial_naranja", [
        vpath(circle(97), fill=ORANGE),
        vpath(tick_data("minor", 94, 5), stroke="#7A2208", sw=1.1),
        vpath(tick_data("five", 94, 10), stroke="#1B0A06", sw=3),
        vpath(tick_data("quarter", 94, 16), stroke="#1B0A06", sw=5),
    ])
    hands("hand_naranja", "#FFFFFF", hub_fill="#FFFFFF", hw=9, mw=6)
    # Noche
    vector("dial_noche", [
        vpath(circle(96), stroke="#2C2C31", sw=2),
        vpath(tick_data("minor", 90, 4), stroke="#55555B", sw=1.1),
        vpath(tick_data("five", 90, 10), stroke="#E8E8EA", sw=2.6),
        vpath(tick_data("quarter", 90, 15), stroke="#E8E8EA", sw=4.2),
    ])
    hands("hand_noche", "#3DFF8A", hub_fill="#000000", hub_stroke="#3DFF8A", hw=8, mw=5)
    # Mono
    vector("dial_mono", [
        vpath(tick_data("five", 90, 9), stroke="#1C1C1C", sw=3),
        vpath(tick_data("quarter", 90, 15), stroke="#1C1C1C", sw=5),
    ])
    hands("hand_mono", "#1C1C1C", hub_fill=ORANGE, hw=9, mw=6)
    shape("panel_swiss", solid="#262626", r=26)
    shape("panel_naranja", solid="#151515", r=26)
    shape("panel_noche", solid="#000000", r=26, stroke=(1, "#1E1E22"))
    shape("panel_mono", solid="#F3F2EE", oval=True, stroke=(1, "#D8D6D0"))


def design_analog():
    analog_assets()
    for key, group, panel, sizes, pad in (
        ("swiss", "Analógico Suizo", "panel_swiss", [(2, 2), (4, 4)], 9),
        ("naranja", "Analógico Naranja", "panel_naranja", [(2, 2), (4, 4)], 9),
        ("noche", "Analógico Noche", "panel_noche", [(1, 1), (2, 2)], 6),
        ("mono", "Analógico Mono", "panel_mono", [(1, 1), (2, 2)], 5),
    ):
        for wc, hc in sizes:
            clk = ANALOG("dial_" + key.replace("swiss", "swiss"), "hand_%s_h" % key, "hand_%s_m" % key)
            p = pad if wc > 1 else 3
            reg("analog_%s_%dx%d" % (key, wc, hc), group, wc, hc, "Reloj analógico", ROOT([clk], panel, p))


def design_dual():
    shape("dual_top", solid="#A9D5F7", corners=(26, 26, 0, 0))
    shape("dual_bot", solid="#1B1070", corners=(0, 0, 26, 26))
    shape("dual_left", solid="#A9D5F7", corners=(24, 0, 0, 24))
    shape("dual_right", solid="#1B1070", corners=(0, 24, 24, 0))
    dk, lt = "#0A1B2C", "#FFFFFF"

    def half(bg, fg, city_id, clock_id, tz, o, pad, city_wt, time_wt):
        w = "0dp" if o == "h" else "match_parent"
        h = "match_parent" if o == "h" else "0dp"
        return VL([
            TV("", F_BAR_M, argb(fg, 0.78), "v", city_wt, g="start|center_vertical", id=city_id),
            TC(("h:mm", "HH:mm"), F_COND_SB, fg, "v", time_wt, g="start|center_vertical", id=clock_id, tz=tz),
        ], w=w, h=h, wt=1, bg=bg, pad=pad)

    # 2x2 apilado
    a = half("dual_top", dk, "city_local", "clock_local", None, "v", (15, 9, 12, 8), 0.8, 2)
    b = half("dual_bot", lt, "city_other", "clock_other", "Europe/Madrid", "v", (15, 9, 12, 8), 0.8, 2)
    reg("dual_2x2", "Reloj Dual", 2, 2, "Hora local y de otra ciudad", ROOT([VL([a, b])], None), zones=True)
    # 4x2 lado a lado
    a = half("dual_left", dk, "city_local", "clock_local", None, "h", (18, 10, 8, 10), 0.8, 2.2)
    b = half("dual_right", lt, "city_other", "clock_other", "Europe/Madrid", "h", (18, 10, 8, 10), 0.8, 2.2)
    reg("dual_4x2", "Reloj Dual", 4, 2, "Hora local y de otra ciudad", ROOT([HL([a, b])], None), zones=True)
    # 4x1
    a = half("dual_left", dk, "city_local", "clock_local", None, "h", (16, 3, 6, 3), 0.8, 1.7)
    b = half("dual_right", lt, "city_other", "clock_other", "Europe/Madrid", "h", (16, 3, 6, 3), 0.8, 1.7)
    reg("dual_4x1", "Reloj Dual", 4, 1, "Hora local y de otra ciudad", ROOT([HL([a, b])], None), zones=True)


def design_mosaico():
    shape("mos_bg", solid="#050505", r=30)
    shape("mos_blue", solid="#5BB8FF", r=22)
    shape("mos_orange", solid="#FF8F1F", r=22)
    shape("mos_dark", solid="#0E0E10", r=22, stroke=(1.5, "#2B2B30"))
    shape("mos_red", solid="#FF3A14", r=22)
    ink = "#0A0A0A"
    big = VL([
        TC("EEE, d MMM", F_BAR_M, argb(ink, 0.8), "v", 0.9, g="start|center_vertical"),
        TC(("h:mm", "HH:mm"), F_COND_L, ink, "v", 3, g="start|center_vertical"),
        TV("", F_BAR_SB, argb(ink, 0.8), "v", 0.9, g="start|center_vertical", id="city_local"),
    ], w="0dp", wt=1.45, bg="mos_blue", pad=(15, 11, 10, 11))
    orange = VL([
        TC("EEE", F_BAR_SB, ink, "v", 1, g="start|center_vertical"),
        TC("d", F_COND_SB, ink, "v", 1.7, g="start|center_vertical"),
    ], w="0dp", wt=1, bg="mos_orange", pad=(11, 8, 8, 6), mg=(0, 0, 5, 0))
    dark = FR([ANALOG("dial_noche", "hand_noche_h", "hand_noche_m")], w="0dp", h="match_parent", wt=1, bg="mos_dark", pad=5)
    toprow = HL([orange, dark], h="0dp", wt=1)
    red = VL([
        TV("", F_BAR_SB, "#1A0803", "v", 1, g="start|center_vertical", id="city_other"),
        TC(("h:mm", "HH:mm"), F_COND_SB, "#1A0803", "v", 1.7, g="start|center_vertical", id="clock_other", tz="Europe/Madrid"),
    ], h="0dp", wt=1, bg="mos_red", pad=(12, 8, 8, 6), mg=(0, 5, 0, 0))
    right = VL([toprow, red], w="0dp", wt=1, mg=(5, 0, 0, 0))
    reg("mosaico_4x2", "Mosaico", 4, 2, "Tarjetas de colores con hora, fecha y otro huso",
        ROOT([HL([big, right])], "mos_bg", 6), zones=True)


def design_aeropuerto():
    shape("air_bg", solid=PAPER, r=26)
    shape("air_head", solid=ORANGE, corners=(14, 14, 4, 4))
    shape("air_body", solid="#262626", corners=(4, 4, 14, 14))
    shape("air_clock", solid="#262626", r=14)
    shape("air_green", solid=GREEN, r=14)
    cream, mute = "#EDEDE8", "#9A9A96"
    head = HL([
        TV("", F_BAR_SB, cream, "h", 1, g="start|center_vertical", id="city_local"),
        TC("EEE d", F_BAR_SB, cream, "h", 1, g="end|center_vertical"),
    ], h="0dp", wt=0.85, bg="air_head", pad=(11, 2, 11, 2))
    body = VL([
        TC(("h:mm", "HH:mm"), F_COND_M, cream, "v", 2.3, g="start|center_vertical"),
        HL([
            TV("", F_BAR_M, mute, "h", 1, g="start|center_vertical", id="city_other"),
            TC(("h:mm", "HH:mm"), F_BAR_M, cream, "h", 1, g="end|center_vertical", id="clock_other", tz="Europe/Madrid"),
        ], h="0dp", wt=0.75),
        HL([
            TC("EEEE", F_BAR_M, mute, "h", 1, g="start|center_vertical"),
            TC("d MMM", F_BAR_M, cream, "h", 1, g="end|center_vertical"),
        ], h="0dp", wt=0.75),
    ], h="0dp", wt=3, bg="air_body", pad=(11, 6, 11, 7), mg=(0, 3, 0, 0))
    b1 = VL([head, body], w="0dp", wt=1.5)
    b2 = FR([ANALOG("dial_swiss", "hand_swiss_h", "hand_swiss_m")], w="0dp", wt=1, bg="air_clock", pad=7, mg=(5, 0, 0, 0))
    b3 = VL([
        TC("MMM", F_BAR_SB, INK, "v", 0.75, g="start|center_vertical", caps=True),
        TC("d", F_COND_B, INK, "v", 2.6, g="start|center_vertical"),
        TC("EEE", F_BAR_SB, INK, "v", 0.75, g="start|center_vertical", caps=True),
    ], w="0dp", wt=0.9, bg="air_green", pad=(11, 7, 8, 7), mg=(5, 0, 0, 0))
    reg("aeropuerto_4x2", "Aeropuerto", 4, 2, "Panel de aeropuerto: hora, analógico y día",
        ROOT([HL([b1, b2, b3])], "air_bg", 7), zones=True)


# ------------------------------------------------------------------ salida
def write(path, s):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(s)


def main():
    for d in ("layout", "drawable", "xml"):
        p = os.path.join(RES, d)
        if os.path.isdir(p):
            for f in os.listdir(p):
                if f.startswith(("w_", "widget_", "flip_", "block_", "lcd_", "fecha_", "neon_", "dial_", "hand_", "panel_",
                                 "dual_", "mos_", "air_")):
                    os.remove(os.path.join(p, f))
    design_flip()
    design_bloque()
    design_lcd()
    design_fecha()
    design_neon()
    design_analog()
    design_dual()
    design_mosaico()
    design_aeropuerto()

    for n, x in drawables.items():
        write(os.path.join(RES, "drawable", n + ".xml"), x)
    for n, x in layouts.items():
        write(os.path.join(RES, "layout", n + ".xml"), x)

    strings = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    receivers = []
    kt = ["package com.gonzalowebdev.reloj", "", "// GENERADO por tools/gen.py — no editar a mano.", ""]
    for wid, group, label, wc, hc, desc, zones in widgets:
        w, h = 70 * wc - 30, 70 * hc - 30
        write(os.path.join(RES, "xml", "widget_%s.xml" % wid), '''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="%ddp"
    android:minHeight="%ddp"
    android:targetCellWidth="%d"
    android:targetCellHeight="%d"
    android:resizeMode="none"
    android:updatePeriodMillis="0"
    android:initialLayout="@layout/w_%s"
    android:previewLayout="@layout/w_%s"
    android:previewImage="@mipmap/ic_launcher"
    android:description="@string/d_%s"
    android:widgetCategory="home_screen" />
''' % (w, h, wc, hc, wid, wid, wid))
        strings.append('    <string name="w_%s">%s</string>' % (wid, label))
        strings.append('    <string name="d_%s">%s</string>' % (wid, desc))
        cls = "W_" + wid
        receivers.append('''        <receiver
            android:name=".%s"
            android:exported="true"
            android:label="@string/w_%s">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_%s" />
        </receiver>''' % (cls, wid, wid))
        kt.append("class %s : BaseWidget()" % cls)
    strings.append("</resources>")
    write(os.path.join(RES, "values", "strings_widgets.xml"), "\n".join(strings) + "\n")

    kt += ["", "val ALL_WIDGETS: List<Spec> = listOf("]
    for i, (wid, group, label, wc, hc, desc, zones) in enumerate(widgets):
        kt.append('    Spec("%s", "com.gonzalowebdev.reloj.W_%s", R.layout.w_%s, "%s", "%s", %d, %d, %s)%s' % (
            wid, wid, wid, group, label, wc, hc, "true" if zones else "false", "," if i < len(widgets) - 1 else ""))
    kt.append(")")
    write(os.path.join(KT, "Providers.kt"), "\n".join(kt) + "\n")

    mf = os.path.join(MAIN, "AndroidManifest.xml")
    s = open(mf, encoding="utf-8").read()
    s = re.sub(r"<!-- WIDGETS:BEGIN -->.*<!-- WIDGETS:END -->",
               lambda m: "<!-- WIDGETS:BEGIN -->\n" + "\n".join(receivers) + "\n        <!-- WIDGETS:END -->", s, flags=re.S)
    write(mf, s)
    write(os.path.join(BASE, "tools", "shots.txt"), "\n".join(w[0] for w in widgets) + "\n")
    print("%d widgets, %d layouts, %d drawables" % (len(widgets), len(layouts), len(drawables)))


main()
