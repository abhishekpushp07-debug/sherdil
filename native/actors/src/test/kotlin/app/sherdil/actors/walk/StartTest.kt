package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.DT
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** A foe has his full speed in one tick, whatever he did before. The rules let him run off in the very tick in which he gets up. */
class StartTest {
    private val speeds = FoeKind.entries.map { it.speed }.distinct().sorted()

    /** For how long he was in the air at a stretch, and for how many ticks of that with both boots behind him. */
    private class Shown(val name: String, val air: Double, val behind: Double)

    private fun starts(before: Stance, stance: Stance, speed: Double, by: Int, man: Long): Shown {
        val world = field(Vec2(5.0, 5.0), listOf(ScenarioFoe(man, FoeKind.PEHREDAR, Vec2(50.0, 50.0))))
        val foe = world.foe(man)!!.also { it.heading = 0.0 }
        val walker = Walker(man, 7).also { it.observe(world) }
        val goal = forward(Math.toRadians(by.toDouble()))
        val figures = (1..75).flatMap { tick ->
            Rules.BASE.step(world, Input(holdFire = true))
            foe.stance = if (tick < 30) before else stance
            if (tick >= 30) {
                foe.heading += turn(foe.heading, Math.toRadians(by.toDouble())).coerceIn(-0.14, 0.14)
                foe.velocity = goal * speed
                foe.pos += foe.velocity * DT
            }
            walker.observe(world)
            if (tick < 30) emptyList() else (1..4).map { figure(walker.sample(it / 4.0)) }
        }
        var behind = 0
        var most = 0
        for (man in figures) {
            fun trails(ankle: Joint) = (man[PELVIS].x - man[ankle].x) * goal.x + (man[PELVIS].z - man[ankle].z) * goal.y > 0.1
            behind = if (man.loaded.isEmpty() && trails(LEFT_ANKLE) && trails(RIGHT_ANKLE)) behind + 1 else 0
            most = max(most, behind)
        }
        return Shown("man $man, $speed m/s to $by", Measure(figures, DT / 4).flight().value, most / 4.0)
    }

    /** Each limit is the level measured here, and not one that anyone set. */
    private fun hold(before: Stance, stance: Stance, air: Double, behind: Double) {
        val cases = speeds.flatMap { speed -> (0 until 360 step 15).flatMap { by -> (1L..5L).map { starts(before, stance, speed, by, it) } } }
        val floats = cases.filter { it.air > air }.sortedByDescending { it.air }
        val hangs = cases.filter { it.behind > behind }.sortedByDescending { it.behind }
        assertTrue(floats.isEmpty(), "${floats.size} of ${cases.size} float: " + floats.take(4).joinToString { "${it.name}: %.0f ms".format(it.air) })
        assertTrue(hangs.isEmpty(), "${hangs.size} of ${cases.size} hang with both boots behind: " + hangs.take(4).joinToString { "${it.name}: ${it.behind} ticks" })
    }

    @Test fun `a foe who gets up from the ground runs off on his feet`() = hold(Stance.PRONE, Stance.STAND, 235.0, 4.5)
    @Test fun `a foe who rests runs off on his feet`() = hold(Stance.STAND, Stance.STAND, 226.0, 2.0)
    @Test fun `a foe who rises from a crouch runs off on his feet`() = hold(Stance.CROUCH, Stance.STAND, 292.0, 5.0)
    @Test fun `a foe who stays crouched moves off on his feet`() = hold(Stance.CROUCH, Stance.CROUCH, 225.0, 4.5)
}
