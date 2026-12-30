package com.tendondiario.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Pliometría: lista de ejemplos y registro del día en el calendario (azul). */
class PlyoActivity : Activity() {

    // EJEMPLOS: reemplázalos por lo que te indique tu kinesiólogo o preparador físico.
    private val exercises = listOf(
        "Sentadilla con salto" to "3 series × 8 repeticiones",
        "Saltos al cajón bajo" to "3 series × 6 repeticiones",
        "Saltos laterales (patinador)" to "3 series × 10 por lado",
        "Saltar la cuerda" to "3 series × 30 s",
        "Flexiones explosivas" to "3 series × 6 repeticiones"
    )

    private lateinit var status: TextView
    private lateinit var btnDone: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plyo)

        status = findViewById(R.id.plyoStatus)
        btnDone = findViewById(R.id.btnPlyoDone)
        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        val list = findViewById<LinearLayout>(R.id.plyoList)
        for ((i, pair) in exercises.withIndex()) {
            val col = LinearLayout(this)
            col.orientation = LinearLayout.VERTICAL
            col.setPadding(0, dp(8), 0, dp(8))

            val name = TextView(this)
            name.text = "${i + 1}.  ${pair.first}"
            name.textSize = 16f
            name.setTextColor(getColor(R.color.text))
            col.addView(name)

            val info = TextView(this)
            info.text = pair.second
            info.textSize = 13f
            info.setTextColor(getColor(R.color.muted))
            info.setPadding(dp(22), 0, 0, 0)
            col.addView(info)

            list.addView(col)
        }

        btnDone.setOnClickListener {
            if (Store.markChallenge(this, "plyo")) {
                Toast.makeText(this, "Pliometría registrada 🟦", Toast.LENGTH_SHORT).show()
            }
            refresh()
        }
        refresh()
    }

    private fun refresh() {
        if (Store.challengeDoneToday(this, "plyo")) {
            status.text = "🟦 Hoy ya registraste tu pliometría"
            btnDone.text = "Pliometría de hoy registrada ✓"
            btnDone.isEnabled = false
            btnDone.alpha = 0.6f
        } else {
            status.text = ""
            btnDone.text = "✓ Registrar pliometría de hoy"
            btnDone.isEnabled = true
            btnDone.alpha = 1f
        }
    }
}
