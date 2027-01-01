package com.tendondiario.app

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/**
 * Reto diario: primero el estado de hoy y los dos retos; después la tira de 7 días
 * y, plegado, el calendario del mes (rojo = Flexiones, azul = Pliometría).
 */
class ChallengeActivity : Activity() {

    private val es = Locale("es")

    private lateinit var todayTitle: TextView
    private lateinit var todaySub: TextView
    private lateinit var todayBadge: TextView
    private lateinit var pushToday: TextView
    private lateinit var plyoToday: TextView
    private lateinit var btnPushCheck: Button
    private lateinit var btnPlyoCheck: Button
    private lateinit var streakText: TextView
    private lateinit var weekStrip: LinearLayout
    private lateinit var pushCount: TextView
    private lateinit var plyoCount: TextView
    private lateinit var calendarToggle: TextView
    private lateinit var calendarSection: LinearLayout
    private lateinit var monthText: TextView
    private lateinit var grid: GridLayout
    private lateinit var dayInfo: TextView

    private var shownMonth: YearMonth = YearMonth.now()
    private var selected: LocalDate = LocalDate.now()
    private var calendarOpen = false

    private val red: Int get() = getColor(R.color.chal_red)
    private val blue: Int get() = getColor(R.color.chal_blue)
    private val tileColor = Color.parseColor("#232326")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_challenge)

        todayTitle = findViewById(R.id.todayTitle)
        todaySub = findViewById(R.id.todaySub)
        todayBadge = findViewById(R.id.todayBadge)
        pushToday = findViewById(R.id.pushToday)
        plyoToday = findViewById(R.id.plyoToday)
        btnPushCheck = findViewById(R.id.btnPushCheck)
        btnPlyoCheck = findViewById(R.id.btnPlyoCheck)
        streakText = findViewById(R.id.streakText)
        weekStrip = findViewById(R.id.weekStrip)
        pushCount = findViewById(R.id.pushCount)
        plyoCount = findViewById(R.id.plyoCount)
        calendarToggle = findViewById(R.id.calendarToggle)
        calendarSection = findViewById(R.id.calendarSection)
        monthText = findViewById(R.id.challengeMonth)
        grid = findViewById(R.id.challengeGrid)
        dayInfo = findViewById(R.id.dayInfo)

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        findViewById<View>(R.id.cardPush).setOnClickListener {
            startActivity(Intent(this, PushupActivity::class.java))
        }
        findViewById<View>(R.id.cardPlyo).setOnClickListener {
            startActivity(Intent(this, PlyoActivity::class.java))
        }
        btnPushCheck.setOnClickListener { toggle("push") }
        btnPlyoCheck.setOnClickListener { toggle("plyo") }

        calendarToggle.setOnClickListener {
            calendarOpen = !calendarOpen
            updateToggle()
        }
        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            shownMonth = shownMonth.minusMonths(1)
            buildCalendar()
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            shownMonth = shownMonth.plusMonths(1)
            buildCalendar()
        }
        updateToggle()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun toggle(type: String) {
        if (Store.challengeDoneToday(this, type)) {
            Store.unmarkChallenge(this, type)
            Toast.makeText(this, "Reto desmarcado", Toast.LENGTH_SHORT).show()
        } else {
            Store.markChallenge(this, type)
            Toast.makeText(this, "¡Reto registrado! 💪", Toast.LENGTH_SHORT).show()
        }
        refresh()
    }

    private fun updateToggle() {
        calendarSection.visibility = if (calendarOpen) View.VISIBLE else View.GONE
        calendarToggle.text = "📅  Calendario del mes   " + if (calendarOpen) "▴" else "▾"
    }

    private fun refresh() {
        refreshToday()
        buildStrip()
        buildCalendar()
        pushCount.text = "= ${Store.challengeDays(this, "push").size}"
        plyoCount.text = "= ${Store.challengeDays(this, "plyo").size}"
    }

    // ------------------------------------------------------------ hoy

    private fun capitalized(s: String): String = s.replaceFirstChar { it.uppercase() }

    private fun setBadge(text: String, fg: Int, bg: Int) {
        todayBadge.text = text
        todayBadge.setTextColor(fg)
        val g = GradientDrawable()
        g.shape = GradientDrawable.RECTANGLE
        g.cornerRadius = dp(14).toFloat()
        g.setColor(bg)
        todayBadge.background = g
    }

    private fun refreshToday() {
        val today = LocalDate.now()
        val dow = capitalized(today.dayOfWeek.getDisplayName(TextStyle.FULL, es))
        val month = today.month.getDisplayName(TextStyle.FULL, es)
        todayTitle.text = "Hoy: $dow ${today.dayOfMonth} de $month"

        val push = Store.challengeDoneToday(this, "push")
        val plyo = Store.challengeDoneToday(this, "plyo")
        val done = (if (push) 1 else 0) + (if (plyo) 1 else 0)

        when (done) {
            0 -> {
                setBadge("Pendiente ⏳", Color.parseColor("#FBBF24"), Color.parseColor("#3A2E12"))
                todaySub.text = "¡Haz tu reto de hoy!"
            }
            1 -> {
                setBadge("1 de 2", Color.parseColor("#FBBF24"), Color.parseColor("#3A2E12"))
                todaySub.text = "¡Vas bien! Te falta uno."
            }
            else -> {
                setBadge("Completado ✓", getColor(R.color.green_light), Color.parseColor("#14351F"))
                todaySub.text = "¡Retos de hoy completos! 🎉"
            }
        }

        pushToday.text = if (push) "1 / 1 hoy" else "0 / 1 hoy"
        plyoToday.text = if (plyo) "1 / 1 hoy" else "0 / 1 hoy"
        btnPushCheck.text = if (push) "☑ Completado" else "☐ Completar"
        btnPlyoCheck.text = if (plyo) "☑ Completado" else "☐ Completar"

        val streak = Store.challengeStreak(this)
        val unit = if (streak == 1) "día seguido" else "días seguidos"
        streakText.text = "Racha de retos: 🔥 $streak $unit"
    }

    // ------------------------------------------------------------ 7 días

    private fun dowLetter(d: LocalDate): String = "LMXJVSD"[d.dayOfWeek.value - 1].toString()

    /** Círculo: rojo, azul, mitad y mitad, o vacío. */
    private fun circle(inPush: Boolean, inPlyo: Boolean, today: Boolean): Drawable {
        val strokeW = if (today) dp(2).toFloat() else 0f
        if (inPush && inPlyo) {
            return DuoCircleDrawable(red, blue, Color.WHITE, strokeW)
        }
        val g = GradientDrawable()
        g.shape = GradientDrawable.OVAL
        g.setColor(
            when {
                inPush -> red
                inPlyo -> blue
                else -> tileColor
            }
        )
        if (today) g.setStroke(dp(2), Color.WHITE)
        return g
    }

    private fun buildStrip() {
        weekStrip.removeAllViews()
        val push = Store.challengeDays(this, "push")
        val plyo = Store.challengeDays(this, "plyo")
        val today = LocalDate.now()

        for (i in 6 downTo 0) {
            val date = today.minusDays(i.toLong())
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.gravity = Gravity.CENTER_HORIZONTAL

            val letter = TextView(this)
            letter.text = dowLetter(date)
            letter.textSize = 11f
            letter.setTextColor(getColor(R.color.muted))
            col.addView(letter)

            val inPush = date in push
            val inPlyo = date in plyo
            val dot = TextView(this)
            dot.text = date.dayOfMonth.toString()
            dot.gravity = Gravity.CENTER
            dot.textSize = 13f
            dot.setTextColor(Color.WHITE)
            dot.background = circle(inPush, inPlyo, date == today)
            val lp = LinearLayout.LayoutParams(dp(36), dp(36))
            lp.topMargin = dp(4)
            col.addView(dot, lp)

            weekStrip.addView(
                col,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
    }

    // ------------------------------------------------------------ calendario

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
        lp.setMargins(dp(2), dp(2), dp(2), dp(2))
        tv.layoutParams = lp
        return tv
    }

    private fun buildCalendar() {
        grid.removeAllViews()
        monthText.text = capitalized(shownMonth.month.getDisplayName(TextStyle.FULL, es)) +
            " ${shownMonth.year}"

        val push = Store.challengeDays(this, "push")
        val plyo = Store.challengeDays(this, "plyo")
        val today = LocalDate.now()

        for (letter in listOf("L", "M", "X", "J", "V", "S", "D")) {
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

            val tile = GradientDrawable()
            tile.shape = GradientDrawable.RECTANGLE
            tile.cornerRadius = dp(10).toFloat()
            tile.setColor(tileColor)
            if (date == selected) {
                tile.setStroke(dp(2), Color.WHITE)
            } else if (date == today) {
                tile.setStroke(dp(2), Color.parseColor("#8E8E93"))
            }

            if (inPush || inPlyo) {
                val dot: Drawable = if (inPush && inPlyo) {
                    DuoCircleDrawable(red, blue)
                } else {
                    val g = GradientDrawable()
                    g.shape = GradientDrawable.OVAL
                    g.setColor(if (inPush) red else blue)
                    g
                }
                val layers = LayerDrawable(arrayOf(tile, dot))
                val inset = dp(4)
                layers.setLayerInset(1, inset, inset, inset, inset)
                c.background = layers
            } else {
                c.background = tile
            }

            c.setOnClickListener {
                selected = date
                buildCalendar()
            }
            grid.addView(c)
        }

        val pushText = if (selected in push) "sí ✓" else "no"
        val plyoText = if (selected in plyo) "sí ✓" else "no"
        val dow = capitalized(selected.dayOfWeek.getDisplayName(TextStyle.FULL, es))
        val month = selected.month.getDisplayName(TextStyle.FULL, es)
        dayInfo.text = "$dow ${selected.dayOfMonth} de $month\n" +
            "🟥 Flexiones: $pushText\n🟦 Pliometría: $plyoText"
    }
}
