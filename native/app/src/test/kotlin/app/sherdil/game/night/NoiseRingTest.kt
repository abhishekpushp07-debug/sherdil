package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class NoiseRingTest {
    private fun field(surface: Surface = Surface.GROUND) = Scenario(
        "steps", Size(100.0, 100.0), Vec2(50.0, 50.0),
        zones = listOf(Zone(Shape.Circle(50.0, 50.0, 12.0), surface, 0.0)),
    ).world(7L)

    @Test fun `Hud · noise ring matches current noise`() {
        fun walk(push: Double, radius: Double, stance: Stance = Stance.STAND, surface: Surface = Surface.GROUND) {
            val world = field(surface)
            world.soldier.stance = stance
            val ring = NoiseRing()
            repeat(TICKS_PER_SECOND) {
                Rules.BASE.step(world, Input(mx = push))
                ring.observe(world)
                val step = world.events.filterIsInstance<Event.Step>().singleOrNull()
                if (step != null) {
                    assertTrue("Standing still must be silent", radius > 0.0)
                    assertEquals(radius, step.radius, 1e-10)
                    assertEquals(step.at, ring.centre)
                    assertEquals(radius, ring.radius, 1e-10)
                    assertEquals(1f, ring.opacity, 0f)
                    return
                }
                assertNull(ring.centre)
            }
            assertEquals("Expected a footstep", 0.0, radius, 0.0)
        }
        walk(0.0, 0.0)
        walk(.4, 6.0)
        walk(.9, 14.0)
        walk(.4, 1.0, Stance.PRONE)
        walk(.4, 7.2, surface = Surface.SNOW)
    }

    @Test fun onlyTheLoudestPlayerSoundWinsEvenWithASuppressorAndIncomingFire() {
        val world = field()
        val man = world.soldier
        world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, 38.0))
        val foe = world.foes.single()
        val pistol = requireNotNull(man[Slot.SIDE])
        val rules = Rules.BASE.with(Stage.FIRE) {
            shootAt(it, man, pistol.weapon, foe, 0.0, pistol)
            shootAt(it, foe, Weapon.AK, man, 0.0)
            it.events += Event.Step(man.id, Vec2(49.0, 50.0), Surface.GROUND, 1.0)
        }
        val ring = NoiseRing()
        for (suppressed in listOf(false, true)) {
            if (suppressed) pistol.attachments = listOf(SUPPRESSOR)
            rules.step(world, Input(holdFire = true))
            val before = world.fingerprint()
            ring.observe(world)
            assertEquals(before, world.fingerprint())
            assertEquals(man.pos, ring.centre)
            assertEquals(Weapon.PISTOL.noise / (if (suppressed) 4 else 1), ring.radius, 1e-12)
        }
    }

    @Test fun aGroundedSoundFadesInOneSimulationSecondIncludingTicksWithoutDraws() {
        val world = field()
        val ring = NoiseRing()
        val at = Vec2(51.0, 52.0)
        Rules.EMPTY.step(world, Input())
        world.events += Event.Noise(world.soldier.id, at, 25.0, raised = 3.0)
        ring.observe(world)
        world.soldier.pos = Vec2(46.0, 46.0)
        repeat(TICKS_PER_SECOND / 2) { Rules.EMPTY.step(world, Input()) }
        world.events += Event.Noise(99L, world.soldier.pos, 150.0)
        repeat(5) { ring.observe(world) }
        assertEquals(at, ring.centre)
        assertEquals(3.0, ring.raised, 0.0)
        assertEquals(25.0, ring.radius, 0.0)
        assertEquals(.5f, ring.opacity, 1e-6f)
        repeat(TICKS_PER_SECOND / 2 - 1) { Rules.EMPTY.step(world, Input()) }
        ring.observe(world)
        assertTrue(ring.opacity > 0f)
        Rules.EMPTY.step(world, Input())
        ring.observe(world)
        assertNull(ring.centre)
        assertEquals(0f, ring.opacity, 0f)
    }

    @Test fun retryAtTheSameTickAndAnEnemyStepCannotReanimateAPlayersNoise() {
        val ring = NoiseRing()
        val world = field()
        Rules.EMPTY.step(world, Input())
        world.events += Event.Noise(world.soldier.id, world.soldier.pos, 4.0)
        ring.observe(world)
        assertNotNull(ring.centre)
        val restart = field()
        Rules.EMPTY.step(restart, Input())
        restart.events += Event.Step(99L, world.soldier.pos, Surface.GROUND, 20.0)
        ring.observe(restart)
        assertNull(ring.centre)
        assertEquals(0.0, ring.radius, 0.0)
    }
}
