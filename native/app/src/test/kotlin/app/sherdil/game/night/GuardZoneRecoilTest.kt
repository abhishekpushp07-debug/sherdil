package app.sherdil.game.night

import app.sherdil.actors.rig.AT_EASE
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.palette
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import org.junit.Assert.*
import org.junit.Test

class GuardZoneRecoilTest {
    @Test fun theContactedLimbTakesTheImpulseAndOnlyAHeadHitSnapsTheNeck() {
        val pose = AT_EASE.copy()
        val before = palette(pose)
        val sample = GuardSample(pose, Placement(), null)
        val zero = Vec2(.0, .0)
        val strike = Event.Hit(0L, 1L, zero, 12.0, Cause.BULLET, Vec2(.0, -4.0), Weapon.INSAS, 99L, false)
        // Same pose, bearing and weapon. Exercise the full deterministic spread.
        val impacts = (1L..101L).map { GuardImpact(strike, it, sample, zero) } +
            GuardImpact(strike.copy(head = true), 1L, sample, zero)
        val byZone = impacts.associateBy { it.zone }
        assertEquals(StrikeZone.entries.toSet(), byZone.keys)
        val limbs = mapOf(
            StrikeZone.LEFT_ARM to Bone.UPPER_ARM_L, StrikeZone.RIGHT_ARM to Bone.UPPER_ARM_R,
            StrikeZone.LEFT_LEG to Bone.THIGH_L, StrikeZone.RIGHT_LEG to Bone.THIGH_R,
        )
        for ((zone, impact) in byZone) {
            val peak = impact.recoil(pose, 2)
            val tail = impact.recoil(pose, 8)
            // Compare local joint rotations. Chest motion also moves both arms in world space.
            for ((part, bone) in limbs) {
                val angle = pose[bone].degreesTo(peak[bone])
                if (zone == part) {
                    assertTrue("$zone failed to move $bone", angle > 5.0)
                    val fading = pose[bone].degreesTo(tail[bone])
                    assertTrue(fading > .0 && fading < angle)
                } else assertEquals("$zone moved unrelated $bone", .0, angle, .0001)
            }
            val neck = pose[Bone.NECK].degreesTo(peak[Bone.NECK])
            if (zone == StrikeZone.HEAD) assertTrue(neck > 10.0) else assertTrue("$zone", neck < 5.0)
            assertArrayEquals(before, palette(impact.recoil(pose, 11)), .0f)
        }
        assertArrayEquals(before, palette(pose), .0f)
    }
}
