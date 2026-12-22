package app.sherdil.ai.pressure

import app.sherdil.rules.Body
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals

/** A round that is certain to go straight, and one that is certain to stray. */
private const val SURE = 1.0
private const val STRAY = 0.0

class SuppressTest {
    /** Who hears a round go past, when a man in the west fires at the soldier 40 metres to his east. */
    private fun near(chance: Double, vararg men: Pair<Double, Double>, seed: Long = 7, cover: World.() -> Unit = {}): List<Boolean> {
        val world = field(seed = seed)
        val shooter = world.man(10.0, 50.0)
        val ids = men.map { (x, y) -> world.man(x, y).id }
        world.cover()
        shootAt(world, shooter, Weapon.AK, world.soldier, chance)
        val near = nearRounds(world)
        assertEquals(near.distinct(), near, "Nobody counts one round twice")
        assertEquals(false, near.any { it.who == shooter.id }, "The shooter is not near his own round")
        return (ids + world.soldier.id).map { id -> near.any { it.who == id } }
    }

    @Test
    fun `Suppress · near rounds are counted`() {
        assertEquals(listOf(true, true, false, true), near(SURE, 30.0 to 51.4, 30.0 to 48.5, 30.0 to 51.6), "Beside the line")
        assertEquals(listOf(true, false, false, true), near(SURE, 51.4 to 50.0, 51.6 to 50.0, 8.4 to 50.0), "Beyond its ends")

        // The wall stops the round at 30, whether it was well aimed or not.
        for (chance in listOf(SURE, STRAY)) for (seed in 1L..20L) {
            val walled = near(chance, 28.0 to 50.4, 30.9 to 50.0, 32.0 to 50.0, 45.0 to 50.0, seed = seed) {
                piece(CoverKind.STONE_WALL_HIGH, 30.0, 40.0, 30.3, 60.0)
            }
            assertEquals(listOf(true, true, false, false, false), walled, "A stone wall ends the round, chance $chance, seed $seed")
        }
        assertEquals(listOf(true, true), near(SURE, 45.0 to 50.0) { piece(CoverKind.TIN_SHEET, 30.0, 40.0, 30.1, 60.0) }, "Tin does not stop it")

        val sheltered = near(SURE) {
            soldier.stance = Stance.CROUCH
            piece(CoverKind.SANDBAG_WALL, 48.7, 45.0, 49.3, 55.0)
        }
        assertEquals(listOf(true), sheltered, "He hears the round that strikes his own sandbags")
    }

    @Test
    fun `Suppress · each round keeps its own end`() {
        val world = field()
        val west = world.man(10.0, 50.0)
        val north = world.man(50.0, 10.0)
        val friend = world.man(80.0, 10.0)
        val behind = world.man(53.0, 50.0)
        assertEquals(emptyList(), nearRounds(world), "Silence")
        shootAt(world, west, Weapon.AK, world.soldier, SURE)
        shootAt(world, north, Weapon.LMG, friend, SURE)
        shootAt(world, world.soldier, Weapon.INSAS, west, SURE)
        val near = nearRounds(world).map { Triple(it.shot.who, it.shot.weapon, it.who) }
        assertEquals(listOf(Triple(west.id, Weapon.AK, 0L), Triple(north.id, Weapon.LMG, friend.id), Triple(0L, Weapon.INSAS, west.id)), near)
        assertEquals(false, near.any { it.third == behind.id })
    }

    /** Two foes can fire past the soldier at each other's side of the field, and he can fire past the third at the fourth. */
    private class Crossfire {
        val world = field()
        val west = world.man(10.0, 51.0)
        val east = world.man(90.0, 51.0)
        val beside = world.man(51.0, 30.0)
        val north = world.man(51.0, 10.0)
        val soldier = world.soldier.id
        private var shots: World.() -> Unit = {}
        private val rules = Rules.BASE.with(Stage.FIRE) { it.shots() }.withPressure()

        /** The shots fall in the first of these ticks. */
        fun step(ticks: Int = 1, shots: World.() -> Unit = {}) = repeat(ticks) {
            this.shots = if (it == 0) shots else ({})
            rules.step(world, Input(holdFire = true))
        }

        fun World.past(who: Body, rounds: Int = 1, weapon: Weapon = Weapon.AK) = repeat(rounds) {
            shootAt(this, who, weapon, if (who === soldier) north else east, SURE)
        }

        fun levels() = listOf(suppression(world, soldier), suppression(world, beside.id))
        fun pins() = listOf(pinned(world, soldier), pinned(world, beside.id))
    }

    /** The soldier and the foe beside his line of fire feel the same. */
    private fun assertLevels(expected: Double, actual: List<Double>, message: String? = null) =
        actual.forEach { assertEquals(expected, it, 1e-12, message) }

    @Test
    fun `Suppress · drains in two seconds`() = with(Crossfire()) {
        assertLevels(0.0, levels(), "Nothing has happened")
        step { past(west, 4); past(soldier, 4) }
        assertLevels(0.8, levels(), "Four near rounds")
        assertEquals(listOf(true, true), pins())
        assertEquals(0.0, suppression(world, east.id), "A foe does not fear his own side")
        assertEquals(0.0, suppression(world, west.id))
        step(30)
        assertLevels(0.4, levels(), "Half after a second")
        assertEquals(listOf(false, false), pins())

        val twin = world.copy()
        step(29)
        assertEquals(true, levels().all { it > 0.0 }, "Not yet empty after 59 ticks")
        step()
        assertEquals(listOf(0.0, 0.0), levels(), "Empty after 60 ticks")
        assertEquals(0.4, suppression(twin, soldier), 1e-12, "A copy keeps its own")

        step { past(west, 3) }
        assertEquals(listOf(true, false), pins(), "Three rounds pin him")
        step(30)
        step { past(west) }
        assertEquals(0.5, suppression(world, soldier), 1e-12, "A new round adds to what is left")
        step { past(west, 9) }
        assertEquals(1.0, suppression(world, soldier), "Never above one")
    }

    @Test
    fun `Suppress · a screen that reads the value does not change the run`() {
        val read = field()
        val unread = read.copy()
        for (world in listOf(read, unread)) Rules.BASE.withPressure().step(world, Input())
        suppression(read, read.soldier.id)
        assertEquals(unread.fingerprint(), read.fingerprint())
    }

    @Test
    fun `Suppress · the mmg counts double`() {
        fun after(vararg weapons: Weapon) = with(Crossfire()) {
            step { for (weapon in weapons) { past(west, weapon = weapon); past(soldier, weapon = weapon) } }
            levels()
        }
        assertLevels(0.8, after(Weapon.LMG, Weapon.LMG), "Two rounds of the machine gun")
        assertLevels(0.4, after(Weapon.AK, Weapon.AK), "Two rounds of the AK")
        assertLevels(0.6, after(Weapon.AK, Weapon.LMG), "One of each")
        assertLevels(1.0, after(Weapon.LMG, Weapon.LMG, Weapon.LMG), "Never above one")
        for (weapon in Weapon.entries) if (weapon != Weapon.LMG) assertLevels(0.2, after(weapon), "One round of the ${weapon.id}")
    }
}
