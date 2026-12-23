package app.sherdil.rules

import java.lang.reflect.Field
import java.lang.reflect.Modifier
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Awkward places and hasty thumbs. Every number here comes from the pocket cards. */
class MoveEdgeTest {
    private val rules = Rules.BASE

    private fun field(at: Vec2, vararg shapes: Shape, metres: Double = 20.0, zones: List<Zone> = emptyList()) = World(
        seed = 7, size = Size(metres, metres), soldier = Soldier(0, at, 100.0), nextId = 100,
        cover = shapes.mapIndexed { index, shape -> Cover(index + 1L, CoverKind.STONE_WALL_HIGH, shape, 0.0) },
        zones = zones,
    )

    @Test
    fun `Move · he cannot squeeze between a boulder and the edge of the map`() {
        for (side in listOf(1, -1)) for (degrees in -40..40 step 5) {
            // The gap at the edge is half a metre and he is 0.7 m wide.
            val world = field(Vec2(0.5, 10.0 + 3.0 * side), Shape.Circle(1.5, 10.0, 1.0))
            val turn = degrees * PI / 180
            repeat(60) {
                rules.step(world, Input(mx = StrictMath.sin(turn), my = -side * StrictMath.cos(turn), sprint = true))
                val at = world.soldier.pos
                val where = "Side $side, $degrees degrees, tick ${world.tick} at $at"
                assertTrue(at.x >= 0.35 && hypot(at.x - 1.5, at.y - 10.0) >= 1.35 - 1e-9, where)
                assertFalse(at.x < 1.5 && (at.y - 10.0) * side < 0.0, where)
            }
        }
    }

    @Test
    fun `Move · tapping crouch and stand in turn changes nothing`() {
        val world = field(Vec2(10.0, 10.0))
        repeat(60) { tick ->
            rules.step(world, Input(stance = if (tick % 8 < 7) Stance.CROUCH else Stance.STAND))
            assertEquals(Stance.STAND, world.soldier.stance)
            assertEquals(emptyList(), world.events.filterIsInstance<Event.StanceChanged>())
        }
        assertEquals(StanceChange(Stance.CROUCH, 4), world.soldier.change)
    }

    @Test
    fun `Move · a hasty thumb sprints only after a whole double push`() {
        /** Plays each set of controls for its number of ticks and tells how he moves at the end. */
        fun gait(vararg parts: Pair<Input, Int>): Gait {
            val world = field(Vec2(1.0, 10.0))
            for ((input, ticks) in parts) repeat(ticks) { rules.step(world, input) }
            return world.soldier.gait
        }
        val full = Input(mx = 1.0)
        val half = Input(mx = 0.5)
        assertEquals(Gait.SPRINT, gait(full to 6, Input() to 1, half to 2, full to 6), "One tick in the middle is a release")
        assertEquals(Gait.RUN, gait(full to 6, Input() to 2, Input(stance = Stance.CROUCH) to 1, Input(stance = Stance.STAND) to 1, full to 1), "He began to crouch")
        assertEquals(Gait.RUN, gait(full.copy(sprint = true) to 6, full to 1), "The button was let go")
    }

    @Test
    fun `Stamina · one empty bar tires him once and holds him for 45 ticks`() {
        val world = field(Vec2(1.0, 10.0)).also { it.soldier.stamina = 1.0 }
        val sprint = Input(mx = 1.0, sprint = true)
        var tired = 0
        val gaits = List(3 + 45 + 1) {
            rules.step(world, sprint)
            tired += world.events.count { it == Event.Tired }
            world.soldier.gait
        }
        // 0.4 a tick empties one point on the third.
        assertEquals(List(3) { Gait.SPRINT } + List(45) { Gait.RUN } + Gait.SPRINT, gaits)
        assertEquals(1, tired)
    }

