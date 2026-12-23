package app.sherdil.firstnight

import app.sherdil.rules.Routine
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The trench, where most players look into the yard for the first time. */
private val LIP = Vec2(84.0, 116.3)

class GuardsTest {
    /** Watches two rounds of each guard, and writes the times to build/ and a picture for each second. */
    private fun watch(name: String, mission: Mission, lookout: Vec2, stance: Stance) {
        val guards = Guards(mission, lookout, stance)
        val film = GuardsFilm(name)
        while (!guards.twoRounds) {
            check(guards.world.tick < 3000) { "A guard has not walked two rounds in 100 s" }
            guards.step()
            if (guards.world.tick % TICKS_PER_SECOND == 0L) film.shoot(guards)
        }
        film.write()
        File("build/$name.txt").writeText(buildString {
            for (id in listOf(101L, 102L)) for (stop in guards.pauses(id)) {
                append("%d stands at (%.1f, %.1f) from %.1f s for %d ticks\n".format(id, stop.at.x, stop.at.y, stop.from / 30.0, stop.ticks))
            }
            append("Ticks on which he saw: ${guards.seen}\n")
        })

        for (id in listOf(101L, 102L)) {
            val stops = guards.pauses(id)
            assertEquals(setOf(0, 1), stops.map { guards.end(id, it) }.toSet(), "$id does not stop at both ends")
            assertTrue(stops.zipWithNext().all { (one, next) -> guards.end(id, one) != guards.end(id, next) }, "$id stops at one end twice")
            for (stop in stops) assertTrue(stop.ticks in 4 * TICKS_PER_SECOND..5 * TICKS_PER_SECOND, "$id stands ${stop.ticks} ticks at ${stop.at}, not 4 s and the time to turn")
        }
        assertTrue(guards.seen.keys.any { it.size == 1 }, "He never sees exactly one of them: ${guards.seen}")
    }

    @Test
    fun `Guards · each rests 4 s at both ends, and from the trench only one is seen at times`() =
        watch("guards", NEW_BEAT, LIP, Stance.STAND)

    // Goes with everything below it, once the map has the new beat. Then NEW_BEAT above becomes chowki7().
    @Test
    fun `Guards · with the beats of today only one is seen from the end of the snowbank at times`() =
        watch("guards-today", chowki7(), BANK_END, Stance.CROUCH)
}

/** The west end of the snowbank, on the quiet way to the armoury. */
private val BANK_END = Vec2(53.0, 104.8)

/** STAND-IN for the map with the new beat: the second guard also goes behind the signal hut. */
private val NEW_BEAT = chowki7().let { night ->
    val beat = listOf(Vec2(70.0, 97.0), Vec2(84.0, 90.5))
    night.copy(scenario = night.scenario.copy(foes = night.scenario.foes.map { if (it.id == 102L) it.copy(pos = beat[0], routine = Routine.Patrol(beat)) else it }))
}
