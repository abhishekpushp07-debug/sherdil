package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class GuardFallFootprintTest {
    private val foe = PatrolStart().session.world.foes.first()
    private val source = GuardSample(AT_EASE, Placement(Vec3(80.0, 4.0, 116.0), .0), null)
    private val hit = Event.Hit(1L, foe.id, Vec2(80.0, 116.0), 100.0, Cause.BULLET,
        Vec2(80.0, 111.0), Weapon.INSAS, null, false)
    private val impact = GuardImpact(hit, 40L, source, Vec2(.0, .0))
    private val duration = impact.duration(FallStyle.BACK)
    private val body = listOf(Bone.PELVIS, Bone.CHEST, Bone.HEAD)

    private fun wall(z: Double, kind: CoverKind) =
        Cover(42L, kind, Shape.Box(78.0, z, 4.0, .18), kind.hp)

    private fun fall(vararg walls: Cover) =
        FallenGuard(foe, PatrolPose(foe.id, false), impact, FallStyle.BACK, source, walls.toList())

    private fun joints(sample: GuardSample) =
        body.map { sample.place.frame * sample.pose.frame(it).at }

    @Test fun unobstructedFallsMatchTheExistingPoseAndPlacementAtEveryFrame() {
        val open = fall()
        val far = fall(wall(122.0, CoverKind.BRICK_WALL))
        val other = fall(wall(116.46, CoverKind.FENCE))
        for (tick in 0..duration) {
            val old = if (tick == 0) source else {
                val t = tick.toDouble() / duration
                val place = impact.placement(source.place, FallStyle.BACK, t)
                GuardSample(fallenGuardPose(impact.recoil(source.pose, tick), place, t,
                    impact.side, impact.forward), place, null)
            }
            for (guard in listOf(open, far, other)) {
                val actual = guard.sample(tick)
                assertEquals(old.place, actual.place)
                assertEquals(joints(old), joints(actual))
            }
        }
        assertSame(source, open.sample(0))
    }

    @Test fun eitherWallCannotTakeTheTorsoToItsFarSide() {
        for (kind in listOf(CoverKind.BRICK_WALL, CoverKind.SANDBAG_WALL)) {
            val free = joints(fall().sample(duration))
            assertTrue("Fixture free fall must extend beyond the far side", free.any { it.z > 116.70 })
            val near = fall(wall(116.42, kind))
            assertSame(source, near.sample(0))
            for (tick in 1..duration) {
                assertTrue("$kind at tick $tick", joints(near.sample(tick)).all { it.z < 116.42 })
            }
            assertTrue("A different landing should be chosen", near.contact.z < 116.42)
        }
    }

    @Test fun wallsOnBothSidesUseAnInPlaceShortCollapse() {
        val trapped = fall(wall(116.42, CoverKind.BRICK_WALL), wall(115.43, CoverKind.BRICK_WALL))
        val final = trapped.sample(duration)
        assertEquals(source.place, final.place)
        assertTrue(joints(final).all { it.z in 115.61..116.42 })
        assertTrue(joints(final).first().y < joints(source).first().y)
        assertEquals(source.place.feet.z, trapped.contact.z, 0.0)
    }
}
