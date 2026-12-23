package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MoveTest {
    private val player = Design.table("player").asJsonObject
    private val senses = Design.table("senses").asJsonObject

    private val open = SCENARIOS.getValue("range")().copy(cover = emptyList(), foes = emptyList())
    private val rules = Rules.BASE

    private fun soldierIn(stance: Stance) = open.world(seed = 7).also { it.soldier.stance = stance }

    /** Holds the controls for a second. The gait must be the same on every tick. */
    private fun assertPace(metres: Double, gait: Gait, input: Input, world: World = open.world(seed = 7)) {
        val from = world.soldier.pos
        val what = "${world.soldier.stance} with $input"
        repeat(30) {
            rules.step(world, input)
            assertEquals(gait, world.soldier.gait, "Tick ${world.tick}, $what")
        }
        assertEquals(metres, distance(from, world.soldier.pos), 1e-9, what)
    }

    /** The number that follows a word in one of the written senses rules. */
    private fun sense(rule: String, words: String): Double {
        val match = Regex("""\b$words x?(\d+(?:\.\d+)?)""").find(senses.need(rule).asString)
        return requireNotNull(match) { "No number after '$words' in $rule" }.groupValues[1].toDouble()
    }

    @Test
    fun `Move · stances differ in four ways`() {
        fun numbers(row: StanceRow) = listOf(row.speed, row.noise, row.sight, row.notice, row.accuracy)
        // Accuracy comes from docs/v2/ACCURACY.md, which has no table.
        val wanted = mapOf(
            Stance.STAND to listOf(player.number("run"), sense("noise", "run"), 1.0, 1.0, 1.0),
            Stance.CROUCH to listOf(player.number("crouch"), sense("noise", "crouch-walk"), 0.75, 2.0, 1.15),
            Stance.PRONE to listOf(player.number("prone"), sense("noise", "prone"), 0.5, 4.0, 1.3),
        )
        for (stance in Stance.entries) assertEquals(wanted[stance], numbers(stance.row), "Speed, noise, sight, notice and accuracy for $stance")
        assertEquals(listOf(4.2, 1.3, 0.6), Stance.entries.map { it.row.speed })
        assertEquals(listOf(14.0, 2.5, 1.0), Stance.entries.map { it.row.noise })

        val upright = mapOf(Gait.STILL to 0.0, Gait.WALK to sense("noise", "(?<!-)walk"), Gait.RUN to sense("noise", "run"), Gait.SPRINT to sense("noise", "sprint"))
        for (gait in Gait.entries) assertEquals(upright[gait], Steps.noise(Stance.STAND, gait), "Standing, $gait")
        // Low down he only ever walks.
        assertEquals(2.5, Steps.noise(Stance.CROUCH, Gait.WALK))
        assertEquals(1.0, Steps.noise(Stance.PRONE, Gait.WALK))
        val surfaces = mapOf(
            Surface.GROUND to 1.0, Surface.SNOW to sense("noise", "snow"),
            Surface.WOOD to sense("noise", "wood floor"), Surface.GRASS to sense("noise", "grass"),
        )
        for (surface in Surface.entries) assertEquals(surfaces[surface], surface.loudness, "$surface")
    }

    @Test
    fun `Move · push picks walk or run`() {
        val walk = player.number("walk")
        val run = player.number("run")
        assertPace(2.2, Gait.WALK, Input(mx = 0.4))
        assertPace(4.2, Gait.RUN, Input(mx = 1.0))
        for ((push, metres, gait) in listOf(
            Triple(0.0, 0.0, Gait.STILL), Triple(0.1, 0.0, Gait.STILL), Triple(0.149, 0.0, Gait.STILL),
            Triple(0.15, walk, Gait.WALK), Triple(0.649, walk, Gait.WALK),
            Triple(0.65, run, Gait.RUN), Triple(1.0, run, Gait.RUN),
        )) {
            for (input in listOf(Input(mx = push), Input(mx = -push), Input(my = push), Input(my = -push))) assertPace(metres, gait, input)
        }
        // Each axis alone is too weak to run, but together they push hard enough.
        assertPace(run, Gait.RUN, Input(mx = 0.5, my = 0.5))
        assertPace(0.0, Gait.STILL, Input(mx = 0.1, my = 0.1))
    }

    @Test
    fun `Move · crouch and prone speeds`() {
        for ((stance, metres) in listOf(Stance.CROUCH to 1.3, Stance.PRONE to 0.6)) {
            for (push in listOf(0.15, 0.4, 0.65, 1.0)) assertPace(metres, Gait.WALK, Input(mx = push), soldierIn(stance))
            assertPace(metres, Gait.WALK, Input(mx = 0.6, my = -0.6), soldierIn(stance))
            assertPace(0.0, Gait.STILL, Input(mx = 0.149), soldierIn(stance))
        }
    }

    @Test
    fun `Move · sprint needs standing and a strong push`() {
        assertPace(6.0, Gait.SPRINT, Input(mx = 1.0, sprint = true))
        assertPace(6.0, Gait.SPRINT, Input(mx = 0.65, sprint = true))
        assertPace(4.2, Gait.RUN, Input(mx = 1.0))
        assertPace(2.2, Gait.WALK, Input(mx = 0.649, sprint = true))
        assertPace(2.2, Gait.WALK, Input(mx = 0.4, sprint = true))
        assertPace(0.0, Gait.STILL, Input(sprint = true))
        assertPace(1.3, Gait.WALK, Input(mx = 1.0, sprint = true), soldierIn(Stance.CROUCH))
        assertPace(0.6, Gait.WALK, Input(mx = 1.0, sprint = true), soldierIn(Stance.PRONE))

        // The button is held throughout. He slows as soon as he starts to crouch and sprints on the tick he is up again.
        val world = open.world(seed = 7)
        fun gaits(ticks: Int, stance: Stance) = List(ticks) {
            rules.step(world, Input(mx = 1.0, sprint = true, stance = stance))
            world.soldier.gait
        }
        assertEquals(List(3) { Gait.SPRINT }, gaits(3, Stance.STAND))
        assertEquals(List(8) { Gait.WALK }, gaits(8, Stance.CROUCH))
        assertEquals(List(7) { Gait.WALK } + Gait.SPRINT, gaits(8, Stance.STAND))
    }

    @Test
    fun `Move · double full push sprints`() {
        /** Holds each push for its number of ticks and tells whether he sprinted during the last one. */
        fun sprints(vararg pushes: Pair<Double, Int>, button: Boolean = false): Boolean {
            val world = open.world(seed = 7)
            val sprinted = pushes.map { (push, ticks) ->
                List(ticks) {
                    rules.step(world, Input(mx = push, sprint = button))
                    world.soldier.gait == Gait.SPRINT
                }
            }
            return sprinted.last().distinct().single()
        }
        assertTrue(sprints(1.0 to 6, 0.0 to 6, 1.0 to 30))
        assertFalse(sprints(1.0 to 6, 0.0 to 15, 1.0 to 30))
        assertFalse(sprints(1.0 to 60), "One long push only runs")

        // 0.3 s is nine ticks between the two pushes.
        assertTrue(sprints(1.0 to 1, 0.0 to 9, 1.0 to 1))
        assertFalse(sprints(1.0 to 1, 0.0 to 10, 1.0 to 1))
        assertTrue(sprints(0.95 to 6, 0.149 to 6, 0.95 to 6))
        assertFalse(sprints(0.949 to 6, 0.0 to 6, 1.0 to 6), "The first push was not full")
        assertFalse(sprints(1.0 to 6, 0.0 to 6, 0.949 to 6), "The second push was not full")
        assertFalse(sprints(1.0 to 6, 0.15 to 6, 1.0 to 6), "The stick was never released")

        // Easing off ends it, and pushing full again without a release does not bring it back.
        assertFalse(sprints(1.0 to 6, 0.0 to 6, 1.0 to 6, 0.8 to 1))
        assertFalse(sprints(1.0 to 6, 0.0 to 6, 1.0 to 6, 0.8 to 1, 1.0 to 6))
        assertTrue(sprints(1.0 to 6, 0.0 to 6, 1.0 to 6, 0.8 to 6, button = true))

        // A thumb slides through the middle on its way out and back. The whole trip still has nine ticks.
        assertTrue(sprints(1.0 to 6, 0.5 to 2, 0.0 to 2, 0.5 to 2, 1.0 to 6))
        assertTrue(sprints(1.0 to 6, 0.5 to 3, 0.0 to 3, 0.8 to 3, 1.0 to 1))
        assertFalse(sprints(1.0 to 6, 0.5 to 3, 0.0 to 3, 0.8 to 4, 1.0 to 1))
    }

    /** Asks for a stance on every tick and lists the stance he has after each one. */
    private fun World.ask(stance: Stance?, ticks: Int) = List(ticks) {
        rules.step(this, Input(stance = stance))
        soldier.stance
    }

    @Test
    fun `Move · crouch takes a quarter second`() {
        val world = open.world(seed = 7)
        assertEquals(List(7) { Stance.STAND } + Stance.CROUCH, world.ask(Stance.CROUCH, 8))
        assertEquals(List(30) { Stance.CROUCH }, world.ask(Stance.CROUCH, 30), "Asking for the stance he has changes nothing")
        assertNull(world.soldier.change)
        assertEquals(List(7) { Stance.CROUCH } + Stance.STAND, world.ask(Stance.STAND, 8))

        // One short tap is enough. Silence is not a request, so the change goes on.
        assertEquals(Stance.STAND, world.ask(Stance.CROUCH, 1).last())
        assertEquals(List(6) { Stance.STAND } + Stance.CROUCH, world.ask(null, 7))
        assertEquals(List(30) { Stance.CROUCH }, world.ask(null, 30))
    }

    @Test
    fun `Move · prone takes 0,6 s and can be reversed`() {
        for (other in listOf(Stance.STAND, Stance.CROUCH)) {
            val world = soldierIn(other)
            assertEquals(List(17) { other } + Stance.PRONE, world.ask(Stance.PRONE, 18))
            assertEquals(List(17) { Stance.PRONE } + other, world.ask(other, 18))
        }

        // Asking for the old stance takes the change back at once.
        val world = open.world(seed = 7)
        world.ask(Stance.PRONE, 9)
        assertEquals(StanceChange(Stance.PRONE, ticksLeft = 9), world.soldier.change)
        world.ask(Stance.STAND, 1)
        assertNull(world.soldier.change)
        assertEquals(List(30) { Stance.STAND }, world.ask(null, 30))
        // The halfway progress is gone, so the next try takes the whole time.
        assertEquals(List(17) { Stance.STAND } + Stance.PRONE, world.ask(Stance.PRONE, 18))

        // A different wish on the way down starts again from the stance he still has.
        val other = open.world(seed = 7)
        other.ask(Stance.PRONE, 17)
        assertEquals(List(7) { Stance.STAND } + Stance.CROUCH, other.ask(Stance.CROUCH, 8))
        other.ask(Stance.STAND, 7)
        assertEquals(List(17) { Stance.CROUCH } + Stance.PRONE, other.ask(Stance.PRONE, 18))
    }

    @Test
    fun `Move · a change of stance goes at the slower pace`() {
        for ((from, to, speed) in listOf(
            Triple(Stance.STAND, Stance.CROUCH, 1.3), Triple(Stance.CROUCH, Stance.STAND, 1.3),
            Triple(Stance.STAND, Stance.PRONE, 0.6), Triple(Stance.PRONE, Stance.STAND, 0.6),
            Triple(Stance.CROUCH, Stance.PRONE, 0.6), Triple(Stance.PRONE, Stance.CROUCH, 0.6),
        )) {
            val world = soldierIn(from)
            repeat(7) { rules.step(world, Input(mx = 1.0, stance = to)) }
            assertEquals(speed * 7 / 30, distance(open.soldier, world.soldier.pos), 1e-9, "$from to $to")
        }
    }

    @Test
    fun `Move · starting to crouch forgets a half finished double push`() {
        val world = open.world(seed = 7)
        fun gait(push: Double, ticks: Int, stance: Stance? = null): Gait {
            repeat(ticks) { rules.step(world, Input(mx = push, stance = stance)) }
            return world.soldier.gait
        }
        gait(1.0, ticks = 6)
        gait(0.0, ticks = 3)
        assertEquals(Gait.WALK, gait(1.0, ticks = 3, Stance.CROUCH))
        assertEquals(Gait.RUN, gait(1.0, ticks = 1, Stance.STAND))
        assertEquals(Gait.RUN, gait(1.0, ticks = 6))
    }

    @Test
    fun `Move · hands are busy changing stance or sprinting`() {
        /** A carbine on automatic, already firing at a man who never falls. Idle hands fire in any few ticks. */
        fun firing() = SCENARIOS.getValue("range")().copy(cover = emptyList()).world(seed = 7).also {
            it.soldier[Slot.LONG0] = it.newGun(Weapon.CARBINE)
            it.foes.first().hp = 1e6
            repeat(12) { _ -> rules.step(it, Input(mode = FireMode.AUTO)) }
        }
        fun World.shots(input: Input, ticks: Int) = List(ticks) {
            rules.step(this, input)
            events.count { it is Event.Shot }
        }
        val settleTicks = ceil(0.26 * 30).toInt()

        for ((input, busyTicks) in listOf(Input(stance = Stance.CROUCH) to 7, Input(stance = Stance.PRONE) to 17, Input(my = -1.0, sprint = true) to 7)) {
            assertTrue(firing().shots(Input(), busyTicks).sum() > 0, "He would fire if he stood still")
            val world = firing()
            assertFalse(world.soldier.handsBusy)
            repeat(busyTicks) {
                assertEquals(0, world.shots(input, 1).single(), "Busy tick ${it + 1}, $input")
                assertTrue(world.soldier.handsBusy, "Busy tick ${it + 1}, $input")
            }
            // On the next tick his hands are free, and he must settle again before the first round.
            val after = if (input.sprint) Input() else input
            val quiet = List(settleTicks) {
                val shots = world.shots(after, 1).single()
                assertFalse(world.soldier.handsBusy, "Free tick ${it + 1}, $input")
                shots
            }
            assertEquals(List(settleTicks - 1) { 0 }, quiet.dropLast(1), "$input")
            assertEquals(1, quiet.last(), "$input")
        }

        for (input in listOf(Input(), Input(my = -0.4), Input(my = -1.0))) {
            val world = firing()
            world.shots(input, 5)
            assertFalse(world.soldier.handsBusy, "$input")
        }
    }

    private fun field(at: Vec2, vararg shapes: Shape) = World(
        seed = 7, size = Size(20.0, 20.0), soldier = Soldier(0, at, 100.0), nextId = 100,
        cover = shapes.mapIndexed { index, shape -> Cover(index + 1L, CoverKind.STONE_WALL_HIGH, shape, 0.0) },
    )

    /** Metres between a point and the outside of a shape. Zero means the point is inside. */
    private fun metresTo(shape: Shape, at: Vec2) = when (shape) {
        is Shape.Circle -> max(0.0, hypot(at.x - shape.x, at.y - shape.y) - shape.r)
        is Shape.Box -> hypot(max(0.0, abs(at.x - shape.x - shape.w / 2) - shape.w / 2), max(0.0, abs(at.y - shape.y - shape.h / 2) - shape.h / 2))
    }

    private fun towards(degrees: Double, sprint: Boolean = false): Input {
        val turn = degrees * PI / 180
        return Input(mx = StrictMath.sin(turn), my = -StrictMath.cos(turn), sprint = sprint)
    }

    /** Holds the stick and checks on every tick that he overlaps nothing and is never pushed back against it. */
    private fun World.push(input: Input, ticks: Int, each: (Vec2) -> Unit = {}) = repeat(ticks) {
        val before = soldier.pos
        rules.step(this, input)
        val at = soldier.pos
        val where = "Tick $tick, from $before to $at, stick ${input.mx}, ${input.my}"
        for (piece in cover) assertTrue(metresTo(piece.shape, at) >= 0.35 - 1e-6, "Inside ${piece.shape}. $where")
        assertTrue((at.x - before.x) * input.mx + (at.y - before.y) * input.my >= 0.0, "Thrown back. $where")
        each(at)
    }

    @Test
    fun `Move · circles stop and slide`() {
        val boulder = Shape.Circle(10.0, 10.0, 1.0)
        for (sprint in listOf(false, true)) for (side in listOf(-1, 1)) for (offset in listOf(0.05, 0.5, 1.2)) {
            val world = field(Vec2(10 + side * offset, 13.0), boulder)
            world.push(towards(0.0, sprint), 75)
            assertTrue(world.soldier.pos.y < 8.65, "He is past it. Offset ${side * offset}, sprint $sprint, ${world.soldier.pos}")
            assertTrue((world.soldier.pos.x - 10) * side >= 1.349, "He went round his own side")
        }
        val headOn = field(Vec2(10.0, 13.0), boulder)
        headOn.push(towards(0.0), 60)
        assertEquals(11.35, headOn.soldier.pos.y, 1e-9)
        assertEquals(Gait.STILL, headOn.soldier.gait)
    }

    @Test
    fun `Move · someone who starts inside cover walks out and is never thrown`() {
        val boulder = Shape.Circle(10.0, 10.0, 2.0)
        val house = Shape.Box(8.0, 8.0, 4.0, 4.0)
        // The wall stands so close that there is no room to come out on the east side.
        val wall = Shape.Box(12.4, 0.0, 0.1, 20.0)
        for (home in listOf(boulder, house)) for (start in listOf(Vec2(11.0, 10.0), Vec2(10.0, 10.0), Vec2(11.9, 9.0))) {
            for (degrees in 0 until 360 step 15) {
                val world = field(start, home, wall)
                val input = towards(degrees.toDouble())
                repeat(120) {
                    val before = world.soldier.pos
                    rules.step(world, input)
                    val at = world.soldier.pos
                    val where = "$home, $degrees degrees, from $before to $at"
                    assertTrue(distance(before, at) <= 0.1401 && at.x < 12.4, where)
                    assertTrue((at.x - before.x) * input.mx + (at.y - before.y) * input.my >= 0.0, where)
                }
                if (start.x == 10.0 && degrees >= 180) assertTrue(metresTo(home, world.soldier.pos) >= 0.35, "$home, $degrees degrees, still at ${world.soldier.pos}")
            }
        }
    }

    @Test
    fun `Move · boxes stop and slide`() {
        val wall = Shape.Box(4.0, 8.0, 12.0, 1.0)
        for (sprint in listOf(false, true)) for (degrees in listOf(-60.0, -45.0, 10.0, 45.0, 85.0)) {
            val world = field(Vec2(10.0, 9.35), wall)
            val input = towards(degrees, sprint)
            val across = input.mx * (if (sprint) 6.0 else 4.2) / 30
            var x = 10.0
            world.push(input, 20) {
                assertEquals(9.35, it.y, 1e-9, "$degrees degrees")
                assertEquals(across, it.x - x, 1e-9, "He keeps his sideways pace. $degrees degrees")
                x = it.x
            }
        }

        // Round a corner he keeps half his width from the point instead of snapping to one side.
        val corner = field(Vec2(16.1, 10.0), wall)
        val gaps = mutableListOf<Double>()
        corner.push(towards(0.0), 30) { if (it.x > 16.0 && it.y in 8.0..9.35) gaps += hypot(it.x - 16.0, max(0.0, it.y - 9.0)) }
        assertTrue(gaps.isNotEmpty() && gaps.all { it < 0.351 }, "$gaps")
        assertTrue(corner.soldier.pos.y < 8.0)
    }

    @Test
    fun `Move · walls built end to end have no seam to catch on`() {
        val pieces = listOf<Shape>(Shape.Box(3.0, 9.0, 3.0, 1.0), Shape.Box(6.0, 9.0, 0.5, 1.0), Shape.Box(6.5, 9.0, 6.0, 1.0))
        for (walls in listOf(pieces, pieces.reversed())) for (sprint in listOf(false, true)) for (degrees in listOf(5.0, 30.0, 60.0, 85.0)) {
            val world = field(Vec2(5.7, 10.35), *walls.toTypedArray())
            val input = towards(degrees, sprint)
            val across = input.mx * (if (sprint) 6.0 else 4.2) / 30
            var x = 5.7
            world.push(input, (1.1 / across).toInt() + 1) {
                assertEquals(across, it.x - x, 1e-9, "$degrees degrees, sprint $sprint, at $it")
                x = it.x
            }
            assertTrue(x > 6.7)
        }
    }

    @Test
    fun `Move · a heap of cover never traps, throws or depends on its order`() {
        val rng = Rng(7)
        repeat(400) { round ->
            val heap = List(6) {
                val x = rng.between(7.0, 12.0)
                val y = rng.between(7.0, 12.0)
                if (it % 2 == 0) Shape.Circle(x, y, rng.between(0.2, 1.0)) else Shape.Box(x, y, rng.between(0.1, 2.0), rng.between(0.1, 2.0))
            }
            val at = Vec2(rng.between(6.0, 14.0), rng.between(6.0, 14.0))
            if (heap.any { metresTo(it, at) < 0.36 }) return@repeat
            val world = field(at, *heap.toTypedArray())
            val turned = field(at, *heap.reversed().toTypedArray())
            repeat(3) {
                val input = towards(rng.between(0.0, 360.0), sprint = true)
                world.push(input, 40) {
                    rules.step(turned, input)
                    assertTrue(distance(it, turned.soldier.pos) < 1e-6, "Round $round, $it or ${turned.soldier.pos}")
                }
            }
        }
    }

    @Test
    fun `Move · sprint never passes a thin wall`() {
        // A square room four metres wide inside, and the same room with the walls built in another order.
        val room = arrayOf<Shape>(
            Shape.Box(7.9, 7.9, 4.2, 0.1), Shape.Box(7.9, 12.0, 4.2, 0.1), Shape.Box(7.9, 8.0, 0.1, 4.0), Shape.Box(12.0, 8.0, 0.1, 4.0),
        )
        val near = 8.35 - 1e-6
        val far = 11.65 + 1e-6
        for (walls in listOf(room, room.reversedArray())) for (start in listOf(Vec2(10.0, 10.0), Vec2(8.35, 8.35), Vec2(11.6, 9.0))) {
            for (degrees in 0 until 360 step 5) {
                val world = field(start, *walls)
                world.push(towards(degrees.toDouble(), sprint = true), 60) {
                    assertTrue(it.x in near..far && it.y in near..far, "$degrees degrees left the room at $it")
                }
                // Even one move of seven metres stays inside.
                val end = slide(world, start, forward(degrees * PI / 180) * 7.0).end
                assertTrue(end.x in near..far && end.y in near..far, "$degrees degrees jumped to $end")
            }
        }
        // He starts squeezed against the wall, and the far side of it is nearer than his own.
        for (metres in listOf(0.05, 0.1, 0.2, 7.0)) {
            val end = slide(field(Vec2(10.0, 10.0), *room), Vec2(8.01, 10.0), Vec2(-metres, 0.0)).end
            assertTrue(end.x >= 8.01 - 1e-9, "Pushed $metres m through the wall to $end")
        }
    }

    @Test
    fun `Move · a corner holds without jitter`() {
        val north = Shape.Box(5.0, 7.0, 6.0, 1.0)
        val east = Shape.Box(11.0, 7.0, 1.0, 6.0)
        val boulder = Shape.Circle(10.0, 8.0, 1.0)
        val corners = mapOf(
            "Two walls" to listOf(north, east),
            "A boulder against a wall" to listOf(boulder, east),
            "Two boulders" to listOf(Shape.Circle(8.8, 8.0, 1.2), Shape.Circle(11.2, 8.0, 1.2)),
        )
        for ((name, pieces) in corners) for (cover in listOf(pieces, pieces.reversed())) for (sprint in listOf(false, true)) {
            for (degrees in if (name == "Two boulders") listOf(-10.0, 0.0, 10.0) else listOf(20.0, 45.0, 70.0)) {
                val world = field(Vec2(9.8, 10.5), *cover.toTypedArray())
                val what = "$name, $degrees degrees, sprint $sprint"
                world.push(towards(degrees, sprint), 60)
                assertTrue(cover.all { metresTo(it, world.soldier.pos) < 0.46 }, "He reaches the corner. $what, ${world.soldier.pos}")
                if (name == "Two walls") assertTrue(distance(Vec2(10.65, 8.35), world.soldier.pos) < 1e-9, "Right into the corner. $what, ${world.soldier.pos}")
                var moved = 0.0
                var last = world.soldier.pos
                world.push(towards(degrees, sprint), 30) {
                    moved += distance(last, it)
                    last = it
                    assertEquals(Gait.STILL, world.soldier.gait, what)
                }
                assertTrue(moved < 0.01, "He still moved $moved m. $what")
            }
        }
    }

    @Test
    fun `Move · steps carry surface and loudness`() {
        /** Plays the controls and lists every step, never more than one in a tick. */
        fun World.steps(input: Input, ticks: Int) = List(ticks) {
            rules.step(this, input)
            val steps = events.filterIsInstance<Event.Step>()
            assertTrue(steps.size <= 1, "Two steps on tick $tick")
            steps.firstOrNull()?.also { step ->
                assertEquals(soldier.id, step.who)
                assertEquals(soldier.pos, step.at)
            }
        }
        fun on(surface: Surface?, stance: Stance = Stance.STAND) =
            open.copy(zones = listOfNotNull(surface?.let { Zone(Shape.Box(0.0, 0.0, 60.0, 120.0), it, 0.0) })).world(seed = 7).also { it.soldier.stance = stance }

        val walk = Input(my = -0.4)
        val run = Input(my = -1.0)
        val sprint = Input(my = -1.0, sprint = true)
        data class Case(val surface: Surface?, val stance: Stance, val input: Input, val radius: Double, val stride: Double, val speed: Double)
        for (case in listOf(
            Case(Surface.SNOW, Stance.STAND, walk, 7.2, 0.75, 2.2), Case(Surface.WOOD, Stance.STAND, run, 21.0, 1.2, 4.2),
            Case(null, Stance.STAND, sprint, 20.0, 1.6, 6.0), Case(Surface.GRASS, Stance.CROUCH, run, 2.0, 0.6, 1.3),
            Case(Surface.GROUND, Stance.PRONE, run, 1.0, 0.4, 0.6),
        )) {
            val steps = on(case.surface, case.stance).steps(case.input, 90)
            var strides = 0
            steps.forEachIndexed { tick, step ->
                if (step != null) strides++
                // Exactly one stride may count on this tick or the next, because the metres are added up in small parts.
                val metres = (tick + 1) * case.speed / 30
                assertTrue(metres > strides * case.stride - 1e-9 && metres < (strides + 1) * case.stride + 1e-9, "$strides steps after $metres m, $case")
            }
            for (step in steps.filterNotNull()) {
                assertEquals(case.radius, step.radius, 1e-9, "$case")
                assertEquals(case.surface ?: Surface.GROUND, step.surface, "$case")
            }
        }
        assertEquals(List(60) { null }, on(Surface.WOOD).steps(Input(), 60), "Standing is silent")

        // The surface is the one under his feet. Snow begins two metres north of him.
        val edge = open.copy(zones = listOf(Zone(Shape.Box(0.0, 0.0, 60.0, 108.0), Surface.SNOW, 0.0))).world(seed = 7)
        for (step in edge.steps(walk, 60).filterNotNull()) assertEquals(if (step.at.y <= 108.0) 7.2 else 6.0, step.radius, 1e-9)

        val wall = field(Vec2(10.0, 9.35), Shape.Box(5.0, 8.0, 10.0, 1.0))
        assertEquals(List(90) { null }, wall.steps(sprint, 90), "Pushing against a wall is silent")

        // Half of this push goes into the wall, so 60 ticks cover 4.2 m and not 8.4.
        val along = field(Vec2(10.0, 9.35), Shape.Box(5.0, 8.0, 10.0, 1.0))
        assertEquals(3, along.steps(towards(30.0), 60).count { it != null }, "Only the metres he really covers count")

        // A long stride cut short leaves one short step to make up, not two at once.
        val hasty = on(null)
        hasty.steps(sprint, 7)
        hasty.steps(Input(stance = Stance.CROUCH), 8)
        assertEquals(1, hasty.steps(walk, 1).count { it != null })
        assertEquals(0, hasty.steps(walk, 5).count { it != null })
    }

    @Test
    fun `Move · stance and tired events fire once`() {
        /** Every stance and tired event, with the number of ticks played when it came. */
        fun World.news(input: Input, ticks: Int) = List(ticks) {
            rules.step(this, input)
            events.filter { it is Event.StanceChanged || it == Event.Tired }.map { tick to it }
        }.flatten()

        val world = open.world(seed = 7)
        assertEquals(listOf(8L to Event.StanceChanged(Stance.STAND, Stance.CROUCH)), world.news(Input(stance = Stance.CROUCH), 30))
        assertEquals(listOf(48L to Event.StanceChanged(Stance.CROUCH, Stance.PRONE)), world.news(Input(stance = Stance.PRONE), 30))
        assertEquals(listOf(78L to Event.StanceChanged(Stance.PRONE, Stance.STAND)), world.news(Input(stance = Stance.STAND), 30))
        // A change he takes back is no change.
        assertEquals(emptyList(), world.news(Input(stance = Stance.CROUCH), 7) + world.news(Input(stance = Stance.STAND), 30))

        val runner = open.world(seed = 7)
        runner.soldier.stamina = 1.9
        val sprint = Input(my = -1.0, sprint = true)
        assertEquals(listOf(5L to Event.Tired), runner.news(sprint, 5 + 45))
        assertEquals(0, runner.soldier.lockTicks)
        // He rested for 45 ticks and then empties what came back, which tires him once more.
        val again = runner.news(sprint, 60)
        assertEquals(listOf<Event>(Event.Tired), again.map { it.second })

        // Hanging on at zero is silent. No rule starts a climb yet, so the test sets it.
        val climber = open.world(seed = 7)
        climber.soldier.stamina = 0.9
        climber.soldier.action = Action.Climb(ticksLeft = 60)
        assertEquals(listOf(5L to Event.Tired), climber.news(Input(), 60))
        assertEquals(0.0, climber.soldier.stamina)
    }

    @Test
    fun `Move · being pushed round a corner never carries him into cover he had not reached`() {
        // The corner turns him a little farther than he asked, which is just far enough to touch the boulder.
        val shapes = arrayOf<Shape>(Shape.Box(9.0, 10.0, 1.0, 1.0), Shape.Circle(10.857, 10.4414, 0.5))
        val start = Vec2(10.225, 9.7319)
        val end = slide(field(start, *shapes), start, forward(147 * PI / 180) * 0.1).end
        for (shape in shapes) assertTrue(metresTo(shape, end) >= 0.35 - 1e-6, "Inside $shape at $end")

        // One long move turns many corners, and each adds a little.
        val rng = Rng(11)
        repeat(3000) { round ->
            val heap = Array<Shape>(8) {
                val x = rng.between(7.0, 12.0)
                val y = rng.between(7.0, 12.0)
                if (it % 2 == 0) Shape.Circle(x, y, rng.between(0.05, 1.0)) else Shape.Box(x, y, rng.between(0.05, 2.0), rng.between(0.05, 2.0))
            }
            val from = Vec2(rng.between(6.0, 14.0), rng.between(6.0, 14.0))
            val by = forward(rng.between(0.0, 2 * PI)) * rng.between(0.1, 8.0)
            if (heap.any { metresTo(it, from) < 0.35 }) return@repeat
            val to = slide(field(from, *heap), from, by).end
            for (shape in heap) assertTrue(metresTo(shape, to) >= 0.35 - 1e-6, "Round $round, inside $shape at $to")
        }
    }

    @Test
    fun `Move · every direction takes him equally far`() {
        for ((push, sprint, speed) in listOf(Triple(0.4, false, 2.2), Triple(1.0, false, 4.2), Triple(1.0, true, 6.0))) {
            // Straight, both keys at once, and all the way round. Two keys together report more than a full push.
            val keys = listOf(-1.0, 0.0, 1.0).flatMap { x -> listOf(-1.0, 0.0, 1.0).map { y -> Vec2(x, y) } } - Vec2(0.0, 0.0)
            for (stick in keys + List(72) { forward(it * PI / 36) }) {
                val world = field(Vec2(10.0, 10.0))
                val step = stick * push
                var before = world.soldier.pos
                repeat(30) {
                    rules.step(world, Input(mx = step.x, my = step.y, sprint = sprint))
                    assertEquals(speed / 30, distance(before, world.soldier.pos), 1e-9, "Stick $step, sprint $sprint")
                    before = world.soldier.pos
                }
                val straight = Vec2(10.0, 10.0) + stick * (speed / stick.length)
                assertEquals(0.0, distance(straight, before), 1e-9, "Stick $step, sprint $sprint")
            }
        }
    }

    @Test
    fun `Move · a glancing push slides along every side of a wall`() {
        val block = Shape.Box(5.0, 5.0, 10.0, 10.0)
        // Each side of the block: where he starts, the way along it and the way into it.
        val sides = listOf(
            Triple(Vec2(7.0, 4.65), Vec2(1.0, 0.0), Vec2(0.0, 1.0)), Triple(Vec2(15.35, 7.0), Vec2(0.0, 1.0), Vec2(-1.0, 0.0)),
            Triple(Vec2(13.0, 15.35), Vec2(-1.0, 0.0), Vec2(0.0, -1.0)), Triple(Vec2(4.65, 13.0), Vec2(0.0, -1.0), Vec2(1.0, 0.0)),
        )
        for ((start, along, into) in sides) for (way in listOf(1, -1)) for (degrees in listOf(1, 2, 5, 10, 20, 45, 70, 85)) for (sprint in listOf(false, true)) {
            val world = field(start + along * (if (way > 0) 0.0 else 6.0), block)
            val turn = degrees * PI / 180
            val stick = along * (way * StrictMath.cos(turn)) + into * StrictMath.sin(turn)
            val step = StrictMath.cos(turn) * (if (sprint) 6.0 else 4.2) / 30
            var before = world.soldier.pos
            world.push(Input(mx = stick.x, my = stick.y, sprint = sprint), 30) {
                val moved = it - before
                val what = "$degrees degrees, sprint $sprint, from $before to $it"
                assertEquals(step, (moved.x * along.x + moved.y * along.y) * way, 1e-9, "Along the wall. $what")
                assertEquals(0.0, moved.x * into.x + moved.y * into.y, 1e-9, "Into the wall. $what")
                before = it
            }
        }
    }

    @Test
    fun `Move · letting go midway still finishes one change of stance`() {
        for (from in Stance.entries) for (to in Stance.entries - from) for (moving in listOf(false, true)) {
            val ticks = if (from == Stance.PRONE || to == Stance.PRONE) 18 else 8
            val world = field(Vec2(10.0, 10.0)).also { it.soldier.stance = from }
            val changes = (1..90).flatMap { tick ->
                // He asks for a few ticks, then lets go of everything halfway.
                val held = tick <= ticks / 2
                rules.step(world, Input(mx = if (moving && held) 1.0 else 0.0, stance = to.takeIf { held }))
                world.events.filterIsInstance<Event.StanceChanged>().map { tick to it }
            }
            assertEquals(listOf(ticks to Event.StanceChanged(from, to)), changes, "Moving $moving")
            assertEquals(to, world.soldier.stance)
            assertNull(world.soldier.change, "Nothing is left waiting")
        }
    }
}
