import com.evstigneev.intervaltimer.*

fun main() {
    val tabata = Workout(20, 10, 8)
    check(tabata.duration == 230)
    check(tabata.phaseAt(0) == Phase(1, false, 20000))
    check(tabata.phaseAt(19999) == Phase(1, false, 1))
    check(tabata.phaseAt(20000) == Phase(1, true, 10000))
    check(tabata.phaseAt(30000) == Phase(2, false, 20000))
    check(tabata.phaseAt(229999) == Phase(8, false, 1))
    check(tabata.phaseAt(230000) == null)
    check(Workout(5, 0, 3).phaseAt(5000) == Phase(2, false, 5000))
    check(Workout(1, 3600, 1).phaseAt(1000) == null)
    check(Workout(3600, 3600, 99).duration == 709200)
    check(runCatching { Workout(0, 10, 8) }.isFailure)
    check(runCatching { Workout(1, 3601, 8) }.isFailure)
    check(runCatching { Workout(1, 0, 100) }.isFailure)
    println("PASS 13 checks: duration, phase transitions, last interval, zero rest, single round, upper and lower bounds.")
}