    @Test
    fun `Replay · every control the player has reaches the fingerprint`() {
        val fields = Input::class.java.declaredFields.filter { !Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        val build = Input::class.java.declaredConstructors.single { it.parameterCount == fields.size }
        /** The controls at rest with one of them used. */
        fun using(field: Field): Input {
            val value: Any = when (field.type) {
                Double::class.java -> 0.5
                Boolean::class.java -> true
                java.lang.Long::class.java -> 0L
                DropPack::class.java -> DropPack("bandage", 1)
                else -> requireNotNull(field.type.enumConstants) { "Add an example for ${field.name}" }.first()
            }
            return build.newInstance(*fields.map { if (it == field) value else it.get(Input()) }.toTypedArray()) as Input
        }
        fun print(input: Input) = field(Vec2(10.0, 10.0)).also { Rules.EMPTY.step(it, input) }.fingerprint()
        val prints = fields.associate { it.name to print(using(it)) } + ("nothing" to print(Input()))
        assertEquals(fields.size + 1, prints.values.toSet().size, "Two of these look the same: $prints")
    }

    @Test
    fun `Replay · a copy taken at any moment plays on in the same way`() {
        val full = Input(mx = 1.0)
        // A double push until he is spent, a change of mind on the way down, and a sprint as soon as he may.
        val route = List(4) { full } + List(3) { Input() } + List(14) { full } + Input(stance = Stance.PRONE) + List(9) { Input(mx = 0.4) } +
            Input(stance = Stance.CROUCH) + List(9) { Input() } + Input(stance = Stance.STAND) + List(30) { Input(my = 1.0, sprint = true) }
        fun World.play(inputs: List<Input>) = inputs.map { rules.step(this, it); events.toList() to fingerprint() }
        fun start() = field(Vec2(5.0, 5.0)).also { it.soldier.stamina = 2.0 }

        val whole = start().play(route)
        val events = whole.flatMap { it.first }
        assertEquals(1, events.count { it == Event.Tired })
        assertEquals(2, events.count { it is Event.StanceChanged })
        val world = start()
        for (tick in route.indices) {
            assertEquals(whole.drop(tick), world.copy().play(route.drop(tick)), "Copied after $tick ticks")
            rules.step(world, route[tick])
        }
    }

    @Test
    fun `Move · turning the stick all the way round brings him back`() {
        for ((push, sprint, metresPerTick) in listOf(Triple(0.4, false, 2.2 / 30), Triple(1.0, false, 4.2 / 30), Triple(1.0, true, 6.0 / 30))) {
            val start = Vec2(30.0, 30.0)
            val world = field(start, metres = 60.0)
            repeat(180) {
                val turn = it * 2 * PI / 180
                val before = world.soldier.pos
                rules.step(world, Input(mx = push * StrictMath.sin(turn), my = -push * StrictMath.cos(turn), sprint = sprint))
                assertEquals(metresPerTick, distance(before, world.soldier.pos), 1e-9, "Heading ${it * 2}, push $push")
            }
            assertEquals(0.0, distance(start, world.soldier.pos), 1e-9, "Push $push")
        }

        // Two keys together report a longer push than one key, and it buys nothing.
        for (x in -1..1) for (y in -1..1) if (x != 0 || y != 0) {
            val world = field(Vec2(10.0, 10.0))
            repeat(30) { rules.step(world, Input(mx = x.toDouble(), my = y.toDouble())) }
            val metres = 4.2 / hypot(x.toDouble(), y.toDouble())
            assertEquals(0.0, distance(Vec2(10.0 + x * metres, 10.0 + y * metres), world.soldier.pos), 1e-9, "Keys $x and $y")
        }
    }

    @Test
    fun `Move · letting go at any moment of a stance change finishes it once`() {
        for ((stance, ticks) in listOf(Stance.CROUCH to 8, Stance.PRONE to 18)) for (held in 1..ticks) {
            val world = field(Vec2(10.0, 10.0))
            val done = (1..60).filter { tick ->
                rules.step(world, Input(stance = stance.takeIf { tick <= held }))
                world.events.any { it is Event.StanceChanged }
            }
            assertEquals(listOf(ticks), done, "$stance held for $held ticks")
            assertEquals(stance, world.soldier.stance)
        }

        // Crouch and then prone before he is down. Only the last wish counts, and the first never comes back.
        for (second in 2..8) {
            val world = field(Vec2(10.0, 10.0))
            val changes = (1..60).flatMap { tick ->
                rules.step(world, Input(stance = when (tick) { 1 -> Stance.CROUCH; second -> Stance.PRONE; else -> null }))
                world.events.filterIsInstance<Event.StanceChanged>().map { tick to it }
            }
            assertEquals(listOf(second + 17 to Event.StanceChanged(Stance.STAND, Stance.PRONE)), changes, "Second wish on tick $second")
        }
    }

    @Test
    fun `Stamina · on a long route he may sprint again on tick 296 and tick 394`() {
        // 100 points last 250 ticks at 12 a second. The wait is 45 ticks, and rest gives back 21 points at 14 a second.
        // Those last 52 and a half ticks, so he is spent again on tick 348 and waits until 393.
        val world = field(Vec2(1.0, 1.0), metres = 80.0)
        val gaits = (1..394).map { tick ->
            val push = if (tick in 266..275) 0.4 else 1.0
            val south = tick > 275
            rules.step(world, Input(mx = if (south) 0.0 else push, my = if (south) push else 0.0, sprint = true))
            world.soldier.gait
        }
        assertEquals((1..394).filter { it <= 250 || it in 296..348 || it == 394 }, gaits.indices.filter { gaits[it] == Gait.SPRINT }.map { it + 1 })
        assertEquals((266..275).toList(), gaits.indices.filter { gaits[it] == Gait.WALK }.map { it + 1 })
        assertEquals(1.0 + (250 * 6.0 + 15 * 4.2 + 10 * 2.2) / 30, world.soldier.pos.x, 1e-9)
        assertEquals(1.0 + (54 * 6.0 + 65 * 4.2) / 30, world.soldier.pos.y, 1e-9)
    }

    /** Walls, boulders and passages that leave this many metres free around x = 10. */
    private fun gaps(metres: Double): List<Array<Shape>> {
        val west = 10 - metres / 2
        val east = 10 + metres / 2
        val planks = arrayOf<Shape>(Shape.Box(west - 3, 9.95, 3.0, 0.1), Shape.Box(east, 9.95, 3.0, 0.1))
        val boulders = arrayOf<Shape>(Shape.Circle(west - 1, 10.0, 1.0), Shape.Circle(east + 1, 10.0, 1.0))
        val corridor = arrayOf<Shape>(Shape.Box(west - 3, 9.0, 3.0, 2.0), Shape.Box(east, 9.0, 3.0, 2.0))
        // Two metres wide at both ends, narrower in two steps towards the middle.
        val funnel = listOf(9.2 to 1.0, 9.6 to 0.6).flatMap { (north, side) ->
            listOf(Shape.Box(6.0, north, 4 - side, 2 * (10 - north)), Shape.Box(10 + side, north, 4 - side, 2 * (10 - north)))
        }.toTypedArray<Shape>() + planks
        return listOf(planks, boulders, arrayOf(boulders[0], planks[1]), arrayOf(planks[1], boulders[0]), corridor, funnel)
    }

    /** Runs or sprints at the gap from two metres away and tells whether he reaches the other side. */
    private fun passes(cover: Array<Shape>, side: Int, degrees: Int, x: Double, sprint: Boolean): Boolean {
        val world = field(Vec2(x, 10.0 + 2.0 * side), *cover)
        val turn = degrees * PI / 180
        repeat(60) {
            rules.step(world, Input(mx = StrictMath.sin(turn), my = -side * StrictMath.cos(turn), sprint = sprint))
            val at = world.soldier.pos
            if (at.x in 9.0..11.0 && (at.y - 10.0) * side < 0.0) return true
        }
        return false
    }

    @Test
    fun `Move · a gap narrower than a body stops him from both ends`() {
        // Between two round things less than a centimetre too close, he may slip past the tightest point within one piece of a move.
        for (metres in listOf(0.1, 0.6, 0.69)) for ((index, cover) in gaps(metres).withIndex()) {
            for (side in listOf(1, -1)) for (degrees in -15..15) for (sprint in listOf(false, true)) {
                assertFalse(passes(cover, side, degrees, x = 9.8, sprint), "$metres m, cover $index, side $side, $degrees degrees, sprint $sprint")
            }
        }
    }

    @Test
    fun `Move · a gap as wide as a body lets him through`() {
        for (metres in listOf(0.7, 0.71, 0.9)) for ((index, cover) in gaps(metres).withIndex()) {
            for (side in listOf(1, -1)) for (x in listOf(9.8, 10.0, 10.2)) for (sprint in listOf(false, true)) {
                assertTrue(passes(cover, side, 0, x, sprint), "$metres m, cover $index, side $side, from $x, sprint $sprint")
            }
        }
    }

    @Test
    fun `Move · he counts as bumped only while something is in his way`() {
        // His edge is 0.35 m from his middle, so 0.2 m of open ground lies between him and the wall.
        val world = field(Vec2(10.0, 9.55), Shape.Box(5.0, 8.0, 10.0, 1.0))
        fun bumps(input: Input, ticks: Int) = List(ticks) {
            rules.step(world, input)
            world.soldier.bumped
        }
        assertEquals(listOf(false, true, true), bumps(Input(my = -1.0), 3), "Running into the wall")
        assertEquals(listOf(true, true), bumps(Input(mx = 0.8, my = -0.6), 2), "Sliding along it")
        assertEquals(listOf(false, false), bumps(Input(mx = 1.0), 2), "Running beside it")
        bumps(Input(my = -1.0), 1)
        assertEquals(listOf(false), bumps(Input(), 1), "Letting go")
    }

    @Test
    fun `Move · the step that lands on snow sounds like snow`() {
        // Walking, his first 0.75 m stride ends on tick 11 at 0.807 m. The snow begins at 0.8 m.
        val world = field(Vec2(10.0, 10.8), zones = listOf(Zone(Shape.Box(0.0, 0.0, 20.0, 10.0), Surface.SNOW, 0.0)))
        repeat(11) { rules.step(world, Input(my = -0.4)) }
        val step = world.events.filterIsInstance<Event.Step>().single()
        assertEquals(Surface.SNOW, step.surface)
        assertEquals(7.2, step.radius, 1e-9)
    }

    /** Walks on and gives back how many steps were heard and how far he went. */
    private fun World.heard(ticks: Int, input: (Int) -> Input): Pair<Int, Double> {
        var steps = 0
        var metres = 0.0
        for (tick in 1..ticks) {
            val from = soldier.pos
            rules.step(this, input(tick))
            steps += events.count { it is Event.Step }
            metres += (soldier.pos - from).length
        }
        return steps to metres
    }

    @Test
    fun `Move · his steps are heard while he changes his stance`() {
        val world = field(Vec2(20.0, 38.0), metres = 40.0)
        // He changes his mind before he is down, again and again, so he is never done with it.
        val (steps, metres) = world.heard(400) {
            val input = Input(my = -0.4, stance = if (it / 5 % 2 == 0) Stance.PRONE else Stance.CROUCH)
            if (it > 1) assertTrue(world.soldier.change != null, "He is done on tick $it")
            input
        }
        assertTrue(metres > 8, "He went only $metres m")
        assertEquals((metres / 0.75).toInt(), steps, "Steps on $metres m")
    }

    @Test
    fun `Move · his steps are heard while he creeps along a wall that he pushes against`() {
        // He faces the wall but for five degrees, so he slides along it by 6 mm a tick.
        val world = field(Vec2(3.0, 9.9), Shape.Box(0.0, 9.0, 20.0, 0.5))
        val (steps, metres) = world.heard(900) { Input(mx = 0.4 * StrictMath.sin(5 * PI / 180), my = -0.4 * StrictMath.cos(5 * PI / 180)) }
        assertTrue(metres / 900 in 0.005..0.008, "He goes ${metres / 900} m a tick")
        assertEquals((metres / 0.75).toInt(), steps, "Steps on $metres m")
    }
}
