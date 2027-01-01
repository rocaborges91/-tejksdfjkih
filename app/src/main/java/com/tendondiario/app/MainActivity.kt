package com.tendondiario.app

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var tabs: List<View>
    private lateinit var navItems: List<TextView>
    private var currentTab = 0

    private lateinit var lastChip: TextView
    private lateinit var streakChip: TextView
    private lateinit var zoneGrid: GridLayout
    private lateinit var btnChallenge: Button
    private lateinit var challengeBadge: TextView

    private lateinit var historyStats: TextView
    private lateinit var monthText: TextView
    private lateinit var calendarSummary: TextView
    private lateinit var calendarGrid: GridLayout
    private lateinit var recentList: LinearLayout
    private lateinit var badgeList: LinearLayout

    private lateinit var timeText: TextView

    private lateinit var dayDetail: LinearLayout

    private var shownMonth: YearMonth = YearMonth.now()
    private var selectedDate: LocalDate = LocalDate.now()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Reminder.createChannel(this)
        askNotificationPermission()

        tabs = listOf<View>(
            findViewById(R.id.tabHome),
            findViewById(R.id.tabHistory),
            findViewById(R.id.tabSettings)
        )
        navItems = listOf<TextView>(
            findViewById(R.id.navHome),
            findViewById(R.id.navHistory),
            findViewById(R.id.navSettings)
        )
        for ((i, item) in navItems.withIndex()) {
            item.setOnClickListener { showTab(i) }
        }

        lastChip = findViewById(R.id.lastChip)
        streakChip = findViewById(R.id.streakChip)
        zoneGrid = findViewById(R.id.zoneGrid)
        historyStats = findViewById(R.id.historyStats)
        monthText = findViewById(R.id.monthText)
        calendarSummary = findViewById(R.id.calendarSummary)
        calendarGrid = findViewById(R.id.calendarGrid)
        recentList = findViewById(R.id.recentList)
        badgeList = findViewById(R.id.badgeList)
        timeText = findViewById(R.id.timeText)
        dayDetail = findViewById(R.id.dayDetail)

        findViewById<Button>(R.id.btnTrain).setOnClickListener {
            showTrainDialog()
        }
        btnChallenge = findViewById(R.id.btnChallenge)
        challengeBadge = findViewById(R.id.challengeBadge)
        btnChallenge.setOnClickListener {
            startActivity(Intent(this, ChallengeActivity::class.java))
        }
        findViewById<Button>(R.id.btnPrevMonth).setOnClickListener {
            shownMonth = shownMonth.minusMonths(1)
            buildCalendar()
        }
        findViewById<Button>(R.id.btnNextMonth).setOnClickListener {
            shownMonth = shownMonth.plusMonths(1)
            buildCalendar()
        }

        // Ajustes: recordatorio
        val switchReminder = findViewById<Switch>(R.id.switchReminder)
        switchReminder.isChecked = Store.enabled(this)
        switchReminder.setOnCheckedChangeListener { _, checked ->
            Store.setEnabled(this, checked)
            Reminder.schedule(this)
        }
        findViewById<Button>(R.id.btnTime).setOnClickListener {
            TimePickerDialog(
                this,
                { _, h, m ->
                    Store.setTime(this, h, m)
                    Reminder.schedule(this)
                    refreshSettings()
                },
                Store.hour(this),
                Store.minute(this),
                true
            ).show()
        }
        findViewById<Button>(R.id.btnTest).setOnClickListener {
            Reminder.notifyNow(this)
        }

        // Ajustes: zona principal
        val spinner = findViewById<Spinner>(R.id.mainZoneSpinner)
        val zoneNames = Routines.all.map { it.name }
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, zoneNames)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(Store.mainZone(this))
        spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(
                parent: AdapterView<*>?,
                view: View?,
                position: Int,
                id: Long
            ) {
                if (position != Store.mainZone(this@MainActivity)) {
                    Store.setMainZone(this@MainActivity, position)
                    buildZoneGrid()
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        Reminder.schedule(this)
        showTab(0)
        refreshAll()
    }

    override fun onResume() {
        super.onResume()
        StreakWidget.updateAll(this)
        refreshAll()
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (currentTab != 0) showTab(0) else super.onBackPressed()
    }

    private fun showTab(index: Int) {
        currentTab = index
        for ((i, tab) in tabs.withIndex()) {
            tab.visibility = if (i == index) View.VISIBLE else View.GONE
        }
        for ((i, item) in navItems.withIndex()) {
            item.setTextColor(getColor(if (i == index) R.color.green_light else R.color.muted))
        }
    }

    private fun openRoutine(zone: Int) {
        openRoutines(intArrayOf(zone))
    }

    private fun openRoutines(zones: IntArray) {
        val i = Intent(this, RoutineActivity::class.java)
        i.putExtra("zones", zones)
        startActivity(i)
    }

    /** Menú para elegir uno o varios grupos tendinosos a entrenar hoy. */
    private fun showTrainDialog() {
        val count = Routines.all.size
        val labels = Array(count) { i ->
            val done = if (Store.doneZoneToday(this, i)) "   ✓ hecho hoy" else ""
            Routines.all[i].emoji + "  " + Routines.all[i].name + done
        }
        val checked = BooleanArray(count)
        val main = Store.mainZone(this)
        if (!Store.doneZoneToday(this, main)) checked[main] = true

        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("¿Qué tendones entrenamos hoy?")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("Continuar") { _, _ ->
                val zones = Routines.all.indices.filter { checked[it] }.toIntArray()
                if (zones.isEmpty()) {
                    Toast.makeText(this, "Elige al menos una zona", Toast.LENGTH_SHORT).show()
                } else {
                    openRoutines(zones)
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun refreshAll() {
        refreshHome()
        buildCalendar()
        buildRecent()
        buildBadges()
        refreshSettings()
    }

    // ---------------------------------------------------------------- INICIO

    private fun lastSessionText(): String {
        val zone = Store.lastZone(this)
        val ts = Store.lastTs(this)
        if (zone !in Routines.all.indices || ts == 0L) {
            return "🕒  Aún no has registrado sesiones"
        }
        val hours = (System.currentTimeMillis() - ts) / 3_600_000L
        val ago = when {
            hours < 1 -> "hace un momento"
            hours < 48 -> "hace $hours h"
            else -> "hace ${hours / 24} días"
        }
        return "🕒  Última sesión: ${Routines.all[zone].name} ($ago)"
    }

    private fun refreshHome() {
        lastChip.text = lastSessionText()
        val pushDone = Store.challengeDoneToday(this, "push")
        val plyoDone = Store.challengeDoneToday(this, "plyo")
        challengeBadge.text = when {
            pushDone && plyoDone -> "2 retos ✓"
            pushDone -> "Flexiones ✓"
            plyoDone -> "Pliometría ✓"
            else -> "⏳ Pendiente"
        }
        val streak = Store.currentStreak(this)
        val unit = if (streak == 1) "día seguido" else "días seguidos"
        val today = if (Store.doneToday(this)) "  ·  Hoy: listo ✓" else ""
        streakChip.text = "🔥  $streak $unit$today"
        buildZoneGrid()
    }

    private fun buildZoneGrid() {
        zoneGrid.removeAllViews()
        for ((i, routine) in Routines.all.withIndex()) {
            zoneGrid.addView(zoneCard(i, routine))
        }
    }

    private fun zoneCard(index: Int, routine: Routine): View {
        val done = Store.doneZoneToday(this, index)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.gravity = Gravity.CENTER_HORIZONTAL
        box.setBackgroundResource(
            if (done) R.drawable.zone_card_done_bg else R.drawable.zone_card_bg
        )
        box.setPadding(dp(12), dp(16), dp(12), dp(16))
        box.minimumHeight = dp(170)
        box.isClickable = true

        val icon = ImageView(this)
        icon.setImageResource(routine.iconRes)
        icon.scaleType = ImageView.ScaleType.FIT_CENTER
        icon.alpha = if (done) 0.5f else 1f
        box.addView(icon, LinearLayout.LayoutParams(dp(72), dp(72)))

        val name = TextView(this)
        name.text = routine.name
        name.textSize = 17f
        name.setTextColor(getColor(R.color.text))
        name.setTypeface(name.typeface, android.graphics.Typeface.BOLD)
        name.gravity = Gravity.CENTER
        name.alpha = if (done) 0.6f else 1f
        name.setPadding(0, dp(6), 0, 0)
        box.addView(name)

        val sub = TextView(this)
        sub.text = routine.subtitle
        sub.textSize = 12f
        sub.setTextColor(getColor(R.color.muted))
        sub.gravity = Gravity.CENTER
        box.addView(sub)

        if (done) {
            val doneLabel = TextView(this)
            doneLabel.text = "✓ Hecho hoy"
            doneLabel.textSize = 11f
            doneLabel.setTextColor(getColor(R.color.green_dim))
            val lpDone = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lpDone.topMargin = dp(8)
            box.addView(doneLabel, lpDone)
        } else if (index == Store.mainZone(this)) {
            val badge = TextView(this)
            badge.text = "Recomendado hoy"
            badge.textSize = 11f
            badge.setTextColor(getColor(R.color.green_light))
            badge.setBackgroundResource(R.drawable.badge_bg)
            badge.setPadding(dp(8), dp(3), dp(8), dp(3))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            lp.topMargin = dp(8)
            box.addView(badge, lp)
        }

        box.setOnClickListener { openRoutine(index) }

        val params = GridLayout.LayoutParams(
            GridLayout.spec(GridLayout.UNDEFINED, 1f),
            GridLayout.spec(GridLayout.UNDEFINED, 1f)
        )
        params.width = 0
        params.setMargins(dp(5), dp(5), dp(5), dp(5))
        box.layoutParams = params
        return box
    }

    // ------------------------------------------------------------- HISTORIAL

    private fun calendarCell(text: String): TextView {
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

    private fun buildCalendar() {
        calendarGrid.removeAllViews()
        val monthName = shownMonth.month.getDisplayName(TextStyle.FULL, Locale("es"))
            .replaceFirstChar { it.uppercase() }
        monthText.text = "$monthName ${shownMonth.year}"

        val days = Store.allDays(this)
        val today = LocalDate.now()

        for (letter in listOf("L", "M", "X", "J", "V", "S", "D")) {
            val h = calendarCell(letter)
            h.setTextColor(getColor(R.color.muted))
            calendarGrid.addView(h)
        }

        val offset = shownMonth.atDay(1).dayOfWeek.value - 1
        for (i in 0 until offset) {
            calendarGrid.addView(calendarCell(""))
        }

        var doneInMonth = 0
        for (d in 1..shownMonth.lengthOfMonth()) {
            val date = shownMonth.atDay(d)
            val cell = calendarCell(d.toString())
            val isDone = date in days
            val isSelected = date == selectedDate
            if (isDone) {
                cell.setTextColor(Color.WHITE)
                doneInMonth++
            }
            when {
                isDone && isSelected -> cell.setBackgroundResource(R.drawable.day_done_selected)
                isDone -> cell.setBackgroundResource(R.drawable.day_done)
                isSelected -> cell.setBackgroundResource(R.drawable.day_selected)
                date == today -> cell.setBackgroundResource(R.drawable.day_today)
            }
            cell.setOnClickListener {
                selectedDate = date
                buildCalendar()
            }
            calendarGrid.addView(cell)
        }
        calendarSummary.text = "Días entrenados este mes: $doneInMonth"
        buildDayDetail()

        historyStats.text = "🔥 Racha actual: ${Store.currentStreak(this)}     " +
            "🏆 Mejor racha: ${Store.bestStreak(this)}     " +
            "📅 Días entrenados: ${Store.totalSessions(this)}"
    }

    private fun longDate(d: LocalDate): String {
        val es = Locale("es")
        val dow = d.dayOfWeek.getDisplayName(TextStyle.FULL, es).replaceFirstChar { it.uppercase() }
        val month = d.month.getDisplayName(TextStyle.FULL, es)
        return "$dow ${d.dayOfMonth} de $month de ${d.year}"
    }

    /** Muestra qué se entrenó en el día seleccionado del calendario. */
    private fun buildDayDetail() {
        dayDetail.removeAllViews()
        val d = selectedDate
        val today = LocalDate.now()

        val title = TextView(this)
        title.text = longDate(d)
        title.textSize = 15f
        title.setTextColor(getColor(R.color.text))
        title.setTypeface(title.typeface, android.graphics.Typeface.BOLD)
        dayDetail.addView(title)

        val zones = Store.zonesOn(this, d)
        val trained = Store.allDays(this).contains(d)

        if (zones.isNotEmpty()) {
            val ok = TextView(this)
            ok.text = "✓ Entrenaste este día"
            ok.textSize = 14f
            ok.setTextColor(getColor(R.color.green_light))
            ok.setPadding(0, dp(6), 0, dp(4))
            dayDetail.addView(ok)

            for (z in zones) {
                if (z !in Routines.all.indices) continue
                val info = Store.detail(this, d, z)
                var line = Routines.all[z].emoji + "  " + Routines.all[z].name
                if (info != null && info.second > 0) {
                    line += " — ${info.first} de ${info.second} ejercicios"
                    if (info.third > 0) {
                        line += " · ${maxOf(1, info.third / 60)} min"
                    }
                }
                val tv = TextView(this)
                tv.text = line
                tv.textSize = 14f
                tv.setTextColor(getColor(R.color.text))
                tv.setPadding(0, dp(3), 0, dp(3))
                dayDetail.addView(tv)
            }
        } else {
            val msg = TextView(this)
            msg.textSize = 14f
            msg.setPadding(0, dp(6), 0, 0)
            when {
                trained -> {
                    msg.text = "✓ Entrenaste este día (registro anterior, sin detalle de zonas)"
                    msg.setTextColor(getColor(R.color.green_light))
                }
                d.isAfter(today) -> {
                    msg.text = "Este día aún no llega."
                    msg.setTextColor(getColor(R.color.muted))
                }
                d == today -> {
                    msg.text = "Hoy aún no registras entrenamiento."
                    msg.setTextColor(getColor(R.color.muted))
                }
                else -> {
                    msg.text = "Sin entrenamiento registrado."
                    msg.setTextColor(getColor(R.color.muted))
                }
            }
            dayDetail.addView(msg)
        }
    }

    private fun buildRecent() {
        recentList.removeAllViews()
        val sessions = Store.recentSessions(this, 8)
        if (sessions.isEmpty()) {
            val tv = TextView(this)
            tv.text = "Aún no hay sesiones registradas."
            tv.setTextColor(getColor(R.color.muted))
            tv.textSize = 14f
            recentList.addView(tv)
            return
        }
        for (s in sessions) {
            val date = s.first
            val month = date.month.getDisplayName(TextStyle.SHORT, Locale("es"))
            val zoneName = if (s.second in Routines.all.indices) {
                Routines.all[s.second].emoji + "  " + Routines.all[s.second].name
            } else {
                "Sesión"
            }
            val tv = TextView(this)
            tv.text = "${date.dayOfMonth} $month   ·   $zoneName"
            tv.textSize = 15f
            tv.setTextColor(getColor(R.color.text))
            tv.setPadding(dp(4), dp(6), dp(4), dp(6))
            recentList.addView(tv)
        }
    }

    private fun buildBadges() {
        badgeList.removeAllViews()
        val best = Store.bestStreak(this)
        val total = Store.totalSessions(this)
        for (badge in Achievements.all) {
            val unlocked = badge.isUnlocked(best, total)
            val tv = TextView(this)
            val icon = if (unlocked) badge.emoji else "🔒"
            tv.text = icon + "  " + badge.title + "\n" + badge.desc
            tv.textSize = 15f
            tv.setTextColor(getColor(R.color.text))
            tv.alpha = if (unlocked) 1f else 0.45f
            tv.setPadding(dp(4), dp(6), dp(4), dp(6))
            badgeList.addView(tv)
        }
    }

    // ---------------------------------------------------------------- AJUSTES

    private fun refreshSettings() {
        timeText.text = String.format(
            "Hora del recordatorio: %02d:%02d",
            Store.hour(this),
            Store.minute(this)
        )
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 100)
        }
    }
}
