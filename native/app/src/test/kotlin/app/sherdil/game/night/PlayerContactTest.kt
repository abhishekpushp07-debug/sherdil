package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class PlayerContactTest {
    private val north = Input(my = -1.0, holdFire = true)
    private fun yard() = Scenario("contact", Size(40.0, 40.0), Vec2(18.0, 18.0),
        foes = listOf(ScenarioFoe(24L, FoeKind.PEHREDAR, Vec2(18.0, 15.0)))).world(7L)

    @Test fun aHeldStickStopsAtALiveSentryWithoutMakingPhantomSteps() {
        val world = yard()
        val man = world.soldier
        val guard = world.foes.single()
        val rules = Rules.BASE.withPatrolClearance()
        repeat(30) { rules.step(world, north) }
        assertEquals(Vec2(18.0, 15.0), guard.pos)
        assertTrue("Reached ${man.pos}", man.pos.y in 15.7..16.1)
        val pos = man.pos
        val stride = man.stride
        repeat(30) {
            rules.step(world, north)
            assertEquals(pos, man.pos)
            assertEquals(stride, man.stride, 1e-8)
            assertEquals(.0, man.velocity.length, 1e-8)
            assertEquals(Gait.STILL, man.gait)
            assertTrue(man.bumped)
            assertFalse(world.events.any { it is Event.Step })
        }
        repeat(12) { rules.step(world, Input(mx = 1.0, holdFire = true)) }
        repeat(24) { rules.step(world, north) }
        assertTrue("Cannot go round sentry", man.pos.y < guard.pos.y - 1.0)
    }

    @Test fun aFallenGuardOrSomeoneOnTheRoofCannotBlockTheFloor() {
        for (dead in listOf(false, true)) {
            val world = yard()
            if (dead) world.foes.single().hp = .0 else world.foes.single().raised = 3.0
            val rules = Rules.BASE.withPatrolClearance()
            repeat(32) { rules.step(world, north) }
            assertTrue(world.soldier.pos.y < 14.0)
        }
    }

    @Test fun alreadyCrowdedStartsCanMoveApartWithoutAPop() {
        val world = yard()
        val guard = world.foes.single()
        guard.pos = Vec2(18.0, 17.5)
        val rules = Rules.BASE.withPatrolClearance()
        rules.step(world, north)
        assertEquals(Vec2(18.0, 18.0), world.soldier.pos)
        rules.step(world, north.copy(my = 1.0))
        assertEquals(Player.RUN * DT, world.soldier.pos.y - 18.0, 1e-7)
    }
}
