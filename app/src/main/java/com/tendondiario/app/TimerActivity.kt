package com.tendondiario.app

import android.app.Activity
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.CountDownTimer
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

class TimerActivity : Activity() {

    private var timer: CountDownTimer? = null
    private var tone: ToneGenerator? = null

    private var sets = 1
    private var work = 30
    private var rest = 0
    private var currentSet = 1
    private var resting = false
    private var running = false

    private lateinit var phaseText: TextView
    private lateinit var timeText: TextView
    private lateinit var setText: TextView
    private lateinit var btnStart: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_timer)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        sets = intent.getIntExtra("sets", 1)
        work = intent.getIntExtra("work", 30)
        rest = intent.getIntExtra("rest", 0)

        findViewById<TextView>(R.id.timerTitle).text = intent.getStringExtra("name") ?: ""
        findViewById<TextView>(R.id.timerInfo).text = intent.getStringExtra("info") ?: ""
        phaseText = findViewById(R.id.phaseText)
        timeText = findViewById(R.id.timeText)
        setText = findViewById(R.id.setText)
        btnStart = findViewById(R.id.btnStartStop)
        val btnClose = findViewById<Button>(R.id.btnClose)

        tone = try {
            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 80)
        } catch (e: RuntimeException) {
            null
        }

        resetView()

        btnStart.setOnClickListener {
            if (running) {
                stopTimer()
                resetView()
            } else {
                currentSet = 1
                resting = false
                running = true
                btnStart.text = "Detener"
                startPhase(work)
            }
        }
        btnClose.setOnClickListener {
            stopTimer()
            finish()
        }
    }

    private fun resetView() {
        phaseText.text = "Listo para empezar"
        timeText.text = work.toString()
        setText.text = "$sets series"
        btnStart.text = "Iniciar"
    }

    private fun startPhase(seconds: Int) {
        phaseText.text = if (resting) "Descanso" else "¡Mantén!"
        setText.text = "Serie $currentSet de $sets"
        timer?.cancel()
        timer = object : CountDownTimer(seconds * 1000L, 250L) {
            override fun onTick(millisUntilFinished: Long) {
                timeText.text = ((millisUntilFinished + 999) / 1000).toString()
            }

            override fun onFinish() {
                timeText.text = "0"
                beep(200)
                next()
            }
        }.start()
    }

    private fun next() {
        if (!resting) {
            if (currentSet >= sets) {
                finishAll()
                return
            }
            if (rest > 0) {
                resting = true
                startPhase(rest)
            } else {
                currentSet++
                startPhase(work)
            }
        } else {
            resting = false
            currentSet++
            startPhase(work)
        }
    }

    private fun finishAll() {
        running = false
        phaseText.text = "¡Ejercicio terminado! ✓"
        timeText.text = "✓"
        btnStart.text = "Repetir"
        beep(600)
        setResult(RESULT_OK)
    }

    private fun stopTimer() {
        timer?.cancel()
        running = false
    }

    private fun beep(ms: Int) {
        tone?.startTone(ToneGenerator.TONE_PROP_BEEP, ms)
    }

    override fun onDestroy() {
        timer?.cancel()
        tone?.release()
        super.onDestroy()
    }
}
