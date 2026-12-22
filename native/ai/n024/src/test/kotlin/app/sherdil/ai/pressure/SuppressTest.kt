package app.sherdil.ai.pressure

import app.sherdil.rules.Body
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Stance
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hitChance
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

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

        // A round whose target is already dead brings no hit, and a blast in the same tick must not pass for its end.
        world.events.clear()
        world.events += Event.Shot(west.id, Weapon.AK, west.pos, world.soldier.pos, world.soldier.id)
        applyHit(world, Hit(friend.id, 10.0, Cause.BLAST, friend.pos, by = null))
        assertEquals(emptyList(), nearRounds(world), "A blast is not a round")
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

        // Those who are fired at outlive the test, because a dead man feels nothing.
        init {
            for (target in listOf(east, north)) target.hp = 10_000.0
        }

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

    /** The bearing the soldier feels when a foe fires over him from this place. */
    private fun bearing(facing: Double, from: Vec2): Double {
        val world = field()
        world.soldier.heading = facing
        val shooter = world.man(from.x, from.y)
        val target = world.man(100 - from.x, 100 - from.y)
        Rules.BASE.with(Stage.FIRE) { shootAt(it, shooter, Weapon.AK, target, SURE) }.withPressure().step(world, Input(holdFire = true))
        return world.events.filterIsInstance<Suppressed>().single().bearing
    }

    @Test
    fun `Suppress · near fire blooms the soldier`() {
        with(Crossfire()) {
            val gun = world.soldier.gun!!
            step { past(west) }
            assertEquals(0.05, gun.bloom, 1e-12, "One round of the AK")
            step { past(west, weapon = Weapon.LMG) }
            assertEquals(0.15, gun.bloom, 1e-12, "One more of the machine gun, and nothing has recovered yet")
            step { past(soldier, 3) }
            assertEquals(0.15, gun.bloom, 1e-12, "His own rounds do not shake him")
            assertEquals(false, world.events.any { it is Suppressed }, "Only what he feels darkens his screen")
            step(30)
            assertEquals(0.0, gun.bloom, "It recovers as it does after his own shots")

            gun.bloom = 0.58
            gun.bloomIdleTicks = 0
            step { past(west) }
            assertEquals(0.6, gun.bloom, 1e-12, "Never above the most his own fire can reach")

            world.soldier.hand = Slot.KHUKRI
            step { past(west) }
            assertEquals(true, world.events.any { it is Suppressed }, "The screen darkens without a gun as well")
        }
        with(Crossfire()) {
            step { past(west); past(west, weapon = Weapon.LMG) }
            val strengths = world.events.filterIsInstance<Suppressed>().map { it.strength }
            assertEquals(2, strengths.size)
            assertEquals(0.2, strengths[0], 1e-12)
            assertEquals(0.6, strengths[1], 1e-12)
        }

        val north = Vec2(50.0, 20.0)
        val east = Vec2(80.0, 50.0)
        for ((facing, from, expected) in listOf(
            Triple(0.0, north, 0.0), Triple(0.0, east, 90.0), Triple(0.0, Vec2(20.0, 50.0), -90.0), Triple(90.0, east, 0.0),
            Triple(-90.0, north, 90.0), Triple(350.0, north, 10.0), Triple(-170.0, Vec2(50.0, 80.0), -10.0),
        )) assertEquals(degrees(expected), bearing(degrees(facing), from), 1e-9, "Facing $facing, fired on from $from")
    }

    @Test
    fun `Suppress · the screen edge darkens and clears`() {
        fun sides(strength: Double, bearing: Double, age: Double) = edgeShade(strength, bearing, age).run { listOf(top, right, bottom, left) }
        fun assertSides(expected: List<Double>, actual: List<Double>, message: String) =
            expected.zip(actual).forEach { (want, got) -> assertEquals(want, got, 1e-12, "$message gave $actual") }

        for ((bearing, darkest) in listOf(0.0 to 0, 90.0 to 1, 180.0 to 2, -180.0 to 2, -90.0 to 3, 44.0 to 0, 46.0 to 1, -46.0 to 3, -136.0 to 2)) {
            assertSides(List(4) { if (it == darkest) 0.6 else 0.2 }, sides(1.0, degrees(bearing), 0.0), "Fire from $bearing degrees")
        }
        // Halfway between two sides, one of them still wins.
        for (corner in listOf(45.0, 135.0, -45.0, -135.0)) assertEquals(1, sides(1.0, degrees(corner), 0.0).count { it > 0.5 }, "$corner")

        assertSides(listOf(0.15, 0.05, 0.05, 0.05), sides(0.5, 0.0, 1.0), "Half strength after one second")
        val clear = List(4) { 0.0 }
        assertEquals(clear, sides(1.0, 0.0, 2.0), "Clear after two seconds")
        assertEquals(clear, sides(1.0, 0.0, 9.0), "And it stays clear")
        assertEquals(clear, sides(0.0, 0.0, 0.0), "No strength")
        assertSides(sides(1.0, 0.0, 0.0), sides(2.0, 0.0, -1.0), "Never darker than full strength at once")
    }

    @Test
    fun `Suppress · a slow gun can still answer a man who keeps firing past it`() = with(Crossfire()) {
        val soldier = world.soldier
        val gun = world.newGun(Weapon.SNIPER)
        soldier[Slot.LONG0] = gun
        // Bursts of three from the AK, one every 18 ticks.
        val blooms = (0 until 300).map { tick ->
            step { if (tick % 18 in listOf(0, 3, 6)) past(west) }
            gun.bloom
        }
        val good = blooms.count { hitChance(world, soldier, north, gun.weapon, it) >= gun.weapon.fireAt }
        assertTrue(good >= 150, "Good enough to fire on only $good of 300 ticks")
        assertTrue(blooms.max() > 0.05, "And yet it does shake")
        assertTrue(blooms.zipWithNext().any { (before, after) -> after < before }, "It recovers between bursts")
    }
}
