package com.evstigneev.intervaltimer

data class Workout(val work: Int, val rest: Int, val rounds: Int) {
    init {
        require(work in 1..3600 && rest in 0..3600 && rounds in 1..99)
    }

    val duration = work * rounds + rest * (rounds - 1)

    fun phaseAt(elapsedMs: Long): Phase? {
        if (elapsedMs >= duration * 1000L) return null
        val cycle = (work + rest) * 1000L
        val round = (elapsedMs / cycle).toInt() + 1
        val position = elapsedMs % cycle
        val resting = position >= work * 1000L
        val end = if (resting) cycle else work * 1000L
        return Phase(round, resting, end - position)
    }
}

data class Phase(val round: Int, val resting: Boolean, val remainingMs: Long)
