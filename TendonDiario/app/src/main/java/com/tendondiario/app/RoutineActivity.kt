package com.tendondiario.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

/** Vista previa del entrenamiento: lista de ejercicios por zona, series y minutos aproximados. */
class RoutineActivity : Activity() {

    private var zones: IntArray = intArrayOf(0)
    private var items: List<SessionItem> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_routine)

        val requested = intent.getIntArrayExtra("zones") ?: intArrayOf(0)
        val valid = requested.filter { it in Routines.all.indices }.distinct()
        zones = if (valid.isEmpty()) intArrayOf(0) else valid.toIntArray()
        items = SessionLogic.buildItems(zones)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val container = findViewById<LinearLayout>(R.id.zonesContainer)
        var totalSec = 0
        for (z in zones) {
            val routine = Routines.all[z]
            totalSec += routine.totalSeconds()
            container.addView(zoneSection(routine))
        }

        val names = zones.map { Routines.all[it].name }
        val zonesWord = if (zones.size == 1) "zona" else "zonas"
        findViewById<TextView>(R.id.routineTitle).text =
            if (zones.size == 1) names[0] else "Entrenamiento de hoy"
        findViewById<TextView>(R.id.routineSubtitle).text =
            "${zones.size} $zonesWord · ${items.size} ejercicios · ${SessionLogic.minutesLabel(totalSec)}"

        val btnStart = findViewById<Button>(R.id.btnStart)
        btnStart.text = "▶  Iniciar entrenamiento · " + names.joinToString(" + ")
        btnStart.setOnClickListener {
            val i = Intent(this, SessionActivity::class.java)
            i.putExtra("zones", zones)
            startActivityForResult(i, 1)
        }

        findViewById<Button>(R.id.btnManual).setOnClickListener {
            SessionLogic.showSummary(
                this, items, BooleanArray(items.size), 0,
                "Cancelar", {}, { finish() }
            )
        }
    }

    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK) finish()
    }

    private fun zoneSection(routine: Routine): View {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setBackgroundResource(R.drawable.zone_card_bg)
        card.setPadding(dp(18), dp(18), dp(18), dp(14))
        val cardParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
        cardParams.bottomMargin = dp(14)
        card.layoutParams = cardParams

        // Encabezado de la zona
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        header.gravity = Gravity.CENTER_VERTICAL

        val icon = ImageView(this)
        icon.setImageResource(routine.iconRes)
        icon.scaleType = ImageView.ScaleType.FIT_CENTER
        header.addView(icon, LinearLayout.LayoutParams(dp(52), dp(52)))

        val titleCol = LinearLayout(this)
        titleCol.orientation = LinearLayout.VERTICAL
        titleCol.setPadding(dp(12), 0, 0, 0)

        val title = TextView(this)
        title.text = routine.name
        title.textSize = 20f
        title.setTextColor(getColor(R.color.text))
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        titleCol.addView(title)

        val meta = TextView(this)
        meta.text = "${routine.exercises.size} ejercicios · " +
            SessionLogic.minutesLabel(routine.totalSeconds())
        meta.textSize = 13f
        meta.setTextColor(getColor(R.color.green_light))
        titleCol.addView(meta)

        header.addView(
            titleCol,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        card.addView(header)

        val divider = View(this)
        divider.setBackgroundColor(getColor(R.color.stroke))
        val dp1 = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1))
        dp1.topMargin = dp(12)
        dp1.bottomMargin = dp(4)
        card.addView(divider, dp1)

        // Ejercicios
        for ((i, ex) in routine.exercises.withIndex()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            row.setPadding(0, dp(8), 0, dp(8))

            val num = TextView(this)
            num.text = (i + 1).toString()
            num.gravity = Gravity.CENTER
            num.textSize = 13f
            num.setTextColor(getColor(R.color.green_light))
            num.setBackgroundResource(R.drawable.badge_bg)
            row.addView(num, LinearLayout.LayoutParams(dp(28), dp(28)))

            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.setPadding(dp(12), 0, dp(8), 0)

            val name = TextView(this)
            name.text = ex.name
            name.textSize = 15f
            name.setTextColor(Color.WHITE)
            col.addView(name)

            val info = TextView(this)
            info.text = ex.info
            info.textSize = 12.5f
            info.setTextColor(getColor(R.color.muted))
            col.addView(info)

            row.addView(
                col,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )

            val time = TextView(this)
            time.text = SessionLogic.minutesLabel(ex.estimatedSeconds())
            time.textSize = 12f
            time.setTextColor(getColor(R.color.muted))
            row.addView(time)

            card.addView(row)
        }
        return card
    }
}
