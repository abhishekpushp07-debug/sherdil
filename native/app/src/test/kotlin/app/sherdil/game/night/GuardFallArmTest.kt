package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class GuardFallArmTest {
    private val foe = PatrolStart().session.world.foes.first()
    private val place = Placement(Vec3(80.0, 4.0, 116.0), .0)
    private val source = GuardSample(AT_EASE, place, null)
    private val hit = Event.Hit(1L, foe.id, Vec2(80.0,116.0),100.0,Cause.BULLET,Vec2(80.0,111.0),
        Weapon.INSAS,null,false)
    private val impact = GuardImpact(hit,40L,source,Vec2(.0,.0))
    private val duration = impact.duration(FallStyle.BACK)

    private fun fall(vararg walls: Cover) =
        FallenGuard(foe,PatrolPose(foe.id,false),impact,FallStyle.BACK,source,walls.toList())

    @Test fun aSideWallTucksTheExposedForearmAndPalmWithoutChangingTheTorsoFall() {
        val open = fall()
        for (kind in listOf(CoverKind.BRICK_WALL,CoverKind.SANDBAG_WALL)) {
            val wall = Cover(42L,kind,Shape.Box(80.47,115.02,.18,2.51),kind.hp)
            val guarded = fall(wall)
            var wouldClip = false
            for (frame in 0..duration) {
                val baseline = open.sample(frame)
                val fitted = guarded.sample(frame)
                val original = solve(baseline.pose,baseline.place)
                val checked = solve(fitted.pose,fitted.place)
                val oldPalm = original[Socket.PALM_R].at
                wouldClip = wouldClip || oldPalm.x > 80.50 && oldPalm.y < 4.0 + kind.height.metres
                for (point in listOf(checked[Bone.FOREARM_R].at,checked[Bone.HAND_R].at,checked[Socket.PALM_R].at)) {
                    assertTrue("$kind at frame $frame crosses wall: $point",
                        point.x <= 80.42 || point.y > 4.0 + kind.height.metres + .05)
                }
                assertEquals(baseline.place,fitted.place)
                assertEquals(original[Bone.CHEST].at,checked[Bone.CHEST].at)
                assertEquals(original[Socket.PALM_L].at,checked[Socket.PALM_L].at)
            }
            assertTrue("The fixture must produce a real unguarded clip",wouldClip)
        }
    }

    @Test fun nearbyCoverOnTheOtherSideLeavesTheCompleteArmPoseUnchanged() {
        val clear = fall()
        val harmless = fall(Cover(43L,CoverKind.BRICK_WALL,Shape.Box(81.02,115.02,.18,2.51),0.0))
        for (frame in 0..duration) {
            val a = clear.sample(frame)
            val b = harmless.sample(frame)
            assertEquals(a.place,b.place)
            for (bone in Bone.entries) assertEquals(a.pose[bone],b.pose[bone])
            assertEquals(a.pose.pelvis,b.pose.pelvis)
        }
    }
}
