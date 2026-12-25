package com.evstigneev.intervaltimer

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var work: EditText
    private lateinit var rest: EditText
    private lateinit var rounds: EditText
    private lateinit var sound: CheckBox
    private lateinit var root: ScrollView
    private val prefs by lazy { getPreferences(MODE_PRIVATE) }
    private var tone: ToneGenerator? = null

    private var plan: Workout? = null
    private var elapsedMs = 0L
    private var startedAt: Long? = null
    private var previousPhase: Phase? = null
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable { drawTimer() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        root = findViewById(R.id.root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.ime() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        work = findViewById(R.id.work)
        rest = findViewById(R.id.rest)
        rounds = findViewById(R.id.rounds)
        sound = findViewById(R.id.sound)
        work.setText(prefs.getInt("work", 20).toString())
        rest.setText(prefs.getInt("rest", 10).toString())
        rounds.setText(prefs.getInt("rounds", 8).toString())
        sound.isChecked = prefs.getBoolean("sound", true)

        bindStep(work, R.id.workMinus, R.id.workPlus, R.string.work, 5, 1..3600)
        bindStep(rest, R.id.restMinus, R.id.restPlus, R.string.rest, 5, 0..3600)
        bindStep(rounds, R.id.roundsMinus, R.id.roundsPlus, R.string.rounds, 1, 1..99)
        click(R.id.preset1) { preset(20, 10) }
        click(R.id.preset2) { preset(40, 20) }
        click(R.id.preset3) { preset(45, 15) }
        click(R.id.about) {
            AlertDialog.Builder(this).setTitle(R.string.app_name).setMessage(R.string.credits)
                .setPositiveButton(android.R.string.ok, null).show()
        }
        click(R.id.start) { readPlan()?.let { start(it) } }
        click(R.id.pause) {
            if (startedAt == null) resumeTimer() else pauseTimer()
        }
        click(R.id.stop) { confirmStop() }
        click(R.id.again) { plan?.let { start(it) } }
        click(R.id.edit) { showSetup() }
        onBackPressedDispatcher.addCallback(this) {
            when {
                plan == null -> finish()
                findViewById<View>(R.id.result).isVisible -> showSetup()
                else -> confirmStop()
            }
        }
        updateTotal()
        // Восстановленная тренировка ждёт явного продолжения.
        if (savedInstanceState?.containsKey("elapsed") == true) {
            plan = readPlan()
            elapsedMs = savedInstanceState.getLong("elapsed")
            drawTimer()
        }
    }

    private fun click(id: Int, action: () -> Unit) {
        findViewById<Button>(id).setOnClickListener { action() }
    }

    private fun bindStep(field: EditText, minus: Int, plus: Int, label: Int, step: Int, range: IntRange) {
        fun adjust(delta: Int) {
            val current = field.text.toString().toIntOrNull()?.coerceIn(range) ?: range.first
            field.setText((current + delta).coerceIn(range).toString())
        }
        findViewById<Button>(minus).contentDescription = getString(R.string.less, getString(label))
        findViewById<Button>(plus).contentDescription = getString(R.string.more, getString(label))
        click(minus) { adjust(-step) }
        click(plus) { adjust(step) }
        field.doAfterTextChanged { updateTotal() }
    }

    private fun preset(active: Int, pause: Int) {
        work.setText(active.toString())
        rest.setText(pause.toString())
    }

    private fun readPlan(): Workout? {
        val w = work.text.toString().toIntOrNull() ?: return null
        val r = rest.text.toString().toIntOrNull() ?: return null
        val n = rounds.text.toString().toIntOrNull() ?: return null
        return if (w in 1..3600 && r in 0..3600 && n in 1..99) Workout(w, r, n) else null
    }

    private fun updateTotal() {
        val workout = readPlan()
        findViewById<TextView>(R.id.total).text =
            workout?.let { formatTime(it.duration) } ?: getString(R.string.empty_time)
        findViewById<View>(R.id.error).isVisible = workout == null
        findViewById<Button>(R.id.start).apply {
            isEnabled = workout != null
            alpha = if (isEnabled) 1f else 0.4f
        }
    }

    private fun show(screen: Int) {
        if (findViewById<View>(screen).isVisible) return
        findViewById<View>(R.id.setup).isVisible = screen == R.id.setup
        findViewById<View>(R.id.session).isVisible = screen == R.id.session
        findViewById<View>(R.id.result).isVisible = screen == R.id.result
        root.scrollTo(0, 0)
    }

    private fun start(workout: Workout) {
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(root.windowToken, 0)
        currentFocus?.clearFocus()
        prefs.edit().putInt("work", workout.work).putInt("rest", workout.rest)
            .putInt("rounds", workout.rounds).putBoolean("sound", sound.isChecked).apply()
        plan = workout
        elapsedMs = 0L
        previousPhase = null
        resumeTimer()
    }

    private fun resumeTimer() {
        startedAt = SystemClock.elapsedRealtime()
        root.keepScreenOn = true
        drawTimer()
    }

    private fun elapsedNow() = elapsedMs + (startedAt?.let { SystemClock.elapsedRealtime() - it } ?: 0L)

    private fun pauseTimer() {
        if (startedAt == null) return
        elapsedMs = elapsedNow()
        startedAt = null
        root.keepScreenOn = false
        handler.removeCallbacks(tick)
        drawTimer()
    }

    private fun showSetup() {
        pauseTimer()
        plan = null
        show(R.id.setup)
    }

    private fun confirmStop() {
        val running = startedAt != null
        pauseTimer()
        if (findViewById<View>(R.id.result).isVisible) return
        AlertDialog.Builder(this).setTitle(R.string.confirm_stop).setMessage(R.string.stop_info)
            .setPositiveButton(R.string.yes) { _, _ -> showSetup() }
            .setNegativeButton(R.string.cancel) { _, _ -> if (running) resumeTimer() }
            .setOnCancelListener { if (running) resumeTimer() }.show()
    }

    private fun signal(done: Boolean) {
        if (!sound.isChecked) return
        if (tone == null) {
            tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 75) }.getOrNull()
        }
        val type = if (done) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_BEEP
        tone?.startTone(type, if (done) 400 else 160)
    }

    private fun drawTimer() {
        val workout = plan ?: return
        // Задержка перерисовки не меняет момент окончания интервала.
        val phase = workout.phaseAt(elapsedNow())
        if (phase == null) {
            if (startedAt != null) signal(true)
            startedAt = null
            elapsedMs = workout.duration * 1000L
            root.keepScreenOn = false
            findViewById<TextView>(R.id.details).text =
                getString(R.string.finished_detail, workout.rounds, formatTime(workout.duration))
            show(R.id.result)
            return
        }
        show(R.id.session)
        val running = startedAt != null
        if (running && (phase.round != previousPhase?.round || phase.resting != previousPhase?.resting)) {
            signal(false)
        }
        previousPhase = phase
        val label = getString(if (phase.resting) R.string.rest else R.string.work)
        val length = if (phase.resting) workout.rest else workout.work
        val color = getColor(if (phase.resting) R.color.rest else R.color.work)
        findViewById<TimerRing>(R.id.ring).show(phase.remainingMs / (length * 1000f), color)
        findViewById<TextView>(R.id.round).text = getString(R.string.round, phase.round, workout.rounds)
        findViewById<TextView>(R.id.phase).text = if (running) label else getString(R.string.paused, label)
        findViewById<TextView>(R.id.time).text = formatTime(((phase.remainingMs + 999) / 1000).toInt())
        findViewById<TextView>(R.id.next).text = when {
            phase.round == workout.rounds -> getString(R.string.last)
            phase.resting || workout.rest == 0 -> getString(R.string.next, getString(R.string.work), formatTime(workout.work))
            else -> getString(R.string.next, getString(R.string.rest), formatTime(workout.rest))
        }
        findViewById<Button>(R.id.pause).setText(if (running) R.string.pause else R.string.resume)
        if (running) handler.postDelayed(tick, 100)
    }

    private fun formatTime(seconds: Int): String {
        if (seconds == 3600) return "60:00"
        val mmss = String.format(Locale.ROOT, "%02d:%02d", seconds / 60 % 60, seconds % 60)
        return if (seconds < 3600) mmss else "${seconds / 3600}:$mmss"
    }

    override fun onPause() {
        pauseTimer()
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (plan != null) outState.putLong("elapsed", elapsedNow())
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        tone?.release()
        super.onDestroy()
    }
}
