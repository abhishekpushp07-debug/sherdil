package app.sherdil.ai.pressure

import app.sherdil.ai.minds.withMinds
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class FingerprintTest {
    private val here = Vec2(50.0, 50.0)
    private val there = Vec2(50.004, 50.0)

    private fun busy() = field().also {
        with(Pressure.of(it)) {
            strains[0] = Strain(0.4, since = 5)
            live += Grenade(by = 2, here, here, thrownTick = 3)
            spell = Spell(here, since = 5, lastDown = 9)
            lastThrow = 5
            windUp = WindUp(by = 2, here)
            used[2] = 1
        }
    }

    /** Every fact that decides what happens next, changed by itself. */
    private val changes = mapOf<String, Pressure.() -> Unit>(
        "hold" to { hold = true },
        "how suppressed" to { strains[0] = Strain(0.404, since = 5) },
        "suppressed since" to { strains[0] = Strain(0.4, since = 6) },
        "who is suppressed" to { strains[1] = checkNotNull(strains.remove(0)) },
        "thrower" to { live[0] = live[0].copy(by = 3) },
        "where a grenade came from" to { live[0] = live[0].copy(from = there) },
        "where it lands" to { live[0] = live[0].copy(landing = there) },
        "when it was thrown" to { live[0] = live[0].copy(thrownTick = 4) },
        "one more grenade" to { live += live[0] },
        "ducked place" to { spell = spell?.copy(at = there) },
        "ducked since" to { spell = spell?.copy(since = 6) },
        "last ducked" to { spell = spell?.copy(lastDown = 8) },
        "last throw" to { lastThrow = 6 },
        "who winds up" to { windUp = windUp?.copy(by = 3) },
        "what he throws at" to { windUp = windUp?.copy(target = there) },
        "grenades used" to { used[2] = 2 },
        "who used them" to { used[3] = checkNotNull(used.remove(2)) },
    )

    @Test
    fun `Fingerprint · suppression and grenades count`() {
        val plain = busy().fingerprint()
        for ((name, change) in changes) {
            val world = busy()
            val twin = world.copy()
            assertEquals(plain, twin.fingerprint(), "A copy is the same")
            Pressure.of(twin).change()
            assertNotEquals(plain, twin.fingerprint(), "The fingerprint misses: $name")
            assertEquals(twin.fingerprint(), twin.copy().fingerprint(), "The copy loses: $name")
            assertEquals(plain, world.fingerprint(), "The copy shares: $name")
        }
    }

    @Test
    fun `Fingerprint · a copy made in the middle of a siege plays on alike`() {
        val rules = Rules.BASE.with(Stage.FIRE) { world ->
            // Somebody fires past the soldier now and then.
            if (world.tick % 25 == 0L) shootAt(world, world.foes[0], Weapon.LMG, world.foes[1], chance = 0.5)
        }.withMinds().withPressure()
        fun World.play(ticks: Int): List<Event> = (1..ticks).flatMap {
            rules.step(this, Input(aad = tick >= 60, holdFire = true))
            events.toList()
        }
        val world = field()
        world.soldier.hp = 1e9
        world.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
        for (at in listOf(Vec2(45.0, 28.0), Vec2(55.0, 75.0))) world.man(at.x, at.y, FoeKind.GOLABAAZ).also { it.heading = PI; it.hp = 1e9 }

        // In the wind-up, in flight, and in the pause before the next throw.
        for (ticks in listOf(250, 35, 100)) {
            world.play(ticks)
            val twin = world.copy()
            val original = world.copy()
            val events = original.play(300)
            assertEquals(events, twin.play(300))
            assertEquals(original.fingerprint(), twin.fingerprint())
            assertTrue(events.any { it is Exploded } && events.any { it is Suppressed }, "Something happened")
        }
    }
}
