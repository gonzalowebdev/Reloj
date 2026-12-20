#!/usr/bin/env python3
"""Genera Providers.kt, los XML de widget, strings y los receivers del manifest.
Para agregar un widget nuevo: sumar una línea a WIDGETS y correr `python3 tools/gen_widgets.py`."""
import os, re

ROOT = os.path.join(os.path.dirname(__file__), "..")
APP = os.path.join(ROOT, "app", "src", "main")

# (style, nombre visible, [(celdas_ancho, celdas_alto), ...], descripción)
WIDGETS = [
    ("lcd", "LCD Retro", [(2, 2), (4, 2), (4, 1)], "Pantalla LCD verde con fecha y batería"),
    ("flip", "Flip", [(2, 2), (4, 2)], "Reloj de tarjetas giratorias"),
    ("block", "Bloque", [(2, 1), (4, 1), (2, 2)], "Bloque de color que cambia durante el día"),
    ("pixel_blue", "Píxel Azul", [(2, 2), (4, 2), (4, 1)], "Matriz de puntos sobre azul"),
    ("pixel_pink", "Píxel Rosa", [(2, 2), (4, 1)], "Matriz de puntos sobre rosa"),
    ("pixel_dark", "Píxel Neón", [(2, 2), (4, 2)], "Matriz de puntos verde sobre negro"),
    ("datecard", "Fecha Clara", [(4, 2), (2, 2)], "Fecha grande con dos husos horarios"),
    ("datecolor", "Fecha Color", [(2, 2), (4, 2), (4, 4)], "Tarjeta pastel que cambia según el día"),
    ("neon", "Neón", [(2, 1), (4, 1), (4, 2)], "Hora con brillo neón"),
    ("brutal", "Panel", [(4, 2), (4, 4)], "Panel con hora, batería y fecha"),
    ("swiss_wide", "Aeropuerto", [(4, 2)], "Cuadrícula suiza con reloj y calendario"),
    ("analog_swiss", "Analógico Suizo", [(2, 2), (4, 4)], "Esfera clara con agujas gruesas"),
    ("analog_orange", "Analógico Naranja", [(2, 2), (4, 4)], "Esfera naranja con agujas blancas"),
    ("analog_night", "Analógico Noche", [(1, 1), (2, 2)], "Esfera negra con agujas verdes"),
    ("analog_mono", "Analógico Mono", [(1, 1), (2, 2)], "Esfera blanca minimalista"),
    ("analog_pill", "Píldora", [(2, 1), (4, 1)], "Mini analógico con la fecha"),
    ("dual", "Reloj Dual", [(2, 2), (4, 1), (4, 2)], "Hora local y de otra ciudad"),
    ("combo", "Combo", [(4, 2)], "Analógico, hora digital, fecha y batería"),
    ("tiles", "Mosaico", [(4, 2)], "Tarjetas de colores con hora, fecha, batería y otro huso"),
]

def cap(n):  # nombre de clase seguro
    return "W_" + n

rows, strings, receivers = [], [], []
for style, label, sizes, desc in WIDGETS:
    for (wc, hc) in sizes:
        wid = f"{style}_{wc}x{hc}"
        cls = cap(wid)
        full = f"{label} {wc}×{hc}"
        rows.append((cls, style, wc, hc, full, wid))
        strings.append((f"w_{wid}", full))
        strings.append((f"d_{wid}", desc))

# Providers.kt
kt = ["package com.gonzalowebdev.reloj", "", "// GENERADO por tools/gen_widgets.py — no editar a mano.", ""]
for cls, *_ in rows:
    kt.append(f"class {cls} : BaseWidget()")
kt += ["", "val ALL_WIDGETS: List<Spec> = listOf("]
for i, (cls, style, wc, hc, full, wid) in enumerate(rows):
    comma = "," if i < len(rows) - 1 else ""
    kt.append(f'    Spec("com.gonzalowebdev.reloj.{cls}", "{style}", {wc}, {hc}, "{full}"){comma}')
kt.append(")")
open(os.path.join(APP, "java/com/gonzalowebdev/reloj/Providers.kt"), "w", encoding="utf-8").write("\n".join(kt) + "\n")

# xml/widget_*.xml
xmld = os.path.join(APP, "res", "xml")
os.makedirs(xmld, exist_ok=True)
for f in os.listdir(xmld):
    if f.startswith("widget_"):
        os.remove(os.path.join(xmld, f))
for cls, style, wc, hc, full, wid in rows:
    w = 70 * wc - 30
    h = 70 * hc - 30
    xml = f'''<?xml version="1.0" encoding="utf-8"?>
<appwidget-provider xmlns:android="http://schemas.android.com/apk/res/android"
    android:minWidth="{w}dp"
    android:minHeight="{h}dp"
    android:minResizeWidth="40dp"
    android:minResizeHeight="40dp"
    android:targetCellWidth="{wc}"
    android:targetCellHeight="{hc}"
    android:resizeMode="horizontal|vertical"
    android:updatePeriodMillis="1800000"
    android:initialLayout="@layout/widget"
    android:previewImage="@mipmap/ic_launcher"
    android:description="@string/d_{wid}"
    android:widgetCategory="home_screen" />
'''
    open(os.path.join(xmld, f"widget_{wid}.xml"), "w", encoding="utf-8").write(xml)

# strings_widgets.xml
s = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
for k, v in strings:
    s.append(f'    <string name="{k}">{v}</string>')
s.append("</resources>")
open(os.path.join(APP, "res", "values", "strings_widgets.xml"), "w", encoding="utf-8").write("\n".join(s) + "\n")

# receivers.xml fragment -> se inyecta en el manifest
rec = []
for cls, style, wc, hc, full, wid in rows:
    rec.append(f'''        <receiver
            android:name=".{cls}"
            android:exported="true"
            android:label="@string/w_{wid}">
            <intent-filter>
                <action android:name="android.appwidget.action.APPWIDGET_UPDATE" />
            </intent-filter>
            <meta-data
                android:name="android.appwidget.provider"
                android:resource="@xml/widget_{wid}" />
        </receiver>''')
mf_path = os.path.join(APP, "AndroidManifest.xml")
mf = open(mf_path, encoding="utf-8").read()
mf = re.sub(r"<!-- WIDGETS:BEGIN -->.*<!-- WIDGETS:END -->",
            lambda m: "<!-- WIDGETS:BEGIN -->\n" + "\n".join(rec) + "\n        <!-- WIDGETS:END -->", mf, flags=re.S)
open(mf_path, "w", encoding="utf-8").write(mf)
print(f"{len(rows)} widgets generados")
