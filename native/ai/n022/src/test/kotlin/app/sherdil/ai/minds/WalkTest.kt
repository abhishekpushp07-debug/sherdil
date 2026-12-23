package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class WalkTest {
    private val start = Vec2(20.0, 20.0)

    /** Walks until something other than WALKING happens, and answers with that and the ticks it took. */
    private fun World.walk(speed: Double, limit: Int = 900, to: (Int) -> Vec2): Pair<Walk, Int> {
        val foe = foes[0]
        repeat(limit) { index ->
            var walk = Walk.WALKING
            var from = foe.pos
            watch(1, speed = speed, rules = Rules.BASE.with(Stage.AI) {
                from = foe.pos
                walk = walkTo(this, foe, to(index), speed)
            })
            assertEquals((foe.pos.x - from.x) / DT, foe.velocity.x, 1e-6)
            assertEquals((foe.pos.y - from.y) / DT, foe.velocity.y, 1e-6)
            if (walk != Walk.WALKING) return walk to index + 1
        }
        return Walk.WALKING to limit
    }

    @Test
    fun `Walk · ten clear metres at two metres a second take five seconds`() {
        val world = field(start)
        val (walk, ticks) = world.walk(2.0) { Vec2(20.0, 10.0) }
        assertEquals(Walk.ARRIVED, walk)
        assertTrue(ticks / 30.0 in 4.8..5.1, "It took ${ticks / 30.0} s")
        assertTrue(distance(world.foes[0].pos, Vec2(20.0, 10.0)) <= 0.3)
        assertEquals(Walk.ARRIVED to 1, world.walk(2.0) { Vec2(20.0, 10.0) }, "He stays where he arrived")
        assertEquals(Vec2(0.0, 0.0), world.foes[0].velocity)
    }

    @Test
    fun `Walk · he turns round before he walks back`() {
        val world = field(start)
        world.walk(2.0, limit = 19) { Vec2(20.0, 30.0) }
        assertEquals(start, world.foes[0].pos)
        assertEquals(Walk.ARRIVED, world.walk(2.0) { Vec2(20.0, 30.0) }.first)
        assertEquals(PI, abs(world.foes[0].heading), 1e-6)
    }

    @Test
    fun `Walk · a wide wall stops him and he says so`() {
        for (drift in listOf(0.0, 0.01)) {
            val world = field(start)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
            val (walk, ticks) = world.walk(2.0) { Vec2(20.0, 10.0 - it * drift) }
            assertEquals(Walk.STUCK, walk)
            assertTrue(ticks / 30.0 in 3.0..4.5, "It took ${ticks / 30.0} s")
            assertTrue(world.walk(2.0) { Vec2(20.0, 10.0) }.second >= 90, "The next try is a fresh one")
        }
    }

    @Test
    fun `Walk · a new goal and a time far away start a fresh try`() {
        val world = field(start)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 100) { Vec2(20.0, 10.0) }.first)
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 80) { Vec2(20.0, 5.0) }.first)
        world.foes[0].pos = Vec2(21.0, 18.75)
        world.play(30)
        assertEquals(Walk.WALKING, world.walk(2.0, limit = 80) { Vec2(20.0, 5.0) }.first)
    }

    @Test
    fun `Walk · he walks right onto an open place, also when it is close behind him`() {
        for (to in listOf(Vec2(20.0, 20.25), Vec2(20.0, 10.0), Vec2(27.3, 24.1), Vec2(3.0, 20.0))) {
            val world = field(start)
            assertEquals(Walk.ARRIVED, world.walk(1.4) { to }.first)
            assertEquals(0.0, distance(world.foes[0].pos, to), 0.01)
        }
    }

    @Test
    fun `Walk · nobody arrives where no body fits`() {
        for (to in listOf(Vec2(0.0, 0.0), Vec2(60.0, 0.0), Vec2(0.0, 60.0), Vec2(0.0, 20.0), Vec2(20.0, 0.0))) {
            val world = field(Vec2(to.x.coerceIn(3.0, 57.0), to.y.coerceIn(3.0, 57.0)))
            assertEquals(Walk.STUCK, world.walk(2.0) { to }.first, "$to")
            assertEquals(null, world.problem())
        }
        assertEquals(Walk.ARRIVED, field(Vec2(3.0, 3.0)).walk(2.0) { Vec2(0.2, 0.2) }.first)
    }

    @Test
    fun `Walk · every new try takes its full three seconds`() {
        val world = field(start)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
        world.walk(2.0) { Vec2(20.0, 10.0) }
        assertEquals(List(3) { Walk.STUCK to 90 }, List(3) { world.walk(2.0) { Vec2(20.0, 10.0) } })
    }

    @Test
    fun `Walk · a man pushed off his place walks back`() {
        val world = field(start)
        val to = Vec2(20.0, 15.0)
        world.walk(2.0) { to }
        world.foes[0].pos = Vec2(20.0, 10.0)
        val (walk, ticks) = world.walk(2.0) { to }
        assertEquals(Walk.ARRIVED, walk)
        assertTrue(ticks > 75)
        assertEquals(0.0, distance(world.foes[0].pos, to), 0.01)
    }

    @Test
    fun `Walk · a copy made in mid walk and mid warning plays on alike`() {
        val rules = RULES.with(Stage.AI) { world ->
            walkTo(world, world.foes[0], Vec2(20.0, 10.0), 1.4)
            world.mind().taken = true
        }
        for (ticks in listOf(1, 7, 40, 85, 100, 120, 200)) {
            val world = field(start)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 18.0, 6.0, 0.4))
            startTell(world, world.foes[0], Act.THROW, 5.0)
            world.play(ticks, rules)
            val copy = world.copy()
            repeat(200) {
                assertEquals(world.play(1, rules), copy.play(1, rules))
                assertEquals(world.fingerprint(), copy.fingerprint(), "Copied after $ticks ticks")
            }
        }
    }

    @Test
    fun `States · a foe walks past a crate to a point`() {
        val to = Vec2(20.0, 10.0)
        // The outer two only touch him with an edge. The others stand square in his way.
        for (offset in listOf(-0.7, -0.4, 0.0, 0.4, 0.7)) {
            val world = field(start)
            world.addCover(CoverKind.CRATE, Shape.Box(20.0 + offset - 0.5, 14.5, 1.0, 1.0))
            val (walk, ticks) = world.walk(2.0) { to }
            assertEquals(Walk.ARRIVED, walk, "Crate $offset m to the side")
            assertTrue(distance(world.foes[0].pos, to) <= 0.3)
            assertTrue(ticks / 30.0 < 7.5, "Crate $offset m to the side: ${ticks / 30.0} s")
        }
    }

    @Test
    fun `Walk · he walks round a tree`() {
        val world = field(start)
        world.addCover(CoverKind.TREE, Shape.Circle(20.0, 15.0, 0.4))
        assertEquals(Walk.ARRIVED, world.walk(2.0) { Vec2(20.0, 10.0) }.first)
    }

    @Test
    fun `Walk · half a metre short of a blocked place is not arriving`() {
        // His body stops 0.35 m before the wall, so this is how far the place stays from him.
        fun shortBy(metres: Double): Walk {
            val world = field(start)
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(10.0, 12.0, 20.0, 3.0))
            return world.walk(2.0) { Vec2(20.0, 15.35 - metres) }.first
        }
        assertEquals(Walk.ARRIVED, shortBy(0.29))
        for (metres in listOf(0.31, 0.5, 0.9)) assertEquals(Walk.STUCK, shortBy(metres), "$metres m")
    }

    @Test
    fun `Walk · after a time far away he walks on from where he stands`() {
        val to = Vec2(20.0, 5.0)
        fun moved(at: Vec2) = field(start).also {
            it.walk(1.4, limit = 60) { to }
            it.foes[0].pos = at
            it.play(300)
        }
        val away = moved(Vec2(35.0, 30.0))
        assertEquals(Walk.WALKING to 1, away.walk(1.4, limit = 1) { to })
        assertEquals(Walk.ARRIVED, away.walk(1.4) { to }.first)
        assertEquals(Walk.ARRIVED, moved(Vec2(20.0, 5.2)).walk(1.4, limit = 40) { to }.first)
    }

    /** Every answer of a walk towards a wall that stands between him and the place. */
    private fun World.answers(ticks: Int, base: Rules): Set<Walk> {
        val answers = mutableSetOf<Walk>()
        val rules = base.with(Stage.AI) { world ->
            answers += walkTo(world, world.foes[0], Vec2(20.0, 10.0), 1.8)
            world.mind().taken = true
        }
        play(ticks, rules)
        return answers
    }

    private fun walled() = field(start).also { it.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 18.0, 10.0, 0.4)) }

    @Test
    fun `Walk · a later phase that walks a man learns that he is stuck`() {
        assertTrue(Walk.STUCK in walled().answers(150, RULES))
    }

    @Test
    fun `Walk · a man who was moved to another place tries afresh from there`() {
        val world = walled()
        world.answers(90, Rules.BASE)
        world.foes[0].pos = Vec2(21.0, 18.75)
        assertTrue(Walk.STUCK !in world.answers(80, Rules.BASE))
    }
}
