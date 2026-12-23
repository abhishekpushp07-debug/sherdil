package app.sherdil.actors.walk

import app.sherdil.rules.DT
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Vec2
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Foes on their rounds, and a target that is lost while he walks. */
class PatrolTest {
    private class Patrol(val figures: List<Figure>, val contacts: List<Contact>, val from: Int, val to: Int) {
        val measure get() = Measure(figures, 1 / 60.0)
    }

    /** He turns on the spot before he goes, as the minds of the foes make him, walks right onto each place and waits there. */
    private fun patrol(speed: Double, bearing: Int, wait: Int, first: Double, turnRate: Double = 4 * PI / 3): Patrol {
        val from = Vec2(50.0, 50.0)
        val way = Vec2(StrictMath.sin(bearing * PI / 180), -StrictMath.cos(bearing * PI / 180))
        val corner = from + Vec2(first, 0.0)
        val goals = listOf(corner, corner + way * 3.0)
        val world = field(Vec2(5.0, 5.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, from)))
        val foe = world.foe(5)!!.also { it.heading = PI / 2 }
        val walker = Walker(5, 7).also { it.observe(world) }
        val figures = mutableListOf<Figure>()
        val contacts = mutableListOf<Contact>()
        var goal = 0
        var rest = 5
        var arrived = 0
        var tick = 0
        var end = 400
        while (++tick < end) {
            Rules.BASE.step(world, Input(holdFire = true))
            val gap = goals[min(goal, 1)] - foe.pos
            val before = foe.pos
            if (rest > 0) rest--
            else if (goal < 2) {
                val heading = headingOf(gap)
                foe.heading += turn(foe.heading, heading).coerceIn(-turnRate * DT, turnRate * DT)
                if (abs(turn(foe.heading, heading)) < SET_OFF) foe.pos += gap * min(1.0, speed * DT / gap.length)
                if (distance(foe.pos, goals[goal]) < 1e-9) {
                    if (goal == 0) arrived = tick
                    goal++
                    if (goal == 2) end = tick + 30
                    rest = wait
                }
            }
            foe.velocity = (foe.pos - before) * (1 / DT)
            walker.observe(world)
            contacts += walker.contacts
            for (i in 1..2) figures += figure(walker.sample(i / 2.0))
        }
        assertEquals(2, goal, "He finishes his round")
        return Patrol(figures, contacts, arrived, end)
    }

    private fun rounds(speeds: List<Double>) = speeds.flatMap { speed ->
        listOf(90, 0, 180, 225, 270).flatMap { bearing ->
            listOf(0, 20).flatMap { wait -> (0..5).map { "$speed m/s to $bearing after $wait, place $it" to patrol(speed, bearing, wait, 3 + it * 0.3) } }
        }
    }

    private fun hold(limit: Double, cases: List<Pair<String, Worst>>, sign: Int = 1) {
        val broken = cases.filter { sign * it.second.value > sign * limit }.sortedByDescending { sign * it.second.value }
        assertTrue(broken.isEmpty(), "${broken.size} of ${cases.size} cases pass $limit: ${broken.take(3)}")
    }

    private fun hold(limit: Double, takes: List<Pair<String, Measure>>, sign: Int = 1, of: (Measure) -> Worst) =
        hold(limit, takes.map { (name, take) -> name to of(take) }, sign)

    private fun holds(takes: List<Pair<String, Measure>>) {
        hold(5.0, takes) { it.slide() }
        hold(16.0, takes) { it.speed(true, BOOTS) }
        hold(5.0, takes, -1) { it.leastBend() }
        hold(45.0, takes) { it.kneeOffToes() }
    }

    @Test fun `boots hold and knees bend on every round of a patrol`() =
        holds(rounds(listOf(1.4, 2.8, 3.4)).map { it.first to it.second.measure })

    @Test fun `a walking foe on his round is never in the air and his hips stay level`() {
        val takes = rounds(listOf(1.4, 2.8)).map { it.first to it.second.measure }
        hold(0.0, takes) { it.flight() }
        hold(15.0, takes) { it.pelvisStep() }
    }

    @Test fun `a slow man turns on the spot without a hop`() {
        val takes = listOf(0, 180, 270).flatMap { bearing ->
            (0..5).map { "to $bearing, place $it" to patrol(2.8, bearing, 10, 1.5 + it * 0.3, PI / 3).measure }
        }
        holds(takes)
        hold(0.0, takes) { it.flight() }
    }

    @Test fun `at the end of his round he stands on both boots`() {
        for ((name, patrol) in rounds(listOf(2.8, 3.4))) assertEquals(6, patrol.figures.last().loaded.size, name)
    }

    @Test fun `a walking man who loses his target keeps his boots still`() = holds(losses(Gait.WALK))

    /** He aims at a man while he moves, and then that man is gone. */
    private fun losses(gait: Gait) = listOf(0, 45, 90, 135, 180, 270).flatMap { bearing ->
        (40..50).map { at ->
            val way = Vec2(StrictMath.sin(bearing * PI / 180), -StrictMath.cos(bearing * PI / 180))
            val world = field(Vec2(50.0, 50.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 35.0))))
            "$gait to $bearing, lost at $at" to film(world, at + 40, 2) {
                if (it == at) {
                    assertEquals(5, world.soldier.aim.target, "$gait to $bearing at $at needs a target")
                    world.foes.clear()
                }
                stick(gait, way).copy(holdFire = true, tap = if (it == 1) 5 else null)
            }.ticks(at - 2, at + 40).measure
        }
    }

    private companion object {
        const val SET_OFF = PI / 9
    }
}
