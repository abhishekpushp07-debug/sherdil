package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.Misses
import app.sherdil.actors.hold.tools.SHOULDERED
import app.sherdil.actors.hold.tools.STEEPEST
import app.sherdil.actors.hold.tools.SWEEP
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.Weapon
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HoldTest {
    private val bearings = generateSequence(SWEEP.start) { it + 1 }.takeWhile { it <= SWEEP.endInclusive }

    @Test
    fun `the stock stays in the same shoulder through a slow aim sweep`() {
        for (weapon in SHOULDERED) for (bearing in bearings) {
            val hold = shoulder(weapon, stand(), 0.0, 0.0, bearing)
            val said = "$weapon at $bearing"
            val man = solve(hold.pose)
            val butt = hold.gun * SOCKETS.getValue(weapon).butt!!
            assertTrue(Misses(weapon, hold).buttMm < 1.0, "$said left the shoulder")
            // The rig marks the pocket. The butt keeps one place beside it, on the right of the breastbone.
            val fromPocket = man[Bone.CHEST].inverse() * butt - Socket.SHOULDER_POCKET.local.at
            assertTrue((fromPocket - Vec3(-0.06, 0.08, 0.03)).length < 0.001, "$said moved by $fromPocket")
            assertTrue((man[Bone.CHEST].inverse() * butt).x > 0.05, "$said crossed the chest")
            assertTrue((hold.gun.turn * Vec3.FORWARD - turnY(-bearing) * Vec3.FORWARD).length < 0.001, "$said points elsewhere")
        }
    }

    @Test
    fun `raising a gun leaves the walk's legs alone`() {
        val legs = stand()
        val pose = shoulder(SHOULDERED.first(), legs, 0.0, 20.0, 30.0).pose
        assertEquals(legs.pelvis, pose.pelvis)
        for (bone in listOf(Bone.PELVIS, Bone.THIGH_L, Bone.THIGH_R, Bone.SHIN_L, Bone.SHIN_R, Bone.FOOT_L, Bone.FOOT_R)) {
            assertEquals(legs[bone], pose[bone], "$bone")
        }
    }

    @Test
    fun `the firing glove stays on its grip however steeply he aims`() {
        everyAim { weapon, hold, said ->
            val missed = Misses(weapon, hold)
            assertTrue(missed.rightMm < 1.0, "$said $missed")
            assertTrue(missed.rightDegrees < 30, "$said $missed")
        }
    }

    private fun everyAim(check: (Weapon, Hold, String) -> Unit) {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) for (pitch in -9..9) for (bearing in bearings.filterIndexed { i, _ -> i % 5 == 0 }) {
            val up = pitch * STEEPEST / 9
            check(weapon, shoulder(weapon, stand(crouch), crouch, up, bearing), "$weapon crouch $crouch at $up up, $bearing right:")
        }
    }
}
