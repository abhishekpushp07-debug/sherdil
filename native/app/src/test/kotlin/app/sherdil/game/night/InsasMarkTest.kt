package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class InsasMarkTest {
    private class Burst {
        val lane = InsasLane()
        val world = lane.world
        val original = lane.foe
        val effects = NightBursts()
        val shots = mutableListOf<Event.Shot>()

        fun step(tap: Long? = null) {
            shots += lane.step(Input(tap = tap)).filterIsInstance<Event.Shot>()
            effects.observe(world)
        }

        fun fireTwo() {
            step(original.id)
            repeat(10) { step() }
            assertEquals(1, shots.size)
            assertNotNull(world.reticleFor(original))
            original.pos = Vec2(101.0, 140.0)
            repeat(2) { step() }
            assertEquals(2, shots.size)
            assertEquals(2, lane.gun.burstShots)
        }

        fun tracers() = effects.effects.filter { it.kind == BurstKind.TRACER }.map { it.to }
    }

    @Test fun replacingTheMarkCutsTheBurstAndPreservesEachRecordedEndpoint() {
        val burst = Burst()
        val replacement = checkNotNull(burst.world.foe(
            burst.world.addFoe(FoeKind.BANDOOKCHI, Vec2(104.0, 140.0)),
        ))
        burst.fireTwo()
        assertEquals(burst.original.id, burst.lane.man.aim.tapped)
        val firstTracers = burst.tracers()
        assertEquals(2, firstTracers.size)
        assertNotEquals(firstTracers[0], firstTracers[1])

        burst.step(replacement.id)
        assertTrue(burst.original.id in burst.world.visible)
        assertNull(burst.world.reticleFor(burst.original))
        assertNotNull(burst.world.reticleFor(replacement))
        assertEquals(0, burst.lane.gun.burstShots)
        assertEquals(firstTracers, burst.tracers())
        assertEquals(2, burst.shots.size)

        repeat(9) { burst.step() }
        assertEquals(2, burst.shots.size)
        burst.step()
        assertEquals(List(3) { Weapon.INSAS }, burst.shots.map { it.weapon })
        assertEquals(listOf(burst.original.id, burst.original.id, replacement.id), burst.shots.map { it.target })
        assertEquals(listOf(Vec2(100.0, 140.0), Vec2(101.0, 140.0), replacement.pos), burst.shots.map { it.to })
    }

    @Test fun tappingAnAbsentTargetKeepsTheMarkAndTheThirdRound() {
        val burst = Burst()
        burst.fireTwo()
        burst.original.pos = Vec2(102.0, 140.0)
        burst.step(Long.MAX_VALUE)
        assertEquals(burst.original.id, burst.lane.man.aim.tapped)
        assertNotNull(burst.world.reticleFor(burst.original))
        assertEquals(2, burst.shots.size)
        repeat(2) { burst.step() }
        assertEquals(List(3) { burst.original.id }, burst.shots.map { it.target })
        assertEquals(listOf(Vec2(100.0, 140.0), Vec2(101.0, 140.0), Vec2(102.0, 140.0)),
            burst.shots.map { it.to })
    }
}
