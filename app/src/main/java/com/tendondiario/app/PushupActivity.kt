package com.tendondiario.app

import android.app.Activity
import android.graphics.Color
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import kotlin.math.ceil

/**
 * Metrónomo de flexiones.
 * Todo el audio (cuenta regresiva, tics por fase y alarma final) se genera de una vez en un
 * solo buffer, así los tiempos quedan exactos aunque la pantalla se demore en actualizarse.
 */
class PushupActivity : Activity() {

    companion object {
        // ---- Ajustes del ritmo (puedes cambiarlos) ----
        const val REPS = 20          // repeticiones
        const val DOWN = 3           // segundos bajando
        const val PAUSE = 1          // segundos de pausa abajo
        const val UP = 2             // segundos subiendo
        const val COUNT_IN = 3       // cuenta regresiva inicial: 3, 2, 1
        const val ALARM_SECONDS = 12 // duración máxima de la alarma final

        // ---- Tonos (Hz) ----
        const val F_COUNT = 440.0
        const val F_DOWN = 550.0     // bajada: tono normal
        const val F_PAUSE = 760.0    // pausa: un poco más alto
        const val F_UP = 1150.0      // subida: mucho más agudo

        const val RATE = 22050
    }

    private enum class State { IDLE, RUNNING, PAUSED, FINISHED }

    private var state = State.IDLE
    private var track: AudioTrack? = null
    private val handler = Handler(Looper.getMainLooper())

    private val repLen = DOWN + PAUSE + UP
    private val totalSec = COUNT_IN + REPS * repLen

    private lateinit var phaseText: TextView
    private lateinit var bigNumber: TextView
    private lateinit var repText: TextView
    private lateinit var progress: ProgressBar
    private lateinit var todayStatus: TextView
    private lateinit var btnStart: Button
    private lateinit var btnStop: Button

    private val colorDown = Color.parseColor("#38BDF8")
    private val colorPause = Color.parseColor("#FBBF24")
    private val colorUp = Color.parseColor("#2EE08A")

    private val poll = object : Runnable {
        override fun run() {
            if (state != State.RUNNING) return
            val t = track ?: return
            render(t.playbackHeadPosition.toDouble() / RATE)
            handler.postDelayed(this, 40L)
        }
    }

    private val alarmEnd = Runnable {
        if (state == State.FINISHED) {
            releaseTrack()
            state = State.IDLE
            resetUi()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_pushup)

        phaseText = findViewById(R.id.phaseText)
        bigNumber = findViewById(R.id.bigNumber)
        repText = findViewById(R.id.repText)
        progress = findViewById(R.id.repProgress)
        todayStatus = findViewById(R.id.todayStatus)
        btnStart = findViewById(R.id.btnStart)
        btnStop = findViewById(R.id.btnStop)

        findViewById<TextView>(R.id.pushInfo).text =
            "Recomendado: 2–3 s al bajar, pausa breve de 0–1 s y subida controlada/firme en 2 s.\n" +
                "Esta sesión: $DOWN s bajando · $PAUSE s pausa · $UP s subiendo × $REPS repeticiones " +
                "(≈ ${(totalSec + 59) / 60} min)."

        findViewById<Button>(R.id.btnBack).setOnClickListener { finish() }

        btnStart.setOnClickListener {
            when (state) {
                State.IDLE -> startSession()
                State.RUNNING -> pauseSession()
                State.PAUSED -> resumeSession()
                State.FINISHED -> {
                    handler.removeCallbacks(alarmEnd)
                    releaseTrack()
                    state = State.IDLE
                    resetUi()
                }
            }
        }
        btnStop.setOnClickListener {
            releaseTrack()
            state = State.IDLE
            resetUi()
        }

        resetUi()
    }

    // ------------------------------------------------------------ audio

    private fun addTone(
        buf: ShortArray,
        startSec: Double,
        freq: Double,
        durSec: Double,
        amp: Double,
        alarm: Boolean
    ) {
        val start = (startSec * RATE).toInt()
        val n = (durSec * RATE).toInt()
        val attack = maxOf(1, (0.004 * RATE).toInt())
        val release = (0.01 * RATE).toInt()
        for (i in 0 until n) {
            val idx = start + i
            if (idx >= buf.size) break
            val x = 2.0 * Math.PI * freq * i / RATE
            var s = Math.sin(x)
            if (alarm) s = (s + 0.5 * Math.sin(3.0 * x)) / 1.5
            val env = when {
                i < attack -> i.toDouble() / attack
                alarm -> if (i > n - release) (n - i).toDouble() / release else 1.0
                else -> Math.exp(-5.0 * i / n)
            }
            val v = (s * env * amp * 32767.0).toInt().coerceIn(-32768, 32767)
            buf[idx] = v.toShort()
        }
    }

