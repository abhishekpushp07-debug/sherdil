package app.sherdil.ai.pressure

import app.sherdil.ai.fight.coverSpots
import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.raise
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.fail

/** What a man does about a soldier who stays behind his cover, in cases that once slipped through. */
class SiegeTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** Grenadiers north of the soldier, who has a long row of sandbags in front of him. */
    private fun fight(vararg foes: Vec2, kind: FoeKind = FoeKind.GOLABAAZ) = field().also { world ->
        for (at in foes) world.man(at.x, at.y, kind).heading = PI
        world.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
        world.soldier.hp = 1e9
    }

    private fun World.up(ticks: Int, east: Double = 0.0) = repeat(ticks) { rules.step(this, Input(mx = east, holdFire = true)) }

    /** Ticks of ducking after which somebody began to throw, and who. */
    private fun World.duck(ticks: Int, east: Double = 0.0): List<Pair<Int, Long>> = (0 until ticks).flatMap { now ->
        rules.step(this, Input(mx = east, aad = true, holdFire = true))
        events.filterIsInstance<Tell>().filter { it.act == Act.THROW }.map { now to it.who }
    }

    /** A sleeping man sees nothing, and remembers what he saw. */
    private fun World.sleep(asleep: Boolean) = foes.forEach { Senses.of(this)[it].asleep = asleep }

    @Test
    fun `Flank · he throws at and measures from the place he remembers`() {
        val world = fight(Vec2(38.0, 22.6))
        world.up(60)
        world.sleep(true)
        world.up(14, east = 0.5)
        val real = world.soldier.pos
        assertTrue(distance(real, place) in 0.8..1.9)
        assertTrue(distance(world.foes[0].pos, world.soldier.pos) > 30.0)
        assertEquals(1, world.duck(185).size)
        assertEquals(place, Pressure.of(world).windUp?.target)
    }

    @Test
    fun `Flank · a sound he heard later does not move his aim`() {
        val world = fight(Vec2(50.0, 30.0))
        world.up(60)
        world.duck(100)
        Senses.of(world)[world.foes[0]].heard = Heard(Vec2(51.5, 50.0), world.tick, 14.0, 1.0)
        assertEquals(1, world.duck(85).size)
        assertEquals(place, Pressure.of(world).windUp?.target)
    }

    @Test
    fun `Flank · a dash away ends the count at once`() {
        val world = fight()
        world.duck(100)
        world.up(8)
        assertEquals(108, duckedTicks(world))
        world.soldier.pos = Vec2(53.0, 50.0)
        world.up(1)
        assertEquals(0, duckedTicks(world))
    }

    @Test
    fun `Flank · when the nearest is busy the next man throws`() {
        val world = fight(Vec2(45.0, 28.0), Vec2(55.0, 31.0))
        world.up(60)
        world.duck(178)
        assertTrue(startTell(world, world.foes[1], Act.CALL, 3.0))
        assertEquals(listOf(2 to world.foes[0].id), world.duck(30))
    }

    @Test
    fun `Flank · many quick peeks still count as staying`() {
        val world = fight()
        repeat(10) {
            world.duck(20)
            world.up(12)
        }
        world.duck(1)
        assertEquals(321, duckedTicks(world))
    }

    @Test
    fun `Flank · low cover that hides only a man who ducks is enough`() {
        val world = field()
        fun off(degrees: Double, metres: Double = 10.0) = place + forward(degrees(degrees)) * metres
        // Low cover beside the goal hides only a man who ducks, and that is enough.
        val at = off(120.0, 9.0)
        world.piece(CoverKind.SANDBAG_WALL, at.x - 0.6, at.y - 0.6, at.x + 0.3, at.y + 0.3)
        assertEquals(off(120.0), flankGoal(world, Vec2(60.0, 30.0), place, 0.0))
    }

    @Test
    fun `Flank · equal ways round go to his right`() {
        assertEquals(place + forward(degrees(75.0)) * 10.0, flankGoal(field(), Vec2(50.0, 30.0), place, 0.0))
    }

    @Test
    fun `Flank · the pause runs from the start of the throw even when he drops it`() {
        val world = fight(Vec2(45.0, 30.0), Vec2(55.0, 31.0))
        world.up(60)
        world.duck(185)
        val hit = Rules.BASE.with(Stage.FIRE) { applyHit(it, Hit(Pressure.of(it).windUp!!.by, 1.0, Cause.BULLET, place, by = 0)) }.withPressure()
        hit.step(world, Input(aad = true, holdFire = true))
        assertEquals(1, Pressure.of(world).grenades.size)
        assertEquals(listOf(234), world.duck(300).map { it.first })
    }

    @Test
    fun `Flank · only a building before the place he remembers stops him`() {
        val world = fight(Vec2(50.0, 30.0))
        world.up(60)
        world.sleep(true)
        world.up(14, east = 0.5)
        assertTrue(world.soldier.pos.x in 50.8..51.9)
        world.piece(CoverKind.HUT_WALL, 50.4, 44.8, 52.0, 45.2)
        assertEquals(1, world.duck(185).size)
    }

    @Test
    fun `Flank · he throws where he lost the soldier, whether he is still there or not`() {
        fun throws(leaves: Boolean): Pair<List<Pair<Int, Long>>, Vec2?> {
            val world = fight(Vec2(50.0, 30.0))
            world.up(60)
            world.duck(20)
            if (leaves) world.soldier.pos = Vec2(80.0, 50.0)
            return world.duck(170) to Pressure.of(world).windUp?.target
        }
        assertEquals(listOf(160 to 2L) to place, throws(leaves = false))
        assertEquals(throws(leaves = false), throws(leaves = true), "Nobody saw him go")
    }

    @Test
    fun `Flank · six seconds run from the last tick in which he saw the soldier`() {
        fun throwsAfter(unseen: Int) = fight(Vec2(50.0, 30.0)).run {
            up(60)
            sleep(true)
            up(unseen)
            duck(200).single().first
        }
        assertEquals(listOf(180, 150, 80), listOf(0, 30, 100).map(::throwsAfter))

        // The soldier looks over the wall for a moment, and the man sees it.
        val peeks = fight(Vec2(50.0, 30.0))
        peeks.up(60)
        peeks.duck(100)
        peeks.up(12)
        // It takes him a few ticks to get down again.
        peeks.duck(10)
        val seen = checkNotNull(Senses.of(peeks)[peeks.foes[0]].lastSeenTick)
        assertTrue(seen > 160)
        val start = peeks.tick
        assertEquals(seen + 181, start + peeks.duck(200).single().first)
    }

    private fun hitting(who: Long) = Rules.BASE.with(Stage.FIRE) { applyHit(it, Hit(who, 1.0, Cause.BULLET, place, by = 0)) }.withPressure()

    private val ducked = Input(aad = true, holdFire = true)

    /** What happens while he stays ducked. */
    private fun World.stay(ticks: Int): List<Event> = (1..ticks).flatMap {
        rules.step(this, ducked)
        events.toList()
    }

    /** Stays until this happens, and does something after every tick before it. */
    private fun World.stayUntil(happens: (Event) -> Boolean, each: () -> Unit) {
        repeat(300) { if (stay(1).any(happens)) return else each() }
        fail("It never happened")
    }

    private fun World.windUp() {
        up(60)
        stay(190)
        assertNotNull(Pressure.of(this).windUp)
    }

    /** A rifleman with one grenade and nobody else. What he carries depends on his id. */
    private fun rifleman(): World = (0..40).firstNotNullOf { extra ->
        fight().also { world ->
            repeat(extra) { world.newGun(Weapon.PISTOL) }
            world.man(50.0, 25.0).heading = PI
        }.takeIf { grenadesLeft(it, it.foes[0]) == 1 }
    }

    @Test
    fun `Flank · his only grenade is gone, thrown or dropped`() {
        for (dropped in listOf(false, true)) {
            val world = rifleman()
            world.windUp()
            if (dropped) hitting(world.foes[0].id).step(world, ducked)
            world.stay(60)
            assertEquals(0, grenadesLeft(world, world.foes[0]))
            assertNull(Pressure.of(world).windUp)
            assertEquals(emptyList(), world.duck(400), "He has nothing left to throw")
        }
    }

    @Test
    fun `Flank · every other way out ends the wind up at once and keeps the grenade`() {
        val ways = mapOf<String, World.() -> Unit>(
            "gives up" to { foes[0].surrendered = true },
            "runs away" to { mindOf(this, foes[0]).out = true },
            "far" to { Senses.of(this)[foes[0]].far = true },
            "gone" to { foes.clear() },
        )
        for ((name, way) in ways) {
            val world = fight(Vec2(50.0, 25.0))
            world.windUp()
            val foe = world.foes[0]
            world.way()
            val events = world.stay(2)
            assertNull(Pressure.of(world).windUp, name)
            assertTrue(events.none { it is Danger }, name)
            hitting(foe.id).step(world, ducked)
            assertTrue(world.events.none { it is Danger }, "$name: a later hit drops nothing")
            assertEquals(3, grenadesLeft(world, foe), name)
            Senses.of(world)[foe].far = false
            assertTrue(world.stay(60).none { it == Acted(foe.id, Act.THROW) }, "$name: his warning is over as well")
        }
    }

    @Test
    fun `Flank · another man's act does not let go of this man's grenade`() {
        val world = fight(Vec2(50.0, 30.0), Vec2(60.0, 25.0))
        // The other man sees nobody, so no warning of his own is in the way.
        Senses.of(world)[world.foes[1]].asleep = true
        world.windUp()
        assertTrue(startTell(world, world.foes[1], Act.THROW, 0.1))
        assertTrue(world.stay(10).none { it is Danger })
        assertTrue(world.stay(30).any { it is Danger })
    }

    @Test
    fun `Flank · a man who drops his last grenade does not wait beside it`() {
        for (x in listOf(42.0, 46.0, 50.0, 54.0)) for (delay in listOf(5, 20, 40)) {
            val world = fight(Vec2(x, 30.0))
            val man = world.foes[0]
            Pressure.of(world).used[man.id] = 2
            world.up(60)
            world.stayUntil({ it is Tell && it.act == Act.THROW }) {}
            world.stay(delay)
            hitting(man.id).step(world, ducked)
            assertEquals(1, Pressure.of(world).grenades.size)
            assertEquals(1, world.stay(150).count { it is Exploded })
            assertTrue(man.hp > 0, "From $x, hit after $delay ticks: his own grenade kills him")
        }
    }

    @Test
    fun `Flank · a dropped grenade is his, lies still at his feet and burns from the hit`() {
        val world = fight(Vec2(50.0, 25.0))
        world.windUp()
        val man = world.foes[0]
        val now = world.tick
        val feet = man.pos
        hitting(man.id).step(world, ducked)
        assertEquals(listOf(Grenade(man.id, feet, feet, now)), Pressure.of(world).grenades)
        assertEquals(listOf(Danger(man.id, feet, 6.0, now)), world.events.filterIsInstance<Danger>())
        val after = world.stay(150)
        assertEquals(1, after.count { it is Exploded })
        assertTrue(after.none { it is Acted && it.act == Act.THROW }, "He does not act a throw with an empty hand")
    }

    @Test
    fun `Flank · a man who only suspects something does not throw`() {
        val world = fight(Vec2(50.0, 25.0))
        world.up(8)
        val sense = Senses.of(world)[world.foes[0]]
        assertNotNull(sense.lastSeen)
        world.duck(170)
        sense.aware = 45.0
        sense.heard = Heard(Vec2(50.0, 40.0), world.tick, 14.0, 0.0)
        assertEquals(emptyList(), world.duck(30))
        assertTrue(Minds.of(world)[world.foes[0]].state is State.Suspicious)
    }

    @Test
    fun `Flank · a noise elsewhere does not make him sure of the soldier he glimpsed`() {
        val world = fight(Vec2(50.0, 25.0))
        world.up(12)
        val sense = Senses.of(world)[world.foes[0]]
        assertNotNull(sense.lastSeen)
        world.duck(1)
        sense.heard = Heard(Vec2(80.0, 25.0), world.tick, 150.0, 0.0)
        raise(world, world.foes[0], Notice.ALERT, Vec2(80.0, 25.0))
        assertEquals(emptyList(), world.duck(300))
        assertTrue(Minds.of(world)[world.foes[0]].state is State.Alert)
    }

    @Test
    fun `Flank · an alarmed man with a grenade waits for his throw, and all others search`() {
        /** How far he walks before six seconds are over, and what he had in mind. */
        fun walks(kind: FoeKind = FoeKind.GOLABAAZ, used: Int = 0, hold: Boolean = false): Double {
            val world = fight(Vec2(50.0, 25.0), kind = kind)
            val man = world.foes[0]
            world.up(30)
            raise(world, man, Notice.ALERT, world.soldier.pos)
            Pressure.of(world).used[man.id] = used
            Pressure.of(world).hold = hold
            world.duck(170)
            assertTrue(Minds.of(world)[man].state is State.Alert, "${Minds.of(world)[man].state}")
            return distance(man.pos, Vec2(50.0, 25.0))
        }
        assertTrue(walks() < 0.2)
        assertTrue(walks(FoeKind.BANDOOKCHI) > 2.0, "He has no grenade")
        assertTrue(walks(used = 3) > 2.0, "He has none left")
        assertTrue(walks(hold = true) > 2.0, "He may not throw")
    }

    @Test
    fun `Flank · he stops on his way to cover to throw, and walks on afterwards`() {
        val world = fight(Vec2(50.0, 30.0))
        val man = world.foes[0]
        // It is his last one, so afterwards he has nothing to wait for.
        Pressure.of(world).used[man.id] = 2
        world.piece(CoverKind.ROCK, 49.0, 31.0, 51.0, 32.0)
        world.piece(CoverKind.ROCK, 60.0, 30.0, 62.0, 31.0)
        world.up(60)
        world.duck(170)
        fighterOf(world, man).spot = coverSpots(world, man, place).first { it.at.x > 59.0 }
        var before = man.pos
        world.stayUntil({ it is Tell && it.act == Act.THROW }) { before = man.pos }
        val at = man.pos
        assertNotEquals(before, at, "He was on his way")
        world.stayUntil({ it is Danger }) { assertEquals(at, man.pos) }
        assertEquals(at, man.pos)
        world.stay(200)
        assertNotEquals(at, man.pos)
    }

    @Test
    fun `Flank · with his arm back he stands still, even when the soldier has left his place`() {
        val world = fight(Vec2(50.0, 25.0))
        world.windUp()
        val start = world.foes[0].pos
        world.soldier.pos = Vec2(56.0, 50.0)
        val ticks = (1..60).takeWhile { world.stay(1).none { event -> event is Danger } }.size
        assertTrue(ticks in 10..40)
        assertEquals(start, world.foes[0].pos)
    }
}
