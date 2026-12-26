package com.evstigneev.intervaltimer

import android.content.res.ColorStateList
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.CountDownTimer
import android.os.SystemClock
import android.util.Log
import androidx.activity.addCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.evstigneev.intervaltimer.databinding.ActivityTimerBinding

class TimerActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTimerBinding
    private lateinit var plan: Workout
    private var countdown: CountDownTimer? = null
    private var tone: ToneGenerator? = null
    private var elapsedMs = 0L
    private var originMs = 0L
    private var previousPhase: Phase? = null

    private var lastRunning: Boolean? = null

    // Положение дуги зависит от времени, а не от количества нарисованных кадров.
    // Между сменами фаз обновляется только индикатор.
    private val moveRing = object : Runnable {
        override fun run() {
            if (countdown == null) return
            val elapsed = SystemClock.elapsedRealtime() - originMs
            val phase = plan.phaseAt(elapsed)
            if (phase == null) {
                binding.ring.progress = 0
                return
            }
            if (phase.round != previousPhase?.round || phase.resting != previousPhase?.resting) {
                // На границе не ждём очередного onTick для смены цвета и сигнала.
                elapsedMs = elapsed
                render()
            }
            binding.ring.progress = plan.progress(phase, binding.ring.max)
            binding.ring.postOnAnimation(this)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTimerBinding.inflate(layoutInflater)
        showContent(binding.root)
        plan = Workout(
            intent.getIntExtra("work", 20),
            intent.getIntExtra("rest", 10),
            intent.getIntExtra("rounds", 8)
        )
        if (intent.getBooleanExtra("sound", true)) {
            tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 75) }
                .onFailure { Log.w("TempoAudio", "ToneGenerator unavailable", it) }.getOrNull()
        }
        binding.pause.setOnClickListener {
            if (countdown == null) resumeTimer() else pauseTimer()
        }
        binding.reset.setOnClickListener { confirmReset() }
        binding.again.setOnClickListener {
            elapsedMs = 0L
            previousPhase = null
            binding.result.isVisible = false
            binding.session.isVisible = true
            binding.root.scrollTo(0, 0)
            resumeTimer()
        }
        binding.edit.setOnClickListener { finish() }
        onBackPressedDispatcher.addCallback(this) {
            if (binding.result.isVisible) finish() else confirmReset()
        }

        if (savedInstanceState == null) {
            resumeTimer()
        } else {
            // После поворота продолжаем только по команде пользователя.
            elapsedMs = savedInstanceState.getLong("elapsed")
            render()
        }
    }

    private fun resumeTimer() {
        if (countdown != null || elapsedMs >= plan.durationMs) return
        originMs = SystemClock.elapsedRealtime() - elapsedMs
        binding.root.keepScreenOn = true
        // Один отсчёт на весь план. Переходы между фазами не накапливают задержку.
        countdown = object : CountDownTimer(plan.durationMs - elapsedMs, 100L) {
            override fun onTick(millisUntilFinished: Long) {
                elapsedMs = maxOf(elapsedMs, plan.durationMs - millisUntilFinished)
                render()
            }

            override fun onFinish() {
                elapsedMs = plan.durationMs
                render()
            }
        }
        countdown?.start()
        binding.ring.postOnAnimation(moveRing)
        render()
    }

    private fun pauseTimer() {
        val timer = countdown ?: return
        timer.cancel()
        binding.ring.removeCallbacks(moveRing)
        // Учитываем время от последнего onTick до нажатия «Пауза».
        elapsedMs = (SystemClock.elapsedRealtime() - originMs).coerceAtMost(plan.durationMs)
        countdown = null
        binding.root.keepScreenOn = false
        render()
    }

    private fun confirmReset() {
        val wasRunning = countdown != null
        pauseTimer()
        if (binding.result.isVisible) return
        AlertDialog.Builder(this).setTitle(R.string.confirm_reset).setMessage(R.string.reset_info)
            .setPositiveButton(R.string.confirm) { _, _ -> finish() }
            .setNegativeButton(R.string.cancel) { _, _ -> if (wasRunning) resumeTimer() }
            .setOnCancelListener { if (wasRunning) resumeTimer() }.show()
    }

    private fun signal(done: Boolean) {
        val generator = tone ?: return
        val type = if (done) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
        val accepted = generator.startTone(type, if (done) 400 else 160)
        Log.d("TempoAudio", "startTone(type=$type) accepted=$accepted")
    }

    private fun render() {
        val phase = plan.phaseAt(elapsedMs)
        if (phase == null) {
            if (countdown != null) signal(true)
            countdown = null
            binding.ring.removeCallbacks(moveRing)
            binding.root.keepScreenOn = false
            binding.session.isVisible = false
            binding.result.isVisible = true
            binding.details.text = getString(R.string.finished_detail, plan.rounds, formatTime(plan.duration))
            binding.root.scrollTo(0, 0)
            return
        }
        val running = countdown != null
        val changed = phase.round != previousPhase?.round || phase.resting != previousPhase?.resting
        if (changed) {
            if (running) signal(false)
            val color = getColor(if (phase.resting) R.color.rest else R.color.work)
            binding.ring.progressTintList = ColorStateList.valueOf(color)
            binding.round.text = getString(R.string.round, phase.round, plan.rounds)
            binding.next.text = when {
                phase.round == plan.rounds -> getString(R.string.last)
                phase.resting || plan.rest == 0 ->
                    getString(R.string.next, getString(R.string.work), formatTime(plan.work))
                else -> getString(R.string.next, getString(R.string.rest), formatTime(plan.rest))
            }
        }
        if (changed || previousPhase?.remainingSeconds != phase.remainingSeconds) {
            binding.time.text = formatTime(phase.remainingSeconds)
        }
        if (changed || lastRunning != running) {
            val label = getString(if (phase.resting) R.string.rest else R.string.work)
            binding.phase.text = if (running) label else getString(R.string.paused, label)
            binding.pause.setText(if (running) R.string.pause else R.string.resume)
            binding.ring.progress = plan.progress(phase, binding.ring.max)
        }
        lastRunning = running
        previousPhase = phase
    }

    override fun onPause() {
        pauseTimer()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("elapsed", elapsedMs)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        binding.ring.removeCallbacks(moveRing)
        countdown?.cancel()
        tone?.release()
        super.onDestroy()
    }
}
