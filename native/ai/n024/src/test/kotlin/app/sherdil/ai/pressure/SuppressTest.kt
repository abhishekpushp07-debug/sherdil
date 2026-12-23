package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Body
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hitChance
import app.sherdil.rules.shootAt
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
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
    }

    /** Two foes can fire past the soldier at each other's side of the field, and he can fire past the third at the fourth. */
    private class Crossfire {
        val world = field()
        val west = world.man(10.0, 51.0)
        val east = world.man(90.0, 51.0)
        val beside = world.man(51.0, 30.0)
        val north = world.man(51.0, 10.0)
        val soldier = world.soldier.id
        private val places = world.foes.associate { it.id to it.pos }
        private var shots: World.() -> Unit = {}

        // Those who are fired at outlive the test, because a dead man feels nothing.
        init {
            for (target in listOf(east, north)) target.hp = 10_000.0
            // And nobody goes looking for the one who fires.
            for (foe in world.foes) Senses.of(world)[foe].asleep = true
        }

        private val rules = Rules.BASE.with(Stage.FIRE) { it.shots() }.withPressure()

        /** The shots fall in the first of these ticks. */
        fun step(ticks: Int = 1, shots: World.() -> Unit = {}) = repeat(ticks) {
            this.shots = if (it == 0) shots else ({})
            rules.step(world, Input(holdFire = true))
            // Men who hear shots would dash away, and then the rounds fly elsewhere.
            for (foe in world.foes) foe.pos = places.getValue(foe.id)
        }

        fun World.past(who: Body, rounds: Int = 1, weapon: Weapon = Weapon.AK) = repeat(rounds) {
            shootAt(this, who, weapon, if (who === soldier) north else east, SURE)
        }

        fun levels() = listOf(suppression(world, soldier), suppression(world, beside.id))
        fun pins() = listOf(pinned(world, soldier), pinned(world, beside.id))
    }

    @Test
    fun `Suppress · a second round at a man who just died is still heard`() {
        val world = field()
        val shooter = world.man(10.0, 50.0)
        val beside = world.man(30.0, 50.5)
        val beyond = world.man(60.0, 50.5)
        world.piece(CoverKind.STONE_WALL_HIGH, 53.0, 40.0, 54.0, 60.0)
        for (at in listOf(50.0, 70.0)) {
            // The round brings no hit, and a blast in the same tick must not pass for its end.
            world.events.clear()
            world.events += Event.Shot(shooter.id, Weapon.AK, shooter.pos, Vec2(at, 50.0), world.soldier.id)
            applyHit(world, Hit(beyond.id, 1.0, Cause.BLAST, beyond.pos, by = shooter.id))
            assertEquals(listOf(world.soldier.id, beside.id), nearRounds(world).map { it.who }, "Aimed at $at")
        }
    }

    @Test
    fun `Suppress · the dead hear nothing and those who gave up do`() {
        val world = field()
        val shooter = world.man(10.0, 50.0)
        val dead = world.man(30.0, 50.5).also { it.hp = 0.0 }
        val gaveUp = world.man(31.0, 50.5).also { it.surrendered = true }
        shootAt(world, shooter, Weapon.AK, world.soldier, SURE)
        assertEquals(listOf(false, true), listOf(dead, gaveUp).map { man -> nearRounds(world).any { it.who == man.id } })

        val touching = field()
        shootAt(touching, touching.man(50.0, 50.0), Weapon.AK, touching.soldier, SURE)
        assertEquals(0L, nearRounds(touching).single().who, "A shot of no length is near as well")
    }

    /** Whether a man 5 metres past a piece notices stray rounds down a lane, whatever the seed. */
    private fun strays(kind: CoverKind, stance: Stance = Stance.STAND, shooter: World.() -> Body = { man(10.0, 50.0) }, target: World.() -> Body = { soldier }): Boolean {
        val heard = (1L..20L).map { seed ->
            val world = field(seed = seed)
            val man = world.man(35.0, 50.0)
            val from = world.shooter()
            val to = world.target()
            from.stance = stance
            to.stance = stance
            world.piece(kind, 30.0, 40.0, 30.3, 60.0)
            shootAt(world, from, Weapon.AK, to, STRAY)
            nearRounds(world).any { it.who == man.id }
        }
        return heard.distinct().single()
    }

    @Test
    fun `Suppress · cover stops a stray round as it stops any other`() {
        assertEquals(true, strays(CoverKind.TIN_SHEET))
        assertEquals(false, strays(CoverKind.WRECK))
        assertEquals(true, strays(CoverKind.STONE_WALL_LOW), "It flies over a low wall between standing men")
        assertEquals(false, strays(CoverKind.STONE_WALL_LOW, Stance.CROUCH), "But not between men who crouch")
        val far: World.() -> Body = { man(50.0, 50.0).also { soldier.pos = Vec2(90.0, 90.0) } }
        assertEquals(false, strays(CoverKind.STONE_WALL_HIGH, target = far), "Meant for a foe")
        val west: World.() -> Body = { soldier.also { it.pos = Vec2(10.0, 50.0) } }
        assertEquals(false, strays(CoverKind.STONE_WALL_HIGH, shooter = west, target = { man(50.0, 50.0) }), "Fired by the soldier")
    }

    @Test
    fun `Suppress · the mark, the calm and the memory are exact`() {
        fun after(ticks: Int, strain: Strain) = field().also {
            Pressure.of(it).strains[0] = strain
            repeat(ticks) { _ -> Rules.BASE.withPressure().step(it, Input()) }
        }
        assertEquals(listOf(true, false), listOf(0, 1).map { pinned(after(it, Strain(0.6, since = 0)), 0) }, "Pinned at 0.6 and free just below")
        assertEquals(0.0, suppression(after(90, Strain(0.8, since = 0)), 0), "Long after the last round")

        val strains = listOf(1L to Strain(0.4, 5), 1L to Strain(0.404, 5), 1L to Strain(0.4, 6), 2L to Strain(0.4, 5))
        assertEquals(4, strains.map { (who, strain) -> field().also { Pressure.of(it).strains[who] = strain }.fingerprint() }.distinct().size)
        val held = field().also { Pressure.of(it).hold = true }
        assertTrue(Pressure.of(held.copy()).hold)
        assertNotEquals(field().also { Pressure.of(it) }.fingerprint(), held.fingerprint())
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
        // Without a gun he has no target, so he keeps facing this way.
        world.soldier.hand = Slot.KHUKRI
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

    @Test
    fun `Suppress · only the gun in his hand shakes, and only if it can steady again`() {
        with(Crossfire()) {
            val slung = world.newGun(Weapon.PISTOL).also { world.soldier[Slot.SIDE] = it }
            step { past(west) }
            assertEquals(0.05, world.soldier.gun!!.bloom, 1e-12)
            assertEquals(0.0, slung.bloom)
        }
        with(Crossfire()) {
            val launcher = world.newGun(Weapon.UBGL).also { world.soldier[Slot.LONG0] = it }
            step { past(west) }
            assertTrue(world.events.any { it is Suppressed })
            assertEquals(0.0, launcher.bloom)
        }
    }

    @Test
    fun `Suppress · the dark edge is measured from the man he aims at`() {
        val world = field()
        val east = world.man(80.0, 50.0).also { it.aiming = true; it.hp = 10_000.0 }
        val south = world.man(50.0, 80.0)
        val rules = Rules.BASE.with(Stage.FIRE) { for (foe in listOf(east, south)) shootAt(it, foe, Weapon.AK, it.soldier, SURE) }.withPressure()
        rules.step(world, Input(holdFire = true))
        val bearings = world.events.filterIsInstance<Suppressed>().map { it.bearing }
        assertEquals(2, bearings.size)
        assertEquals(0.0, bearings[0], 1e-9, "He faces the man in the east")
        assertEquals(degrees(90.0), bearings[1], 1e-9, "So the other one fires from his right")
    }

    @Test
    fun `Suppress · a pinned man is slow to turn`() {
        /** Ticks a man in the fight needs for half a turn while the rounds go on. */
        fun ticks(strain: Double, kind: FoeKind = FoeKind.BANDOOKCHI): Int {
            val world = field()
            val man = world.man(50.0, 20.0, kind)
            man.heading = PI
            // He may turn, but in here he cannot walk.
            world.pen(man.pos)
            world.soldier.hp = 1e9
            val rules = Rules.BASE.withPressure()
            fun step() {
                Pressure.of(world).strains[man.id] = Strain(strain, since = world.tick)
                rules.step(world, Input(holdFire = true))
            }
            repeat(200) { step() }
            assertTrue(Minds.of(world)[man].state is State.Combat)
            // Now he looks the other way.
            man.heading = 0.0
            for (tick in 1..200) {
                step()
                if (man.heading == PI) return tick
            }
            error("He never turned")
        }
        assertEquals(23, ticks(0.0), "240 degrees a second")
        assertEquals(23, ticks(0.59), "Not pinned yet")
        assertEquals(45, ticks(0.6))
        assertEquals(90, ticks(0.0, FoeKind.MACHINEGUN))
        assertTrue(ticks(1.0, FoeKind.MACHINEGUN) in 179..181, "Rounding may cost him a tick")
    }

    /** A rifleman behind a low rock fights a soldier in the open. From his first shot on he feels this strain. */
    private inner class Pinning(seed: Long, private val strain: Double) {
        val world = field(seed = seed)
        val man = world.man(50.0, 25.0)
        val rules = Rules.BASE.withPressure()
        private var begun = false

        init {
            world.piece(CoverKind.ROCK, 49.0, 25.8, 51.0, 26.8)
            man.heading = PI
            world.soldier.hp = 1e9
            repeat(400) { if (!begun) step() }
        }

        fun step(feels: Double = strain) {
            if (begun) Pressure.of(world).strains[man.id] = Strain(feels, since = world.tick)
            rules.step(world, Input(holdFire = true))
            begun = begun || world.events.any { it is Event.Shot && it.who == man.id }
        }

        fun fires() = world.events.any { it is Event.Shot && it.who == man.id }
    }

    @Test
    fun `Suppress · pinned foe halves accuracy and waits`() {
        /** The share of hits among the other rounds of the first burst of many men. */
        fun hits(strain: Double): Double {
            var shots = 0
            var hits = 0
            for (seed in 1L..1000L) with(Pinning(seed, strain)) {
                repeat(20) {
                    step()
                    shots += world.events.count { it is Event.Shot && it.who == man.id }
                    hits += world.events.count { it is Event.Hit && it.target == world.soldier.id }
                }
            }
            assertTrue(shots > 1000, "He finishes his burst: $shots rounds")
            return hits.toDouble() / shots
        }
        val calm = hits(0.59)
        assertEquals(0.5, hits(0.6) / calm, 0.05, "Half as many hits")

        for (seed in 1L..10L) {
            val pinned = Pinning(seed, 0.6)
            val free = Pinning(seed, 0.59)
            repeat(40) { pinned.step(); free.step() }
            var answers = 0
            repeat(240) {
                pinned.step()
                free.step()
                assertEquals(Stance.CROUCH, pinned.man.stance, "Seed $seed, tick ${pinned.world.tick}: he stays down")
                assertTrue(pinned.world.events.none { it is Event.Shot && it.who == pinned.man.id || it is Tell }, "Seed $seed, tick ${pinned.world.tick}")
                if (free.fires()) answers++
            }
            assertTrue(answers > 0, "Seed $seed: who is not pinned fires on")
            var rises = false
            repeat(150) {
                pinned.step(feels = 0.0)
                rises = rises || pinned.fires()
            }
            assertTrue(rises, "Seed $seed: he fires again when the rounds stop")
        }
    }
}
