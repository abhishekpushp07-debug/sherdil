package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.ceil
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
}
