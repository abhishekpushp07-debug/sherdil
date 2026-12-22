package app.sherdil.ai.senses

import app.sherdil.rules.Action
import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class NoiseTest {
    /** The noise line of the design page. */
    private val design = repoText("docs/v2/SENSES.md").lines().single { it.startsWith("- **noise:**") }

    private fun numbers(pattern: String) =
        checkNotNull(Regex(pattern).find(design)) { "The design no longer says: $pattern" }.groupValues.drop(1).map { it.toDouble() }

    @Test
    fun `Noise · footsteps scale with stance and surface`() {
        val (crouch, walk, run, sprint, prone) = numbers("""crouch-walk ([\d.]+) m, walk (\d+), run (\d+), sprint (\d+), prone (\d+)""")
        val (snow, wood, grass) = numbers("""snow x([\d.]+), wood floor x([\d.]+), grass x([\d.]+)""")
        val upright = mapOf(Gait.STILL to 0.0, Gait.WALK to walk, Gait.RUN to run, Gait.SPRINT to sprint)
        val louder = mapOf(Surface.GROUND to 1.0, Surface.SNOW to snow, Surface.WOOD to wood, Surface.GRASS to grass)
        for (stance in Stance.entries) for (gait in Gait.entries) for (surface in Surface.entries) {
            val metres = when {
                gait == Gait.STILL -> 0.0
                stance == Stance.CROUCH -> crouch
                stance == Stance.PRONE -> prone
                else -> upright.getValue(gait)
            }
            assertEquals(metres * louder.getValue(surface), stepRadius(stance, gait, surface), 1e-12, "$stance $gait $surface")
        }
        assertEquals(3.75, stepRadius(Stance.CROUCH, Gait.WALK, Surface.WOOD), 1e-12)
    }

    @Test
    fun `Noise · real footsteps carry exactly that far`() {
        val sticks = mapOf(Gait.WALK to Input(mx = 0.4), Gait.RUN to Input(mx = 0.8), Gait.SPRINT to Input(mx = 1.0, sprint = true))
        for (stance in Stance.entries) for ((gait, stick) in sticks) for (surface in Surface.entries) {
            val world = duel(30.0, surface = surface).also { it.soldier.stance = stance }
            while (world.events.none { it is Event.Step }) Rules.BASE.step(world, stick)
            // Nobody can run while he is low, whatever the stick asks.
            val real = if (stance == Stance.STAND) gait else Gait.WALK
            val step = world.events.filterIsInstance<Event.Step>().single()
            assertEquals(Event.Step(world.soldier.id, world.soldier.pos, surface, stepRadius(stance, real, surface)), step)
        }
        val still = duel(30.0)
        Rules.BASE.play(still, 60)
        assertEquals(emptyList(), still.events.filterIsInstance<Event.Step>())
    }

    @Test
    fun `Noise · every other action has a radius`() {
        val (quiet, kicked, least, most, glass, blast) =
            numbers("""door opened quietly (\d+), kicked (\d+); container (\d+) to (\d+); glass (\d+); blast (\d+)""")
        assertEquals(
            // The last four come from the S011 cards, because the design page has no number for them.
            mapOf(
                Sound.BLAST to blast, Sound.QUIET_DOOR to quiet, Sound.KICKED_DOOR to kicked, Sound.GLASS to glass,
                Sound.STONE to 12.0, Sound.RELOAD to 5.0, Sound.ROLL to 14.0, Sound.PICKUP to 8.0,
            ),
            Sound.entries.associateWith { it.radius },
        )
        assertEquals(listOf(least, least, 11.0, most, most), listOf(0.0, 8.0, 11.0, 15.0, 40.0).map(::containerRadius))
    }

    /** Every noise of these steps with the tick that made it. */
    private fun noises(world: World, ticks: Int, input: Input = Input()): List<Pair<Long, Event.Noise>> = buildList {
        repeat(ticks) {
            GAME.step(world, input)
            world.events.filterIsInstance<Event.Noise>().mapTo(this) { world.tick to it }
        }
    }

    @Test
    fun `Noise · a reload is heard once, where it began`() {
        val world = duel(30.0)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS, rounds = 5)
        world.soldier.ammo.add(Calibre.MM556, 60)
        val reload = Input(mx = 0.4, reload = true, holdFire = true)
        val (first) = noises(world, 1, reload)
        assertEquals(1L to Event.Noise(world.soldier.id, world.soldier.pos, 5.0), first)
        assertEquals(emptyList(), noises(world, 90, reload))
        // It finished: 20 in the magazine and the one that stayed in the chamber.
        assertEquals(21, world.soldier.gun?.rounds)
    }

    @Test
    fun `Noise · a roll is heard once, where it began`() {
        val world = duel(30.0).also { it.foes[0].heading = 0.0 }
        assertEquals(emptyList(), noises(world, 1))
        world.soldier.action = Action.Roll(heading = 0.0, ticksLeft = 15)
        val roll = Event.Noise(world.soldier.id, SOLDIER_AT, 14.0)
        assertEquals(listOf(2L to roll), noises(world, 1))

        // A copy in the middle of a roll knows that this one was already heard, and so does the fingerprint.
        val copy = world.copy()
        assertEquals(emptyList(), noises(copy, 5))
        val fresh = world.copy()
        fresh.parts.remove("n021")
        assertNotEquals(world.fingerprint(), fresh.also { Senses.of(it) }.fingerprint())

        world.soldier.action = null
        assertEquals(emptyList(), noises(world, 5))
        world.soldier.action = Action.Roll(heading = 0.0, ticksLeft = 15)
        assertEquals(listOf(8L to roll), noises(world, 5))
    }
}

private operator fun <T> List<T>.component6() = this[5]
