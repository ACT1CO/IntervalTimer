package com.evstigneev.intervaltimer

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.evstigneev.intervaltimer.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val prefs by lazy { getPreferences(MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        showContent(binding.root)
        with(binding) {
            work.setText(prefs.getInt("work", 20).toString())
            rest.setText(prefs.getInt("rest", 10).toString())
            rounds.setText(prefs.getInt("rounds", 8).toString())
            sound.isChecked = prefs.getBoolean("sound", true)

            bindStep(work, workMinus, workPlus, R.string.work, 5, Workout.WORK_RANGE)
            bindStep(rest, restMinus, restPlus, R.string.rest, 5, Workout.REST_RANGE)
            bindStep(rounds, roundsMinus, roundsPlus, R.string.rounds, 1, Workout.ROUNDS_RANGE)
            preset1.setOnClickListener { preset(20, 10) }
            preset2.setOnClickListener { preset(40, 20) }
            preset3.setOnClickListener { preset(45, 15) }
            about.setOnClickListener { startActivity(Intent(this@MainActivity, AuthorsActivity::class.java)) }
            start.setOnClickListener { readPlan()?.let { launchWorkout(it) } }
        }
        updateTotal()
    }

    private fun bindStep(field: EditText, minus: Button, plus: Button, label: Int, step: Int, range: IntRange) {
        fun adjust(delta: Int) {
            val current = field.text.toString().toIntOrNull()?.coerceIn(range) ?: range.first
            field.setText((current + delta).coerceIn(range).toString())
        }
        minus.contentDescription = getString(R.string.less, getString(label))
        plus.contentDescription = getString(R.string.more, getString(label))
        minus.setOnClickListener { adjust(-step) }
        plus.setOnClickListener { adjust(step) }
        field.doAfterTextChanged { updateTotal() }
    }

    private fun preset(active: Int, pause: Int) {
        binding.work.setText(active.toString())
        binding.rest.setText(pause.toString())
    }

    private fun readPlan(): Workout? {
        val work = binding.work.text.toString().toIntOrNull() ?: return null
        val rest = binding.rest.text.toString().toIntOrNull() ?: return null
        val rounds = binding.rounds.text.toString().toIntOrNull() ?: return null
        return if (Workout.valid(work, rest, rounds)) Workout(work, rest, rounds) else null
    }

    private fun updateTotal() {
        val workout = readPlan()
        binding.total.text = workout?.let { formatTime(it.duration) } ?: getString(R.string.empty_time)
        binding.error.isVisible = workout == null
        binding.start.isEnabled = workout != null
        binding.start.alpha = if (workout != null) 1f else 0.4f
    }

    private fun launchWorkout(workout: Workout) {
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(binding.root.windowToken, 0)
        currentFocus?.clearFocus()
        val sound = binding.sound.isChecked
        prefs.edit().putInt("work", workout.work).putInt("rest", workout.rest)
            .putInt("rounds", workout.rounds).putBoolean("sound", sound).apply()
        startActivity(Intent(this, TimerActivity::class.java).apply {
            putExtra("work", workout.work)
            putExtra("rest", workout.rest)
            putExtra("rounds", workout.rounds)
            putExtra("sound", sound)
        })
    }
}
