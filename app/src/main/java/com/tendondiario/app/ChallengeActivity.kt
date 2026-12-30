package com.tendondiario.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.GridLayout
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/** Reto diario: calendario (rojo = Flexiones, azul = Pliometría) y acceso a cada reto. */
class ChallengeActivity : Activity() {

    private lateinit var monthText: TextView
    private lateinit var grid: GridLayout
    private lateinit var pushCount: TextView
    private lateinit var plyoCount: TextView
    private lateinit var dayInfo: TextView

    private var shownMonth: YearMonth = YearMonth.now()
    private var selected: LocalDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_challenge)

        monthText = findViewById(R.id.challengeMonth)
        grid = findViewById(R.id.challengeGrid)
        pushCount = findViewById(R.id.pushCount)
        plyoCount = findViewById(R.id.plyoCount)
        dayInfo = findViewById(R.id.dayInfo)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            shownMonth = shownMonth.minusMonths(1)
            refresh()
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            shownMonth = shownMonth.plusMonths(1)
            refresh()
        }
        findViewById<Button>(R.id.btnPush).setOnClickListener {
            startActivity(Intent(this, PushupActivity::class.java))
        }
        findViewById<Button>(R.id.btnPlyo).setOnClickListener {
            startActivity(Intent(this, PlyoActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun cell(text: String): TextView {
        val tv = TextView(this)
        tv.text = text
        tv.gravity = Gravity.CENTER
        tv.textSize = 14f
        tv.setTextColor(getColor(R.color.text))
        val lp = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED, 1f),
            GridLayout.spec(GridLayout.UNDEFINED, 1f)
        )
        lp.width = 0
        lp.height = dp(40)
        tv.layoutParams = lp
        return tv
    }

    private fun refresh() {
        grid.removeAllViews()
        val es = Locale("es")
        val monthName = shownMonth.month.getDisplayName(TextStyle.FULL, es)
            .replaceFirstChar { it.uppercase() }
        monthText.text = "$monthName ${shownMonth.year}"

        val push = Store.challengeDays(this, "push")
        val plyo = Store.challengeDays(this, "plyo")
        val today = LocalDate.now()
        val red = getColor(R.color.chal_red)
        val blue = getColor(R.color.chal_blue)

        for (letter in listOf("L", "M", "M", "J", "V", "S", "D")) {
            val h = cell(letter)
            h.setTextColor(getColor(R.color.muted))
            grid.addView(h)
        }
        val offset = shownMonth.atDay(1).dayOfWeek.value - 1
        for (i in 0 until offset) grid.addView(cell(""))

        for (d in 1..shownMonth.lengthOfMonth()) {
            val date = shownMonth.atDay(d)
            val c = cell(d.toString())
            val inPush = date in push
            val inPlyo = date in plyo
            val isSelected = date == selected

            val shape = GradientDrawable()
            shape.shape = GradientDrawable.OVAL
            when {
                inPush && inPlyo -> {
                    shape.setColors(intArrayOf(red, blue))
                    shape.orientation = GradientDrawable.Orientation.LEFT_RIGHT
                    c.setTextColor(Color.WHITE)
                }
                inPush -> {
                    shape.setColor(red)
                    c.setTextColor(Color.WHITE)
                }
                inPlyo -> {
                    shape.setColor(blue)
                    c.setTextColor(Color.WHITE)
                }
                else -> shape.setColor(Color.TRANSPARENT)
            }
            if (isSelected) {
                shape.setStroke(dp(3), Color.WHITE)
            } else if (date == today && !inPush && !inPlyo) {
                shape.setStroke(dp(2), getColor(R.color.green_light))
            }
            if (inPush || inPlyo || isSelected || date == today) {
                c.background = shape
            }
            c.setOnClickListener {
                selected = date
                refresh()
            }
            grid.addView(c)
        }

        pushCount.text = "= ${push.size}"
        plyoCount.text = "= ${plyo.size}"

        val pushText = if (selected in push) "sí ✓" else "no"
        val plyoText = if (selected in plyo) "sí ✓" else "no"
        val dow = selected.dayOfWeek.getDisplayName(TextStyle.FULL, es)
            .replaceFirstChar { it.uppercase() }
        val month = selected.month.getDisplayName(TextStyle.FULL, es)
        dayInfo.text = "$dow ${selected.dayOfMonth} de $month\n" +
            "🟥 Flexiones: $pushText\n🟦 Pliometría: $plyoText"
    }
}
