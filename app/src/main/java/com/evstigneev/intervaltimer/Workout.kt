package com.evstigneev.intervaltimer

import java.util.Locale

data class Workout(val work: Int, val rest: Int, val rounds: Int) {
    companion object {
        val WORK_RANGE = 1..3600
        val REST_RANGE = 0..3600
        val ROUNDS_RANGE = 1..99

        fun valid(work: Int, rest: Int, rounds: Int) =
            work in WORK_RANGE && rest in REST_RANGE && rounds in ROUNDS_RANGE
    }

    init {
        require(valid(work, rest, rounds))
    }

    val duration = work * rounds + rest * (rounds - 1)
    val durationMs = duration * 1000L

    fun phaseAt(elapsedMs: Long): Phase? {
        if (elapsedMs >= durationMs) return null
        val cycle = (work + rest) * 1000L
        val round = (elapsedMs / cycle).toInt() + 1
        val position = elapsedMs % cycle
        val resting = position >= work * 1000L
        val end = if (resting) cycle else work * 1000L
        return Phase(round, resting, end - position)
    }

    fun progress(phase: Phase, max: Int): Int {
        val lengthMs = (if (phase.resting) rest else work) * 1000L
        return (phase.remainingMs * max / lengthMs).toInt()
    }
}

data class Phase(val round: Int, val resting: Boolean, val remainingMs: Long) {
    val remainingSeconds: Int get() = ((remainingMs + 999) / 1000).toInt()
}

fun formatTime(seconds: Int): String {
    if (seconds == 3600) return "60:00"
    val mmss = String.format(Locale.ROOT, "%02d:%02d", seconds / 60 % 60, seconds % 60)
    return if (seconds < 3600) mmss else "${seconds / 3600}:$mmss"
}
