package com.gonzalowebdev.reloj

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min

class MainActivity : Activity() {

    private lateinit var prefs: Prefs

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(radiusDp).toFloat()
        return d
    }

    /** Infla el widget real (mismo layout que usa la pantalla de inicio) en un recuadro del tamaño exacto del widget. */
    private fun widgetView(spec: Spec, parent: ViewGroup): View {
        return Updater.build(this, spec).apply(this, parent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        val shot = intent.getStringExtra("shot")
        if (shot != null) {
            buildShot(shot)
        } else {
            buildUi()
        }
    }

    override fun onResume() {
        super.onResume()
        Updater.updateAll(this)
    }

    /** Modo captura (solo para revisar el diseño en el emulador): un widget grande sobre un fondo neutro. */
    private fun buildShot(id: String) {
        val spec = ALL_WIDGETS.firstOrNull { it.id == id } ?: ALL_WIDGETS.first()
        val bg = FrameLayout(this)
        val g = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(Color.parseColor("#7C8AA5"), Color.parseColor("#2B3140")))
        bg.background = g
        val box = FrameLayout(this)
        val screenDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        val scale = min(3.6f, screenDp * 0.9f / spec.widthDp)
        val lp = FrameLayout.LayoutParams(dp(spec.widthDp), dp(spec.heightDp))
        lp.gravity = Gravity.CENTER
        bg.addView(box, lp)
        box.addView(widgetView(spec, box))
        box.scaleX = scale
        box.scaleY = scale
        setContentView(bg)
    }

    @Suppress("DEPRECATION")
    private fun buildUi() {
        val scroll = ScrollView(this)
        scroll.clipToPadding = false
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            v.setPadding(0, insets.systemWindowInsetTop, 0, insets.systemWindowInsetBottom)
            insets
        }
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(20), dp(24), dp(20), dp(40))
        scroll.addView(root, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val title = TextView(this)
        title.text = "Reloj"
        title.setTextColor(Color.WHITE)
        title.textSize = 40f
        title.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        root.addView(title)

        val sub = TextView(this)
        sub.text = "Tocá un diseño para agregarlo a la pantalla de inicio."
        sub.setTextColor(Color.parseColor("#9A9AA2"))
        sub.textSize = 15f
        root.addView(sub)

        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = rounded(Color.parseColor("#1A1A1E"), 22)
        card.setPadding(dp(18), dp(14), dp(18), dp(14))
        val cardLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        cardLp.topMargin = dp(20)
        root.addView(card, cardLp)

        val zl = TextView(this)
        zl.text = "Segundo huso horario (widgets Dual, Mosaico y Aeropuerto)"
        zl.setTextColor(Color.parseColor("#9A9AA2"))
        zl.textSize = 13f
        card.addView(zl)

        val spinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, ZONES.map { it.first })
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        val cur = ZONES.indexOfFirst { it.second == prefs.zone2 }
        if (cur >= 0) spinner.setSelection(cur)
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val z = ZONES[position].second
                if (z != prefs.zone2) {
                    prefs.zone2 = z
                    Updater.updateAll(this@MainActivity)
                    rebuild()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        card.addView(spinner)

        val hint = TextView(this)
        hint.text = "El formato 12/24 horas sale de los ajustes del sistema. Al tocar un widget se abren las alarmas."
        hint.setTextColor(Color.parseColor("#9A9AA2"))
        hint.textSize = 13f
        hint.setPadding(0, dp(14), 0, dp(2))
        root.addView(hint)

        var lastGroup = ""
        for (spec in ALL_WIDGETS) {
            if (spec.group != lastGroup) {
                lastGroup = spec.group
                val hd = TextView(this)
                hd.text = spec.group
                hd.setTextColor(Color.WHITE)
                hd.textSize = 20f
                hd.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                hd.setPadding(dp(2), dp(26), 0, dp(8))
                root.addView(hd)
            }
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.background = rounded(Color.parseColor("#17171A"), 22)
            item.setPadding(dp(14), dp(14), dp(14), dp(12))
            item.setOnClickListener { pin(spec) }

            val frame = FrameLayout(this)
            val flp = LinearLayout.LayoutParams(dp(spec.widthDp), dp(spec.heightDp))
            flp.gravity = Gravity.CENTER_HORIZONTAL
            item.addView(frame, flp)
            frame.addView(widgetView(spec, frame))

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(2), dp(12), dp(2), 0)
            val name = TextView(this)
            name.text = spec.wc.toString() + "×" + spec.hc
            name.setTextColor(Color.parseColor("#C9C9D0"))
            name.textSize = 14f
            row.addView(name, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            val add = TextView(this)
            add.text = "Agregar +"
            add.setTextColor(Color.parseColor("#FF6A2B"))
            add.textSize = 14f
            add.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            row.addView(add)
            item.addView(row)

            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.bottomMargin = dp(12)
            root.addView(item, lp)
        }
        setContentView(scroll)
    }

    private fun rebuild() {
        buildUi()
    }

    private fun pin(spec: Spec) {
        val mgr = AppWidgetManager.getInstance(this)
        val cn = ComponentName(packageName, spec.cls)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(cn, null, null)
        } else {
            Toast.makeText(this, "Mantené apretada la pantalla de inicio › Widgets › Reloj", Toast.LENGTH_LONG).show()
        }
    }
}
