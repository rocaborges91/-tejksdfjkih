package com.tendondiario.app

import android.app.Activity
import android.app.AlertDialog
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView

/** Sesión guiada: cronómetro general, series, descansos y marcado automático de ejercicios. */
class SessionActivity : Activity() {

    private enum class Phase { WORK, REST, REPS, FINISHED }

    private var items: List<SessionItem> = emptyList()
    private var done = BooleanArray(0)

    private var idx = 0
    private var setNo = 1
    private var phase = Phase.WORK
    private var remaining = 0
    private var elapsed = 0
    private var paused = false

    private val handler = Handler(Looper.getMainLooper())
    private var tone: ToneGenerator? = null

    private lateinit var clock: TextView
    private lateinit var progress: ProgressBar
    private lateinit var stepText: TextView
    private lateinit var exerciseName: TextView
    private lateinit var exerciseInfo: TextView
    private lateinit var phaseText: TextView
    private lateinit var bigTimer: TextView
    private lateinit var setText: TextView
    private lateinit var nextText: TextView
    private lateinit var checkList: LinearLayout
    private lateinit var btnMain: Button
    private lateinit var btnPause: Button
    private lateinit var btnSkip: Button

    private val ticker = object : Runnable {
        override fun run() {
            tick()
            handler.postDelayed(this, 1000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_session)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val zones = intent.getIntArrayExtra("zones") ?: intArrayOf()
        items = SessionLogic.buildItems(zones)
        if (items.isEmpty()) {
            finish()
            return
        }
        done = BooleanArray(items.size)

        clock = findViewById(R.id.sessionClock)
        progress = findViewById(R.id.sessionProgress)
        stepText = findViewById(R.id.stepText)
        exerciseName = findViewById(R.id.exerciseName)
        exerciseInfo = findViewById(R.id.exerciseInfo)
        phaseText = findViewById(R.id.phaseText)
        bigTimer = findViewById(R.id.bigTimer)
        setText = findViewById(R.id.setText)
        nextText = findViewById(R.id.nextText)
        checkList = findViewById(R.id.checkList)
        btnMain = findViewById(R.id.btnMain)
        btnPause = findViewById(R.id.btnPause)
        btnSkip = findViewById(R.id.btnSkip)

        tone = try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        } catch (e: RuntimeException) {
            null
        }

        btnMain.setOnClickListener {
            if (phase == Phase.FINISHED) showSummary(false) else advance()
        }
        btnPause.setOnClickListener {
            paused = !paused
            btnPause.text = if (paused) "Reanudar" else "Pausar"
        }
        btnSkip.setOnClickListener { skipExercise() }
        findViewById<Button>(R.id.btnFinish).setOnClickListener { showSummary(true) }

        startExercise()
        updateAll()
        handler.postDelayed(ticker, 1000L)
    }

    // ------------------------------------------------------------ flujo

    private fun tick() {
        if (paused || phase == Phase.FINISHED) return
        elapsed++
        clock.text = "⏱ " + fmt(elapsed)
        if (phase == Phase.WORK || phase == Phase.REST) {
            remaining--
            if (remaining in 1..3) beep(100)
            updateTimerText()
            if (remaining <= 0) {
                beep(300)
                advance()
            }
        }
    }

    private fun startExercise() {
        val ex = items[idx].ex
        setNo = 1
        when {
            ex.isTimed -> beginWork(ex.workSec)
            ex.isReps -> beginReps()
            else -> beginWork(ex.minutes * 60)
        }
    }

    private fun beginWork(sec: Int) {
        phase = Phase.WORK
        remaining = sec
    }

    private fun beginRest(sec: Int) {
        phase = Phase.REST
        remaining = sec
    }

    private fun beginReps() {
        phase = Phase.REPS
        remaining = 0
    }

    /** Termina la fase actual y pasa a la siguiente. */
    private fun advance() {
        if (phase == Phase.FINISHED) return
        val ex = items[idx].ex
        when (phase) {
            Phase.WORK -> {
                if (ex.isTimed) {
                    if (setNo >= ex.sets) {
                        completeExercise()
                        return
                    } else if (ex.restSec > 0) {
                        beginRest(ex.restSec)
                    } else {
                        setNo++
                        beginWork(ex.workSec)
                    }
                } else {
                    completeExercise()
                    return
                }
            }
            Phase.REST -> {
                setNo++
                if (ex.isReps) beginReps() else beginWork(ex.workSec)
            }
            Phase.REPS -> {
                if (setNo >= ex.sets) {
                    completeExercise()
                    return
                } else {
                    beginRest(ex.effectiveRest)
                }
            }
            else -> {}
        }
        updateAll()
    }

    /** Se cumplieron todas las series: el ejercicio se marca solo. */
    private fun completeExercise() {
        done[idx] = true
        moveToNext()
    }

    private fun skipExercise() {
        if (phase == Phase.FINISHED) return
        moveToNext()
    }

