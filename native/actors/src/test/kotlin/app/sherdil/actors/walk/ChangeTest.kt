package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** From one way of moving to another: faster, slower, sideways, backwards and against a wall. */
class ChangeTest {
    private val moving = listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)
    private fun way(bearing: Int) = (bearing * PI / 180).let { Vec2(sin(it), -cos(it)) }
    private fun off(degrees: Double, from: Double) = abs((degrees - from + 540).mod(360.0) - 180)
    private fun P3.bearing() = Math.toDegrees(atan2(x, -z))
    private fun Figure.faces(left: Joint, right: Joint) = (this[right] - this[left]).let { Math.toDegrees(atan2(it.z, it.x)) }
    private fun Figure.toes(side: String) = (this[Joint.valueOf("${side}_TOE")] - this[Joint.valueOf("${side}_HEEL")]).bearing()
    private fun Figure.down(side: String) = loaded.any { it.name.startsWith(side) }

    /** He faces north to a far man and moves on a bearing. */
    private fun aiming(gait: Gait, bearing: Int, ticks: Int = 90) =
        film(field(Vec2(50.0, 60.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 25.0)))), ticks) {
            stick(gait, way(bearing)).copy(holdFire = true, tap = if (it == 1) 5 else null)
        }

    // N019.08

    @Test fun `a foot on the ground finishes its step when he goes faster or slower`() {
        for (from in listOf(Gait.STILL) + moving) for (to in moving) if (from != to) for (at in 40..52) {
            val take = film(field(), at + 24) { if (it < at) stick(from) else stick(to) }
            val phases = take.phases
            assertTrue((1..phases.lastIndex).all { phases[it] >= phases[it - 1] && phases[it] - phases[it - 1] < 0.35 }, "$from to $to at $at: the phase jumps")
            val change = (at - 2) * 8
            for (side in listOf("LEFT", "RIGHT")) if (take.figures[change].down(side)) {
                val until = (change until take.figures.size).first { !take.figures[it].down(side) }
                val hold = take.figures.subList(change, until)
                val toe = Joint.valueOf("${side}_TOE")
                val moved = hold.maxOf { hypot(it[toe].x - hold[0][toe].x, it[toe].z - hold[0][toe].z) }
                // While a heel carries, its toe comes down and moves a little.
                assertTrue(moved < 0.05, "$from to $to at $at: the $side boot moves $moved m on the ground")
                if (from != Gait.STILL) assertTrue(hold.last()[toe].x < hold.last()[PELVIS].x + 0.05, "$from to $to at $at: the $side boot leaves the ground before he is over it")
            }
        }
    }

    @Test fun `he never hops on one leg when he goes faster or slower`() {
        val hops = mutableListOf<String>()
        for (from in moving) for (to in moving) for (then in moving) for (at in 20..31) for (more in listOf(6, 12)) {
            val take = film(field(), at + 50, 1) { stick(if (it < at) from else if (it < at + more) to else then) }
            take.contacts.zipWithNext { a, b -> if (a.foot == b.foot) hops += "$from, $to at $at, $then $more later: ${a.foot} at ${a.tick} and ${b.tick}" }
        }
        assertTrue(hops.isEmpty(), "${hops.size} hops: ${hops.take(4)}")
    }

    @Test fun `he does not float when he goes faster or slower`() {
        val steady = moving.associateWith { gait -> film(field(), 90) { stick(gait) }.ticks(40, 90).measure.flight().value }
        val long = mutableListOf<Pair<Double, String>>()
        for (from in moving) for (to in moving) if (from != to) for (at in 38..160) {
            val air = film(field(), at + 30) { stick(if (it < at) from else to) }.ticks(at - 3, at + 30).measure.flight()
            if (air.value > maxOf(steady.getValue(from), steady.getValue(to)) + 40) long += air.value to "$from to $to at $at: $air"
        }
        assertTrue(long.isEmpty(), "Steady flights take $steady. ${long.size} are longer: ${long.sortedBy { -it.first }.take(4)}")
    }

    @Test fun `he does not float when he goes down or gets up on the move`() {
        val long = mutableListOf<Pair<Double, String>>()
        for (gait in moving) {
            val steady = film(field(), 90) { stick(gait) }.ticks(40, 90).measure.flight().value
            for (at in 38..60) for (up in listOf(false, true)) {
                val air = film(field(), at + 40) { stick(gait).copy(stance = if (it < at == up) Stance.CROUCH else Stance.STAND) }.ticks(at - 3, at + 40).measure.flight()
                if (air.value > steady + 40) long += air.value to "$gait ${if (up) "up" else "down"} at $at: $air"
            }
        }
        assertTrue(long.isEmpty(), "${long.size} of 138 float: ${long.sortedBy { -it.first }.take(6)}")
    }

    /** How far his neck is ahead of his pelvis, in degrees. Every take here goes east. */
    private fun trunk(figure: Figure) = (figure[NECK] - figure[PELVIS]).let { Math.toDegrees(kotlin.math.atan2(it.x, it.y)) }

    @Test fun `when he goes down out of a run he puts the front boot down at once and leans back`() {
        val faults = mutableListOf<String>()
        for (at in 38..60) {
            val take = film(field(), at + 20) { stick(Gait.RUN).copy(stance = if (it < at) Stance.STAND else Stance.CROUCH) }
            val brakes = (at..at + 10).first { (take.atTick(it)[PELVIS] - take.atTick(it - 1)[PELVIS]).length < 0.115 }
            val after = take.ticks(brakes, brakes + 8).figures
            for (foot in listOf(LEFT_FOOT, RIGHT_FOOT)) {
                val hangs = after.count { foot.none(it.loaded::contains) && it[foot[0]].x - it[PELVIS].x > 0.25 } / 8.0
                if (hangs > 2.5) faults += "from $at ${foot[0]} hangs for $hangs ticks"
            }
            val back = trunk(take.atTick(brakes - 1)) - after.minOf(::trunk)
            if (back !in 6.0..14.0) faults += "from $at he leans back by %.1f degrees, brakes at $brakes".format(back)
        }
        assertTrue(faults.isEmpty(), "${faults.size} faults: ${faults.take(12)}")
    }

    // N019.09

    @Test fun `after a sprint his last steps get shorter and both feet end under his hips`() {
        for (at in 40..50) {
            val take = film(field(), at + 60) { if (it < at) stick(Gait.SPRINT) else Input() }
            val prints = take.contacts.filter { it.tick >= at - 20 }
            val steps = prints.zipWithNext { a, b -> b.tick to abs(b.at.x - a.at.x) }
            val after = steps.filter { it.first >= at }
            assertTrue(after.isNotEmpty(), "at $at: no step after the release")
            // The last step puts his feet as he stands, the left one 20 cm ahead.
            (listOf(steps.last { it.first < at }) + after).zipWithNext { a, b ->
                assertTrue(b.second < max(a.second, if (b == after.last()) 0.20 else 0.0) + 0.01, "at $at: a step of ${b.second} m follows one of ${a.second} m")
            }
            val man = take.atTick(at + 15)
            for (side in listOf("LEFT", "RIGHT")) {
                val ankle = man[Joint.valueOf("${side}_ANKLE")]
                hypot(ankle.x - man[PELVIS].x, ankle.z - man[PELVIS].z).let { assertTrue(it < 0.22 && man.down(side), "at $at: the $side ankle is $it m from under his hips") }
            }
        }
    }

    // N019.10

    @Test fun `in a sidestep his hips go with his feet and his chest keeps the aim`() {
        for (gait in listOf(Gait.WALK, Gait.RUN)) for (side in listOf(90, 270)) {
            val take = aiming(gait, side).ticks(40, 90)
            for (man in take.figures) {
                val aim = (P3(50.0, 0.0, 25.0) - man[PELVIS]).bearing()
                // Farther on the target lies behind him, and there he backs away.
                if (abs(aim) > 15) continue
                val hips = off(man.faces(LEFT_HIP, RIGHT_HIP), aim)
                val chest = man.faces(LEFT_SHOULDER, RIGHT_SHOULDER)
                assertTrue(hips in 50.0..100.0, "$gait to $side: the hips turn $hips")
                assertTrue(off(man.looks(), aim) < 5, "$gait to $side: the head looks ${man.looks()}")
                assertTrue(off(chest, man.faces(LEFT_HIP, RIGHT_HIP)) < 45, "$gait to $side: his back twists ${off(chest, man.faces(LEFT_HIP, RIGHT_HIP))}")
                for (boot in listOf("LEFT", "RIGHT")) if (man.down(boot)) assertTrue(off(man.toes(boot), side.toDouble()) < 15, "$gait to $side: the $boot toes point ${man.toes(boot)}")
            }
        }
    }

    private fun Figure.looks() = (this[FACE] - this[HEAD]).bearing()

    // N019.11

    @Test fun `he backs away on his toes with his heels apart`() {
        for (gait in listOf(Gait.WALK, Gait.RUN)) {
            val take = aiming(gait, 180).ticks(40, 90)
            for (man in take.figures) {
                val hips = Math.toRadians(man.faces(LEFT_HIP, RIGHT_HIP))
                val gap = (man[RIGHT_HEEL] - man[LEFT_HEEL]).let { it.x * cos(hips) + it.z * sin(hips) }
                assertTrue(gap > 0.05, "$gait: his heels are $gap m apart")
            }
            assertTrue(take.measure.kneeOffToes().value < 30, "$gait: ${take.measure.kneeOffToes()}")
            for (f in 1..take.figures.lastIndex) for (side in listOf("LEFT", "RIGHT")) if (take.figures[f].down(side) && !take.figures[f - 1].down(side))
                assertTrue(Joint.valueOf("${side}_HEEL") !in take.figures[f].loaded, "$gait: he backs onto his $side heel")
        }
    }

    @Test fun `loaded boots hold while he aims and moves any way`() {
        for (gait in listOf(Gait.WALK, Gait.RUN)) for (bearing in 0 until 360 step 45)
            aiming(gait, bearing).measure.slide().let { assertTrue(it.value < 2.0, "$gait to $bearing: $it") }
    }

    @Test fun `boots hold when a target comes, goes or passes close by in mid-stride`() {
        for (at in 40..50) for (bearing in listOf(0, 90, 135, 180)) {
            val world = field(Vec2(50.0, 50.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(50.0, 48.0) + way(bearing) * 6.0)))
            val take = film(world, at + 40) { stick(Gait.WALK, way(bearing)).copy(holdFire = true, tap = if (it == at) 5 else null) }
            take.measure.slide().let { assertTrue(it.value < 2.0, "to $bearing, a target at $at: $it") }
            take.measure.boneError().let { assertTrue(it.value < 0.5, "to $bearing, a target at $at: $it") }
        }
    }

    // N019.12

    private fun walled(push: Vec2, wall: Shape) = field(Vec2(50.0, 50.0)).also { it.addCover(CoverKind.BRICK_WALL, wall) }.let { world ->
        film(world, 140, 2) { Input(mx = push.x, my = push.y, sprint = true) }
    }

    @Test fun `against a wall his legs stand still`() {
        for (tilt in listOf(0.0, 0.0025)) {
            val take = walled(Vec2(cos(tilt), sin(tilt)), Shape.Box(53.0, 40.0, 1.0, 20.0))
            val stop = (1..120).first { take.phases[it] > 0.5 && take.phases[it + 1] - take.phases[it] < 1e-3 } + 12
            assertTrue(stop < 80, "He reaches the wall")
            assertTrue(take.phases[stop + 60] - take.phases[stop] < 1e-9, "The phase grows ${take.phases[stop + 60] - take.phases[stop]} at a tilt of $tilt")
            assertEquals(emptyList(), take.contacts.filter { it.tick in stop..stop + 60 }, "No feet land at a tilt of $tilt")
        }
    }

    @Test fun `along a wall he steps for the ground he really covers`() {
        for (degrees in listOf(30, 60, 80)) {
            val push = Vec2(cos(Math.toRadians(90.0 - degrees)), sin(Math.toRadians(90.0 - degrees)))
            val take = walled(push, Shape.Box(51.0, 30.0, 1.0, 60.0))
            val from = 40
            val far = abs(take.atTick(140)[PELVIS].z - take.atTick(from)[PELVIS].z)
            val landings = take.contacts.count { it.tick in from..140 }
            assertTrue(landings <= far / 0.45 + 2, "at $degrees: $landings landings for $far m")
        }
    }

    @Test fun `sheets of the changes`() {
        fun Take.cells(from: Int, count: Int = 24) = (from until from + count).map { "$it" to atTick(it) }
        sheet("faster", film(field(), 80) { stick(if (it < 24) Gait.WALK else if (it < 36) Gait.RUN else Gait.SPRINT) }.cells(22))
        sheet("walk-to-run", film(field(), 80) { stick(if (it < 40) Gait.WALK else Gait.RUN) }.cells(37))
        sheet("walk-to-sprint", film(field(), 90) { stick(if (it < 53) Gait.WALK else Gait.SPRINT) }.cells(50))
        for (up in listOf(false, true)) sheet(if (up) "crouch-to-run" else "run-to-crouch", film(field(), 90) { stick(Gait.RUN).copy(stance = if (it < 45 == up) Stance.CROUCH else Stance.STAND) }.cells(44))
        sheet("release", film(field(), 80) { if (it < 40) stick(Gait.SPRINT) else Input() }.cells(36))
        sheet("sidestep", aiming(Gait.WALK, 90).cells(40, 12), View.entries)
        sheet("backing", aiming(Gait.WALK, 180).cells(40, 12), View.entries)
        sheet("wall", walled(Vec2(1.0, 0.0), Shape.Box(53.0, 40.0, 1.0, 20.0)).cells(10))
    }
}
