package app.sherdil.actors.walk

import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private val EAST = Vec2(1.0, 0.0)
private val moving = listOf(Gait.WALK, Gait.RUN, Gait.SPRINT)

/** What goes wrong when the plain passes in the other tests are left behind. */
class AdverseTest {
    /** Walks, sprints round a corner, stops and backs off. */
    private fun restless(tick: Int) = when (tick) {
        in 1..25 -> stick(Gait.WALK)
        in 26..50 -> stick(Gait.SPRINT, Vec2(0.0, 1.0))
        in 51..60 -> Input()
        else -> stick(Gait.RUN, Vec2(-1.0, 0.0))
    }

    @Test fun `a game that is watched plays on like one that is not`() {
        val (seen, alone) = field() to field()
        val walker = Walker(0).also { it.observe(seen) }
        for (tick in 1..90) {
            for (world in listOf(seen, alone)) Rules.BASE.step(world, restless(tick))
            walker.observe(seen)
            walker.sample(0.3)
            assertEquals(alone.fingerprint(), seen.fingerprint(), "tick $tick")
        }
    }

    @Test fun `drawing often, rarely or out of order never changes a later picture`() {
        val world = field()
        val (often, rarely) = Walker(0) to Walker(0)
        for (walker in listOf(often, rarely)) walker.observe(world)
        for (tick in 1..90) {
            Rules.BASE.step(world, restless(tick))
            for (walker in listOf(often, rarely)) walker.observe(world)
            val shares = listOf(0.9, 0.1, 0.5, 0.0, 1.0)
            fun Walker.draw(share: Double) = figure(sample(share))
            val first = shares.map(often::draw)
            assertEquals(first.reversed(), shares.reversed().map(often::draw))
            if (tick % 30 == 0) assertEquals(rarely.draw(0.5), first[2], "tick $tick")
        }
    }

    @Test fun `strides add up over every change of gait and never run back`() {
        val phases = film(field(), 90, 1, input = ::restless).phases
        phases.zipWithNext().forEachIndexed { tick, (from, to) ->
            assertTrue(to - from in 0.0..0.13, "The phase went from $from to $to in tick ${tick + 1}")
        }
        assertTrue(phases.last() in 8.0..12.0, "${phases.last()} steps")
    }

    @Test fun `pushing against a wall adds no stride and no step`() {
        for (gait in moving) for (gap in 0..5) {
            val world = field().also { it.addCover(CoverKind.BRICK_WALL, Shape.Box(22 + gap * 0.15, 30.0, 1.0, 40.0)) }
            val take = film(world, 120, 1) { stick(gait) }
            assertTrue(take.phases[60] > 1, "He gets there first")
            assertEquals(take.phases[60], take.phases[120], "$gait $gap")
            assertEquals(emptyList(), take.contacts.filter { it.tick > 60 }, "$gait $gap")
            assertEquals(6, take.figures.last().loaded.size, "Both boots come to rest")
        }
    }

    @Test fun `two men of the same seed breathe out of step at once`() {
        val (one, two) = listOf(1L, 2L).map { id -> Habits(id, 7) }
        assertTrue((1L..30L).any { abs(one.breath(it) - two.breath(it)) > 0.5 })
    }

    @Test fun `he keeps his eyes on a target while he stands`() {
        val north = Vec2(20.0, 42.0)
        val world = field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, north)))
        val take = film(world, 240, 1) { Input(holdFire = true) }
        assertEquals(5, world.soldier.aim.target, "The case needs a target")
        for ((frame, figure) in take.figures.withIndex()) {
            val gaze = figure[FACE] - figure[HEAD]
            assertTrue(abs(gaze.x) < 0.01, "He looks ${gaze.x} m aside at frame $frame")
        }
    }

    @Test fun `a glance turns the head no faster than a man can`() {
        val take = film(field(), 240, 2) { Input() }.figures
        val turns = take.zipWithNext { a, b -> ((b[FACE] - b[HEAD]) - (a[FACE] - a[HEAD])).length / 0.1 }
        assertTrue(turns.max() > 0.01, "He does glance")
        assertTrue(turns.max() * 60 < 6, "${turns.max() * 60} rad/s")
    }

    @Test fun `after a stop he leans on one leg while the other comes home`() {
        val take = film(field(), 70, 2) { if (it < 50) stick(Gait.WALK) else Input() }.figures.drop(2 * 52)
        fun onlyLeft(figure: Figure) = figure.loaded.isNotEmpty() && figure.loaded.all { it.name.startsWith("LEFT") }
        fun onlyRight(figure: Figure) = figure.loaded.isNotEmpty() && figure.loaded.all { it.name.startsWith("RIGHT") }
        // He came from the west, so left is the smaller z.
        val over = take.mapNotNull { if (onlyLeft(it)) 50.0 - it[PELVIS].z else if (onlyRight(it)) it[PELVIS].z - 50.0 else null }
        assertTrue(over.isNotEmpty() && over.max() > 0.015, "Hips over the standing foot by $over")
    }

    @Test fun `running and sprinting come down on the heel too`() {
        for (gait in listOf(Gait.RUN, Gait.SPRINT)) {
            val figures = film(field(), 60) { stick(gait) }.figures
            val landings = figures.zipWithNext().filter { (before, after) -> before.loaded.isEmpty() && after.loaded.isNotEmpty() }
            assertTrue(landings.size >= 4)
            for ((_, after) in landings) assertTrue(after.loaded.all { it == LEFT_HEEL || it == RIGHT_HEEL }, "$gait ${after.loaded}")
        }
    }

    @Test fun `loaded boots hold and bones keep through every start, stop and turn`() {
        val rest = figure(Walker(0).also { it.observe(field()) }.sample(1.0))
        val ways = listOf(EAST, Vec2(0.0, 1.0), Vec2(-1.0, 0.0))
        for (from in moving) for (to in Gait.entries) for (way in ways) for (at in 30..36 step 2) {
            val measure = film(field(Vec2(50.0, 50.0)), at + 20, 2) { if (it < at) stick(from) else stick(to, way) }.measure
            val case = "$from to $to towards $way at $at"
            assertTrue(measure.slide().value < 5, "$case slides ${measure.slide()}")
            assertTrue(measure.hover().value < 1, "$case hovers ${measure.hover()}")
            assertTrue(measure.sunk().value < 1, "$case sinks ${measure.sunk()}")
            assertTrue(measure.boneError(rest).value < 0.01, "$case stretches ${measure.boneError(rest)}")
        }
    }

    @Test fun `creeping along a wall he takes small steps instead of sliding or floating`() {
        for (degrees in listOf(0.2, 0.5, 1.5)) {
            val world: World = field(Vec2(50.0, 50.0)).also { it.addCover(CoverKind.BRICK_WALL, Shape.Box(50.35, 10.0, 1.0, 80.0)) }
            val north = StrictMath.sin(Math.toRadians(degrees))
            val take = film(world, 240, 2) { stick(Gait.RUN, Vec2(1.0, -north)) }
            assertTrue(50 - world.soldier.pos.y > 0.09, "He does creep")
            assertTrue(take.measure.slide().value < 5, "${take.measure.slide()}")
            assertEquals(0.0, take.measure.flight().value, "${take.measure.flight()}")
            assertTrue(take.contacts.size in 2..40, "${take.contacts.size} steps")
        }
    }
}
