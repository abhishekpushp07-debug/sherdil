package app.sherdil.ai.pressure

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Pilot
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.guard
import app.sherdil.rules.idle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CarefulTest {
    private val rules = Rules.BASE.withPressure()

    private fun World.play(pilot: Pilot, ticks: Int) = repeat(ticks) { rules.step(this, pilot(this)) }

    /** Grenades drop here. The careful player must be out after two seconds and unhurt at the end. */
    private fun escapes(why: String, landings: List<Vec2>, world: World = field()) {
        val pilot = careful(idle)
        for (at in landings) dropGrenade(world, by = 9, at)
        world.play(pilot, 60)
        for (at in landings) assertTrue(distance(world.soldier.pos, at) > 6.0, "$why: he is at ${world.soldier.pos} after two seconds")
        world.play(pilot, 60)
        assertEquals(100.0, world.soldier.hp, why)
    }

    @Test
    fun `Flank · the bot leaves the circle`() {
        val here = Vec2(50.0, 50.0)
        for (at in listOf(Vec2(51.0, 50.0), Vec2(50.0, 53.0), Vec2(46.0, 46.0), here)) escapes("Lands at $at", listOf(at))
        val two = listOf(Vec2(50.0, 53.0), Vec2(50.0, 44.0))
        escapes("Two circles", two)
        escapes("Two circles in the other order", two.reversed())
        escapes("A wall behind him", listOf(Vec2(50.0, 48.0)), field().also { it.piece(CoverKind.BRICK_WALL, 40.0, 51.0, 60.0, 51.5) })
        escapes("In a corner of the map", listOf(Vec2(3.0, 3.0)), field(Vec2(1.0, 1.0)))
        escapes("Out of breath", listOf(here), field().also { it.soldier.stamina = 0.0 })

        val idler = field()
        dropGrenade(idler, by = 9, Vec2(51.0, 50.0))
        idler.play(idle, 120)
        assertEquals(37.5, idler.soldier.hp, 1e-9, "The second difficulty halves a blast of 125")
    }

    @Test
    fun `Flank · the bot finds a way out between four walls`() {
        val here = Vec2(50.0, 50.0)
        val world = field(here)
        for (side in listOf(-1.6, 1.0)) {
            world.piece(CoverKind.BRICK_WALL, here.x + side, 49.6, here.x + side + 0.6, 50.4)
            world.piece(CoverKind.BRICK_WALL, 49.6, here.y + side, 50.4, here.y + side + 0.6)
        }
        dropGrenade(world, by = 9, here)
        world.play(careful(idle), 120)
        assertEquals(100.0, world.soldier.hp)
    }

    @Test
    fun `Flank · the bot finds the door of a hut`() {
        val rng = Rng(3)
        repeat(60) {
            // Six metres each way, with a door of two metres in the south.
            val world = field(Vec2(rng.between(47.6, 52.4), rng.between(47.6, 52.4)))
            world.piece(CoverKind.BRICK_WALL, 46.8, 46.8, 53.2, 47.0)
            world.piece(CoverKind.BRICK_WALL, 46.8, 47.0, 47.0, 53.2)
            world.piece(CoverKind.BRICK_WALL, 53.0, 47.0, 53.2, 53.2)
            world.piece(CoverKind.BRICK_WALL, 47.0, 53.0, 49.0, 53.2)
            world.piece(CoverKind.BRICK_WALL, 51.0, 53.0, 53.0, 53.2)
            val from = world.soldier.pos
            val at = Vec2(rng.between(47.5, 52.5), rng.between(47.5, 52.5))
            dropGrenade(world, by = 9, at)
            world.play(careful(idle), 120)
            assertEquals(100.0, world.soldier.hp, "From $from, with a grenade at $at, he ends at ${world.soldier.pos}")
        }
    }

    @Test
    fun `Flank · the bot does what the other one asks when the danger is over`() {
        val pilot = careful { Input(mx = 1.0) }
        val world = field()
        world.play(pilot, 30)
        assertTrue(world.soldier.pos.x > 53.0)
        val circle = Vec2(world.soldier.pos.x + 9, 50.0)
        dropGrenade(world, by = 9, circle)
        repeat(106) {
            world.play(pilot, 1)
            assertTrue(distance(world.soldier.pos, circle) > 6.0, "He does not walk into a circle")
        }
        assertEquals(100.0, world.soldier.hp)
        world.play(pilot, 120)
        assertTrue(world.soldier.pos.x > circle.x, "And he walks on after the burst")
    }

    @Test
    fun `Flank · the bot stays ducked while pinned, but not in a circle`() {
        val pilot = careful { Input(aad = it.tick < 10) }
        fun pinnedWorld() = field().also {
            it.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
            it.play(pilot, 10)
            Pressure.of(it).strains[it.soldier.id] = Strain(1.0, since = 10)
        }
        val world = pinnedWorld()
        world.play(pilot, 25)
        assertEquals(Guard.DUCKED, world.soldier.guard, "He is pinned for 24 ticks")
        world.play(pilot, 10)
        assertEquals(Guard.PEEKING, world.soldier.guard, "Then he comes up")

        escapes("Pinned", listOf(Vec2(50.0, 51.0)), pinnedWorld())
        val prone = field().also { it.soldier.stance = Stance.PRONE }
        escapes("Lying down", listOf(Vec2(50.0, 53.0)), prone)
    }
}
