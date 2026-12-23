package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** What a man does about a soldier who stays behind his cover, in cases that once slipped through. */
class SiegeTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** Grenadiers north of the soldier, who has a long row of sandbags in front of him. */
    private fun fight(vararg foes: Vec2) = field().also { world ->
        for (at in foes) world.man(at.x, at.y, FoeKind.GOLABAAZ).heading = PI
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
        world.duck(179)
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
        assertEquals(listOf(235), world.duck(300).map { it.first })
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
    fun `Flank · he does not know that the soldier came back`() {
        val world = fight(Vec2(50.0, 30.0))
        world.pen(world.foes[0].pos)
        world.up(60)
        world.duck(1)
        world.sleep(true)
        world.up(100, east = 1.0)
        world.up(100, east = -1.0)
        assertTrue(distance(world.soldier.pos, place) < 1.0, "He is back at the old place")
        assertEquals(emptyList(), world.duck(300), "Nobody saw him go or come")
        world.sleep(false)
        world.up(20)
        assertNotNull(Pressure.of(world).lastThrow, "One look is enough, for he has been there long enough")
    }

    @Test
    fun `Flank · he saw the soldier at most a second before he ducked`() {
        fun throwsAfter(unseen: Int) = fight(Vec2(50.0, 30.0)).run {
            up(60)
            sleep(true)
            up(unseen)
            duck(200).size
        }
        assertEquals(listOf(1, 0), listOf(29, 30).map(::throwsAfter))
    }
}