    private fun moveToNext() {
        idx++
        if (idx >= items.size) {
            phase = Phase.FINISHED
            beep(600)
            updateAll()
            showSummary(false)
        } else {
            startExercise()
            updateAll()
        }
    }

    // ------------------------------------------------------------ resumen

    private fun showSummary(allowContinue: Boolean) {
        val wasPaused = paused
        paused = true
        SessionLogic.showSummary(
            this,
            items,
            done,
            elapsed,
            if (allowContinue) "Seguir entrenando" else "Salir sin guardar",
            {
                if (allowContinue) {
                    paused = wasPaused
                } else {
                    finish()
                }
            },
            {
                setResult(RESULT_OK)
                finish()
            }
        )
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        AlertDialog.Builder(this, android.R.style.Theme_Material_Dialog_Alert)
            .setTitle("¿Salir del entrenamiento?")
            .setMessage("Se perderá el avance de esta sesión.")
            .setPositiveButton("Salir") { _, _ -> finish() }
            .setNegativeButton("Continuar", null)
            .show()
    }

    // ------------------------------------------------------------ pantalla

    private fun fmt(totalSec: Int): String =
        String.format("%02d:%02d", totalSec / 60, totalSec % 60)

    private fun fmtShort(sec: Int): String =
        if (sec >= 60) String.format("%d:%02d", sec / 60, sec % 60) else sec.toString()

    private fun updateTimerText() {
        bigTimer.text = fmtShort(maxOf(remaining, 0))
    }

    private fun beep(ms: Int) {
        tone?.startTone(ToneGenerator.TONE_PROP_BEEP, ms)
    }

    private fun updateAll() {
        progress.max = items.size
        progress.progress = minOf(idx, items.size)
        buildChecklist()

        if (phase == Phase.FINISHED) {
            stepText.text = "¡Entrenamiento terminado!"
            exerciseName.text = "¡Buen trabajo! 💪"
            exerciseInfo.text = "Revisa qué ejercicios completaste para registrar la sesión."
            phaseText.text = "Tiempo total " + fmt(elapsed)
            bigTimer.text = "✓"
            setText.text = ""
            nextText.text = ""
            btnMain.text = "Revisar y registrar sesión"
            btnMain.visibility = View.VISIBLE
            btnSkip.visibility = View.GONE
            btnPause.visibility = View.GONE
            return
        }

        val item = items[idx]
        val ex = item.ex
        stepText.text = "Ejercicio ${idx + 1} de ${items.size} · ${Routines.all[item.zone].name}"
        exerciseName.text = ex.name
        exerciseInfo.text = ex.info

        when (phase) {
            Phase.WORK -> {
                if (ex.isTimed) {
                    phaseText.text = "¡Mantén!"
                    setText.text = "Serie $setNo de ${ex.sets}"
                    btnMain.visibility = View.GONE
                } else {
                    phaseText.text = "Calentamiento: a tu ritmo"
                    setText.text = ""
                    btnMain.text = "Listo ✓"
                    btnMain.visibility = View.VISIBLE
                }
                updateTimerText()
            }
            Phase.REST -> {
                phaseText.text = "Descanso"
                setText.text = "Luego: serie ${setNo + 1} de ${ex.sets}"
                btnMain.text = "Saltar descanso"
                btnMain.visibility = View.VISIBLE
                updateTimerText()
            }
            Phase.REPS -> {
                phaseText.text = "Serie $setNo de ${ex.sets}"
                bigTimer.text = "×${ex.reps}"
                val sideText = if (ex.side.isNotEmpty()) " " + ex.side else ""
                setText.text = ex.repLabel + sideText
                btnMain.text = "Serie lista ✓"
                btnMain.visibility = View.VISIBLE
            }
            else -> {}
        }
        btnSkip.visibility = View.VISIBLE
        btnPause.visibility = View.VISIBLE

        nextText.text = if (idx + 1 < items.size) {
            "Siguiente: " + items[idx + 1].ex.name
        } else {
            "¡Es el último ejercicio!"
        }
    }

    private fun buildChecklist() {
        checkList.removeAllViews()
        for ((i, item) in items.withIndex()) {
            val current = i == idx && phase != Phase.FINISHED
            val mark = when {
                done[i] -> "✓"
                current -> "▶"
                i < idx || phase == Phase.FINISHED -> "–"
                else -> "○"
            }
            val tv = TextView(this)
            tv.text = mark + "   " + item.ex.name
            tv.textSize = 14f
            tv.setPadding(dp(4), dp(5), dp(4), dp(5))
            tv.setTextColor(
                getColor(
                    when {
                        current -> R.color.green_light
                        done[i] -> R.color.green
                        else -> R.color.muted
                    }
                )
            )
            checkList.addView(tv)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(ticker)
        tone?.release()
        super.onDestroy()
    }
}
