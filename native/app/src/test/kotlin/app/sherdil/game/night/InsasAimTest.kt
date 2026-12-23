package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class InsasAimTest {
    private val rifle = Weapon.INSAS

    @Test fun `Insas · hit chance by distance`() {
        // The range model can describe a shot outside the 80 m automatic sight gate.
        for ((metres, expected) in listOf(45.0 to .851, 77.5 to .574425, 110.0 to .29785)) {
            val lane = InsasLane(metres)
            lane.man.stance = Stance.CROUCH
            fun chance() = hitChance(lane.world, lane.man, lane.foe, rifle, lane.gun.bloom)
            assertEquals(expected, chance(), 1e-8)
            lane.gun.bloom = .25
            assertEquals(expected * .75, chance(), 1e-8)
            lane.gun.bloom = .0
            lane.world.addCover(CoverKind.BRICK_WALL, Shape.Box(98.0, 135.0, 4.0, .4))
            assertEquals(.0, chance(), .0)
        }
    }

    @Test fun `Insas · handling`() {
        assertEquals(.35, rifle.settle, .0)
        assertEquals(.40, rifle.fireAt, .0)
        assertEquals(.70, rifle.moving, .0)
        // Both targets are in sight and in the same stance. Walking moves
        // their shot chances to opposite sides of the 40 percent gate.
        for (metres in listOf(66.0, 70.0)) {
            val lane = InsasLane(metres)
            val walk = Input(mx = .3)
            repeat(10) {
                assertTrue(lane.step(walk).none { it is Event.Shot })
                assertEquals(lane.foe.id, lane.man.aim.target)
                assertFalse(lane.man.ready)
            }
            val fired = lane.step(walk).filterIsInstance<Event.Shot>()
            assertTrue(lane.man.ready)
            assertEquals(Gait.WALK, lane.man.gait)
            val still = hitChance(lane.world, lane.man, lane.foe, rifle, gait = Gait.STILL)
            val moving = hitChance(lane.world, lane.man, lane.foe, rifle)
            assertEquals(.70 * still, moving, 1e-8)
            if (metres == 66.0) {
                assertTrue(moving in .40.. .42)
                assertEquals(lane.foe.id, fired.single().target)
            } else {
                assertTrue(moving in .38.. .39)
                assertTrue(fired.isEmpty())
                assertEquals(20, lane.gun.rounds)
                assertEquals(lane.foe.id, lane.step().filterIsInstance<Event.Shot>().single().target)
            }
        }
    }

    @Test fun crossingTheIronSightBoundaryStopsFireEvenWhenTapped() {
        val lane = InsasLane(80.01)
        assertEquals(Sight.IRON, rifle.sight)
        assertEquals(80.0, rifle.sight.limit, .0)
        repeat(30) {
            assertTrue(lane.step().none { it is Event.Shot })
            assertTrue(lane.foe.id in lane.world.visible)
            assertNull(lane.man.aim.target)
        }
        assertTrue(hitChance(lane.world, lane.man, lane.foe, rifle) > rifle.fireAt)
        lane.foe.pos = Vec2(100.0, 70.0)
        repeat(10) { assertTrue(lane.step().none { it is Event.Shot }) }
        assertEquals(lane.foe.id, lane.man.aim.target)
        assertEquals(lane.foe.id, lane.step().filterIsInstance<Event.Shot>().single().target)
        lane.foe.pos = Vec2(100.0, 69.99)
        repeat(30) {
            assertTrue(lane.step(Input(tap = if (it == 0) lane.foe.id else null)).none { it is Event.Shot })
            assertTrue(lane.foe.id in lane.world.visible)
            assertNull(bestTarget(lane.world))
        }
        assertEquals(19, lane.gun.rounds)
    }
}
