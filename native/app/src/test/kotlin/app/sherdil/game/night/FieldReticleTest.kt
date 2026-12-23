package app.sherdil.game.night

import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldReticleTest {
    private fun lane() = Scenario(
        "reticle", Size(100.0, 100.0), Vec2(50.0, 60.0),
        foes = listOf(ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(50.0, 41.0))),
    ).world(7L)

    @Test fun `Hud · reticle size follows hit chance band`() {
        for ((chance, radius) in listOf(
            .1 to 44f, .24999 to 44f, .25 to 34f, .3 to 34f, .49999 to 34f,
            .5 to 26f, .6 to 26f, .74999 to 26f, .75 to 18f, .8 to 18f,
        )) {
            assertEquals("Chance $chance", radius, reticleFor(chance).radius, 0f)
        }
    }

    @Test fun theSightReflectsTheTargetsExposureAndTheGunsCurrentBloom() {
        val world = lane()
        val man = world.soldier
        val foe = world.foes.single()
        assertNull(world.reticleFor(foe))
        Rules.BASE.step(world, Input(holdFire = true))
        assertEquals(foe.id, man.aim.target)
        fun expect(radius: Float) {
            val before = world.fingerprint()
            val sight = requireNotNull(world.reticleFor(foe))
            assertEquals(radius, sight.radius, 0f)
            assertNotEquals(FieldReticle.BLOCKED, sight)
            assertEquals(before, world.fingerprint())
        }
        expect(26f)
        man.stance = Stance.CROUCH
        expect(18f)
        foe.posture = Posture.PEEK
        expect(34f)
        requireNotNull(man.gun).bloom = .5
        expect(44f)
    }

    @Test fun aSuppressedPistolHasLessReachAtNineteenMetres() {
        val world = lane()
        world.soldier.hand = Slot.SIDE
        Rules.BASE.step(world, Input(holdFire = true))
        val foe = world.foes.single()
        val pistol = requireNotNull(world.soldier.gun)
        assertEquals(26f, requireNotNull(world.reticleFor(foe)).radius, 0f)
        pistol.attachments = listOf(SUPPRESSOR)
        assertEquals(34f, requireNotNull(world.reticleFor(foe)).radius, 0f)
        world.soldier.hand = Slot.KHUKRI
        assertNull(world.reticleFor(foe))
    }

    @Test fun aVisibleShieldCrossesTheRingAndAHiddenTapNeverRevealsTheMan() {
        val world = lane()
        val foe = world.foes.single()
        Rules.BASE.step(world, Input(holdFire = true, tap = foe.id))
        foe.heading = Math.PI
        foe.posture = Posture.SHIELD
        assertTrue(foe.id in world.visible)
        assertEquals(FieldReticle.BLOCKED, world.reticleFor(foe))
        assertEquals(44f, FieldReticle.BLOCKED.radius, 0f)
        world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(45.0, 50.0, 10.0, 1.0))
        assertTrue(foe.id in world.visible)
        assertNull(world.reticleFor(foe))
        Rules.BASE.step(world, Input(holdFire = true))
        assertEquals(foe.id, world.soldier.aim.target)
        assertFalse(foe.id in world.visible)
        assertNull(world.reticleFor(foe))
    }
}
