package app.sherdil.game.night

import app.sherdil.actors.hold.hold
import app.sherdil.actors.rig.*
import app.sherdil.rules.Weapon
import org.junit.Assert.*
import org.junit.Test

class GuardInertiaTest {
    @Test fun theUnsupportedArmLagsBehindWhileTheOtherBendsAndBothMeetTheGrade() {
        val armed = hold(Weapon.AK, AT_EASE, 1.0, .0, .0).pose
        for (forward in listOf(false, true)) for (trail in Side.entries) {
            val lead = if (trail == Side.RIGHT) Side.LEFT else Side.RIGHT
            val place = Placement(Vec3(80.0, snowHeight(113.0), 113.0))
            var previous = solve(armed, place)
            for (i in 1..30) {
                val p = fallenGuardPose(armed, place, i / 30.0, -trail.sign, forward)
                val rig = solve(p, place)
                val trailing = rig[palm(trail)].at - rig[upperArm(trail)].at
                val bracing = rig[palm(lead)].at - rig[upperArm(lead)].at
                if (i == 10) {
                    assertTrue("reach $trail $forward $trailing", trailing.x * trail.sign > .45)
                    assertTrue("different bends $trailing vs $bracing", trailing.length > bracing.length + .04)
                    assertTrue("counterbalance $trailing $bracing", trailing.y > bracing.y + .18)
                    assertTrue("head should pitch down", (rig[Bone.HEAD].turn * Vec3.FORWARD).y < -.3)
                }
                for (side in Side.entries) {
                    val hand = rig[palm(side)].at
                    assertTrue("hand discontinuity $side at $i", (hand - previous[palm(side)].at).length < .24)
                    assertTrue("hand under snow $side at $i", hand.y - snowHeight(hand.z) > .024)
                    if (i == 30) assertTrue("floating palm $side at $i", hand.y - snowHeight(hand.z) < .145)
                }
                val constrained = p.copy().apply { clamp() }
                for (b in Bone.entries) assertTrue("$b at $i", p[b].degreesTo(constrained[b]) < .001)
                previous = rig
            }
        }
    }
}
