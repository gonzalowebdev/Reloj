# Reloj

App Android de reloj con widgets analógicos y digitales de distintos diseños y tamaños (1×1 hasta 4×4).

**Descargar la última versión:** https://github.com/gonzalowebdev/Reloj/releases/latest/download/Reloj.apk

## Widgets
19 diseños en 41 tamaños: LCD Retro, Flip, Bloque, Píxel (azul / rosa / neón), Fecha Clara, Fecha Color, Neón, Panel,
Aeropuerto, Analógico (Suizo / Naranja / Noche / Mono), Píldora, Dual, Combo y Mosaico.
Se dibujan con `Canvas`, se adaptan a cualquier tamaño al redimensionarlos y se actualizan cada minuto.

## Actualizar sin desinstalar
Todos los APK se firman con la misma clave (`app/release.jks`) y el `versionCode` sube en cada build,
así que Android los instala encima de la versión anterior sin perder nada.

## Compilación
Cada push a `main` dispara GitHub Actions (`.github/workflows/build.yml`), compila el release con R8 + shrinkResources
y publica el APK en Releases.

## Agregar un widget
Editar la lista `WIDGETS` en `tools/gen_widgets.py`, correr `python3 tools/gen_widgets.py`
y dibujar el estilo nuevo en `Styles.kt`.
