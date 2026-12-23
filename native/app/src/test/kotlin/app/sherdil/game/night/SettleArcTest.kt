package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class SettleArcTest {
    private val world = Scenario(
        "settle", Size(100.0, 100.0), Vec2(50.0, 60.0),
        foes = listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(50.0, 41.0))),
    ).world(7L)
    private val arc = SettleArc()

    @Test fun `Hud · settle arc closes before firing`() {
        val gun = requireNotNull(world.soldier.gun)
        assertEquals(Weapon.INSAS, gun.weapon)
        val before = gun.rounds
        for (tick in 1..11) {
            Rules.BASE.step(world, Input())
            val fingerprint = world.fingerprint()
            repeat(3) { arc.read(world, autoFire = true) }
            assertEquals(fingerprint, world.fingerprint())
            assertFalse(arc.held)
            if (tick < 11) {
                assertEquals(before, gun.rounds)
                assertEquals(tick / 11f, arc.progress, 1e-6f)
            } else {
                assertTrue(world.events.any { it is Event.Shot && it.who == world.soldier.id })
                assertEquals(before - 1, gun.rounds)
                assertEquals(0f, arc.progress, 0f)
            }
        }
    }

    @Test fun aPendingHoldAndTheResolvedHoldBothReplaceTheArcWithABar() {
        Rules.BASE.step(world, Input())
        arc.read(world, autoFire = false)
        assertTrue(arc.held)
        assertEquals(0f, arc.progress, 0f)
        Rules.BASE.step(world, Input(holdFire = true))
        arc.read(world, autoFire = true)
        assertTrue(arc.held)
        assertEquals(0f, arc.progress, 0f)
        Rules.BASE.step(world, Input())
        arc.read(world, autoFire = true)
        assertFalse(arc.held)
        assertEquals(3f / 11, arc.progress, 1e-6f)
    }

    @Test fun changingWeaponsNeverCarriesOverThePreviousGunsArc() {
        repeat(4) { Rules.BASE.step(world, Input()) }
        arc.read(world, autoFire = true)
        assertEquals(4f / 11, arc.progress, 1e-6f)
        world.soldier.hand = Slot.SIDE
        arc.read(world, autoFire = true)
        assertEquals(0f, arc.progress, 0f)
        Rules.BASE.step(world, Input())
        arc.read(world, autoFire = true)
        assertEquals(1f / 6, arc.progress, 1e-6f)
        world.soldier.aim.target = null
        arc.read(world, autoFire = true)
        assertEquals(0f, arc.progress, 0f)
    }
}
