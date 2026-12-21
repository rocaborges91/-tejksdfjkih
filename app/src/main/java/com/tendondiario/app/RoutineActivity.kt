package com.tendondiario.app

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class RoutineActivity : Activity() {

    private var zone = 0
    private val boxes = ArrayList<CheckBox>()
    private lateinit var btnComplete: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_routine)

        zone = intent.getIntExtra("zone", 0).coerceIn(0, Routines.all.size - 1)
        val routine = Routines.all[zone]

        findViewById<TextView>(R.id.routineTitle).text = routine.emoji + "  " + routine.name
        findViewById<TextView>(R.id.routineSubtitle).text = routine.subtitle
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }
        btnComplete = findViewById(R.id.btnComplete)

        val list = findViewById<LinearLayout>(R.id.exerciseList)
        for ((index, ex) in routine.exercises.withIndex()) {
            val row = LinearLayout(this)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL

            val cb = CheckBox(this)
            cb.text = ex.name + "\n" + ex.info
            cb.textSize = 15f
            cb.setTextColor(getColor(R.color.text))
            boxes.add(cb)
            row.addView(
                cb,
                LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            )

            if (ex.workSec > 0) {
                val b = Button(this)
                b.text = "⏱"
                b.minWidth = 0
                b.minimumWidth = 0
                b.setTextColor(Color.WHITE)
                b.backgroundTintList = ColorStateList.valueOf(getColor(R.color.green))
                b.setOnClickListener { openTimer(index, ex) }
                row.addView(b, LinearLayout.LayoutParams(dp(56), dp(44)))
            }
            list.addView(row)
        }

        btnComplete.setOnClickListener {
            val before = Achievements.unlocked(Store.bestStreak(this), Store.totalSessions(this))
                .map { it.title }.toSet()
            if (Store.complete(this, zone)) {
                Toast.makeText(this, "¡Sesión registrada! 💪", Toast.LENGTH_SHORT).show()
                val after = Achievements.unlocked(Store.bestStreak(this), Store.totalSessions(this))
                for (badge in after) {
                    if (badge.title !in before) {
                        Toast.makeText(
                            this,
                            "${badge.emoji} Nuevo logro: ${badge.title}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
                StreakWidget.updateAll(this)
            }
            refreshButton()
        }
        refreshButton()
    }

    private fun refreshButton() {
        if (Store.doneZoneToday(this, zone)) {
            btnComplete.text = "Sesión de hoy completada ✓"
            btnComplete.isEnabled = false
            btnComplete.alpha = 0.6f
        } else {
            btnComplete.text = "Completar sesión de hoy"
            btnComplete.isEnabled = true
            btnComplete.alpha = 1f
        }
    }

    @Suppress("DEPRECATION")
    private fun openTimer(index: Int, ex: Exercise) {
        val i = Intent(this, TimerActivity::class.java)
        i.putExtra("name", ex.name)
        i.putExtra("info", ex.info)
        i.putExtra("sets", ex.sets)
        i.putExtra("work", ex.workSec)
        i.putExtra("rest", ex.restSec)
        startActivityForResult(i, index)
    }

    /** Cuando un temporizador termina bien, marca ese ejercicio como hecho. */
    @Suppress("DEPRECATION")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode in boxes.indices) {
            boxes[requestCode].isChecked = true
        }
    }
}
