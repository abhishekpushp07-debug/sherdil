package app.sherdil.save

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** A move that was half done when he saved goes on from there. The rules have no stairs yet, so the ground itself has steps. */
class MovementTest {
    /** Stairs to the north, with a wooden step every 30 cm. */
    private object Stairs : Terrain {
        override fun height(at: Vec2) = floor((110.0 - at.y) / 0.3) * 0.17
        override fun surface(at: Vec2) = if (at.y < 109.0) Surface.WOOD else Surface.SNOW
    }

    private val onStairs = Records(RULES, { Place(range().copy(cover = emptyList()), Stairs) })

    private fun stairs() = range().copy(cover = emptyList()).world(seed = 7).let {
        World(it.seed, it.size, it.soldier, it.nextId, it.foes, scenarioId = it.scenarioId, terrain = Stairs)
    }

    /** Plays both side by side and compares them after every tick. */
    private fun assertPlayOnAlike(live: World, loaded: World, ticks: Int, input: Input) = repeat(ticks) {
        Rules.BASE.step(live, input)
        Rules.BASE.step(loaded, input)
        assertEquals(live.events, loaded.events)
        assertSameWorld(live, loaded)
    }

    @Test
    fun `Movement · half way up the stairs he stands on the same step and puts his foot down in the same place`() {
        val live = stairs()
        repeat(20) { Rules.BASE.step(live, Input(my = -1.0, holdFire = true)) }
        Rules.BASE.step(live, Input(my = -1.0, stance = Stance.CROUCH, holdFire = true))
        val loaded = onStairs.opened(onStairs.save(live)).world

        assertEquals(StanceChange(Stance.CROUCH, 7), loaded.soldier.change)
        assertTrue(loaded.soldier.stride > 0.1, "He should be in the middle of a stride")
        assertEquals(9 * 0.17, loaded.terrain.height(loaded.soldier.pos))
        assertEquals(Surface.WOOD, loaded.terrain.surface(loaded.soldier.pos))

        assertPlayOnAlike(live, loaded, ticks = 60, Input(my = -1.0, holdFire = true))
        assertEquals(Stance.CROUCH, loaded.soldier.stance)
        assertTrue(loaded.terrain.height(loaded.soldier.pos) > 15 * 0.17)
    }

    @Test
    fun `Movement · an exhausted man rests as long after loading as he would have without`() {
        val live = stairs()
        repeat(300) { if (live.soldier.lockTicks == 0) Rules.BASE.step(live, Input(my = -1.0, sprint = true, holdFire = true)) }
        assertNotEquals(0, live.soldier.lockTicks)
        assertPlayOnAlike(live, onStairs.opened(onStairs.save(live)).world, ticks = 60, Input(my = -1.0, sprint = true, holdFire = true))
    }
}
