package com.gonzalowebdev.reloj

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RemoteViews
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.min

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private val previews = ArrayList<Pair<Spec, ImageView>>()

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun rounded(color: Int, radiusDp: Int): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(radiusDp).toFloat()
        return d
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        Updater.updateAll(this)
        Scheduler.schedule(this)
        refreshPreviews()
        publishGeneratedPreviews()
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
        sub.text = "Widgets de reloj analógicos y digitales para tu pantalla de inicio."
        sub.setTextColor(Color.parseColor("#9A9AA2"))
        sub.textSize = 15f
        root.addView(sub)

        // ----- Ajustes
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.background = rounded(Color.parseColor("#1A1A1E"), 22)
        card.setPadding(dp(18), dp(14), dp(18), dp(14))
        val cardLp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        cardLp.topMargin = dp(22)
        root.addView(card, cardLp)

        val sw = Switch(this)
        sw.text = "Formato de 24 horas"
        sw.setTextColor(Color.WHITE)
        sw.textSize = 16f
        sw.isChecked = prefs.h24
        sw.setOnCheckedChangeListener { _, checked ->
            prefs.h24 = checked
            Updater.updateAll(this)
            refreshPreviews()
        }
        card.addView(sw)

        val zl = TextView(this)
        zl.text = "Segundo huso horario (widgets duales y de aeropuerto)"
        zl.setTextColor(Color.parseColor("#9A9AA2"))
        zl.textSize = 13f
        zl.setPadding(0, dp(14), 0, 0)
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
                    refreshPreviews()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        card.addView(spinner)

        val hint = TextView(this)
        hint.text = "Tocá un diseño para agregarlo a la pantalla de inicio. También podés mantener apretada la pantalla de inicio › Widgets › Reloj. Todos se pueden agrandar o achicar, y al tocarlos abren las alarmas."
        hint.setTextColor(Color.parseColor("#9A9AA2"))
        hint.textSize = 13.5f
        hint.setPadding(0, dp(18), 0, dp(4))
        root.addView(hint)

        // ----- Galería
        val screenDp = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        val availDp = (screenDp - 40f - 28f).toInt()
        var lastStyle = ""
        for (spec in ALL_WIDGETS) {
            if (spec.style != lastStyle) {
                lastStyle = spec.style
                val hd = TextView(this)
                hd.text = spec.label.substringBeforeLast(' ')
                hd.setTextColor(Color.WHITE)
                hd.textSize = 20f
                hd.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                hd.setPadding(dp(2), dp(26), 0, dp(6))
                root.addView(hd)
            }
            val item = LinearLayout(this)
            item.orientation = LinearLayout.VERTICAL
            item.background = rounded(Color.parseColor("#17171A"), 22)
            item.setPadding(dp(14), dp(14), dp(14), dp(12))
            item.setOnClickListener { pin(spec) }

            val k = min(1f, availDp.toFloat() / spec.widthDp)
            val iv = ImageView(this)
            iv.scaleType = ImageView.ScaleType.FIT_XY
            val ilp = LinearLayout.LayoutParams(dp((spec.widthDp * k).toInt()), dp((spec.heightDp * k).toInt()))
            ilp.gravity = Gravity.CENTER_HORIZONTAL
            item.addView(iv, ilp)
            previews.add(Pair(spec, iv))

            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(dp(2), dp(12), dp(2), 0)
            val name = TextView(this)
            name.text = spec.label.substringAfterLast(' ') + "  ·  " + spec.label.substringBeforeLast(' ')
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

    private fun refreshPreviews() {
        val density = resources.displayMetrics.density
        val items = ArrayList(previews)
        Thread {
            for ((spec, iv) in items) {
                try {
                    val w = (spec.widthDp * density).toInt()
                    val h = (spec.heightDp * density).toInt()
                    val bmp = Renderer.render(this, spec.style, w, h)
                    runOnUiThread { iv.setImageBitmap(bmp) }
                } catch (e: Throwable) {
                }
            }
        }.start()
    }

    /** Android 15+: muestra el diseño real de cada widget en el selector de widgets del sistema. */
    private fun publishGeneratedPreviews() {
        if (Build.VERSION.SDK_INT < 35) return
        val code = try {
            packageManager.getPackageInfo(packageName, 0).longVersionCode.toInt()
        } catch (e: Exception) {
            0
        }
        if (prefs.previewsVersion == code) return
        val density = resources.displayMetrics.density
        Thread {
            val mgr = AppWidgetManager.getInstance(this)
            var okAll = true
            for (spec in ALL_WIDGETS) {
                try {
                    val bmp = Renderer.render(this, spec.style, (spec.widthDp * density).toInt(), (spec.heightDp * density).toInt())
                    val rv = RemoteViews(packageName, R.layout.widget)
                    rv.setImageViewBitmap(R.id.img, bmp)
                    val done = mgr.setWidgetPreview(ComponentName(packageName, spec.cls), AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN, rv)
                    if (!done) okAll = false
                } catch (e: Throwable) {
                    okAll = false
                }
            }
            if (okAll) prefs.previewsVersion = code
        }.start()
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