    private fun buildAudio(): ShortArray {
        val buf = ShortArray((totalSec + ALARM_SECONDS) * RATE + RATE / 2)

        // Cuenta regresiva 3, 2, 1
        for (i in 0 until COUNT_IN) {
            addTone(buf, i.toDouble(), F_COUNT, 0.12, 0.7, false)
        }
        // Repeticiones: un tic por segundo, con tono distinto según la fase
        for (r in 0 until REPS) {
            val base = COUNT_IN + r * repLen
            for (i in 0 until DOWN) {
                addTone(buf, (base + i).toDouble(), F_DOWN, 0.09, 0.8, false)
            }
            for (i in 0 until PAUSE) {
                addTone(buf, (base + DOWN + i).toDouble(), F_PAUSE, 0.09, 0.8, false)
            }
            for (i in 0 until UP) {
                addTone(buf, (base + DOWN + PAUSE + i).toDouble(), F_UP, 0.09, 0.85, false)
            }
        }
        // Alarma final: 3 pitidos por segundo, alternando dos tonos
        val beeps = ALARM_SECONDS * 3
        for (k in 0 until beeps) {
            val t = totalSec + k / 3.0
            addTone(buf, t, if (k % 2 == 0) 1900.0 else 1400.0, 0.2, 0.95, true)
        }
        return buf
    }

    private fun releaseTrack() {
        handler.removeCallbacks(poll)
        val t = track
        if (t != null) {
            try {
                t.stop()
            } catch (e: IllegalStateException) {
                // ya estaba detenido
            }
            t.release()
        }
        track = null
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    // ------------------------------------------------------------ control

    private fun startSession() {
        releaseTrack()
        try {
            val data = buildAudio()
            val t = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(data.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            t.write(data, 0, data.size)
            track = t
            t.play()
        } catch (e: Exception) {
            Toast.makeText(this, "No se pudo iniciar el audio", Toast.LENGTH_LONG).show()
            releaseTrack()
            return
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        state = State.RUNNING
        updateButtons()
        handler.post(poll)
    }

    private fun pauseSession() {
        track?.pause()
        handler.removeCallbacks(poll)
        state = State.PAUSED
        updateButtons()
    }

    private fun resumeSession() {
        track?.play()
        state = State.RUNNING
        updateButtons()
        handler.post(poll)
    }

    private fun onSessionFinished() {
        state = State.FINISHED
        handler.removeCallbacks(poll)
        Store.markChallenge(this, "push")
        phaseText.text = "¡TERMINASTE!"
        phaseText.setTextColor(Color.WHITE)
        bigNumber.text = "✓"
        repText.text = "$REPS de $REPS repeticiones"
        progress.max = REPS
        progress.progress = REPS
        todayStatus.text = "🟥 Flexiones de hoy registradas en el calendario"
        updateButtons()
        // La alarma ya está sonando; se apaga sola al terminar su buffer.
        handler.postDelayed(alarmEnd, ALARM_SECONDS * 1000L)
    }

    // ------------------------------------------------------------ pantalla

    private fun render(sec: Double) {
        if (sec >= totalSec) {
            onSessionFinished()
            return
        }
        progress.max = REPS
        if (sec < COUNT_IN) {
            phaseText.text = "PREPÁRATE"
            phaseText.setTextColor(Color.WHITE)
            bigNumber.text = ceil(COUNT_IN - sec).toInt().toString()
            repText.text = "Repetición 0 de $REPS"
            progress.progress = 0
            return
        }
        val rel = sec - COUNT_IN
        val r = (rel / repLen).toInt()
        val within = rel - r * repLen
        val label: String
        val color: Int
        val remaining: Double
        when {
            within < DOWN -> {
                label = "BAJA ↓"
                color = colorDown
                remaining = DOWN - within
            }
            within < DOWN + PAUSE -> {
                label = "PAUSA"
                color = colorPause
                remaining = DOWN + PAUSE - within
            }
            else -> {
                label = "SUBE ↑"
                color = colorUp
                remaining = repLen - within
            }
        }
        phaseText.text = label
        phaseText.setTextColor(color)
        bigNumber.text = ceil(remaining).toInt().toString()
        repText.text = "Repetición ${minOf(r + 1, REPS)} de $REPS"
        progress.progress = minOf(r, REPS)
    }

    private fun updateButtons() {
        when (state) {
            State.IDLE -> {
                btnStart.text = "Iniciar"
                btnStop.visibility = View.GONE
            }
            State.RUNNING -> {
                btnStart.text = "Pausar"
                btnStop.visibility = View.VISIBLE
            }
            State.PAUSED -> {
                btnStart.text = "Reanudar"
                btnStop.visibility = View.VISIBLE
            }
            State.FINISHED -> {
                btnStart.text = "Detener alarma"
                btnStop.visibility = View.GONE
            }
        }
    }

    private fun resetUi() {
        phaseText.text = "LISTO"
        phaseText.setTextColor(Color.WHITE)
        bigNumber.text = REPS.toString()
        repText.text = "$REPS repeticiones"
        progress.max = REPS
        progress.progress = 0
        todayStatus.text = if (Store.challengeDoneToday(this, "push")) {
            "🟥 Hoy ya registraste tus flexiones"
        } else {
            ""
        }
        updateButtons()
    }

    override fun onPause() {
        super.onPause()
        if (state == State.RUNNING) {
            pauseSession()
        } else if (state == State.FINISHED) {
            handler.removeCallbacks(alarmEnd)
            releaseTrack()
            state = State.IDLE
            resetUi()
        }
    }

    override fun onDestroy() {
        handler.removeCallbacks(alarmEnd)
        releaseTrack()
        super.onDestroy()
    }
}
