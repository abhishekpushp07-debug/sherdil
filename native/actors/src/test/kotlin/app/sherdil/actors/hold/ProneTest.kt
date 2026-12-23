package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.Misses
import app.sherdil.actors.hold.tools.SHOULDERED
import app.sherdil.actors.hold.tools.lying
import app.sherdil.actors.hold.tools.over
import app.sherdil.actors.hold.tools.skinOf
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.rules.DT
import app.sherdil.rules.Feed
import app.sherdil.rules.Weapon
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertTrue

/** Lying down on ground that rises or falls ahead of him by up to 10 degrees, aiming up to 10 degrees to either side of level. */
class ProneTest {
    private class Case(val weapon: Weapon, val slope: Double, val pitch: Double) {
        fun at(raised: Double) = prone(weapon, lying(slope), pitch, raised)
        override fun toString() = "$weapon, ground $slope, aim $pitch"
    }

    /** His eye is a third of a metre up, so an aim more than 5 degrees into the ground meets it within four metres. */
    private val cases = SHOULDERED.flatMap { weapon ->
        listOf(-10.0, -5.0, 0.0, 5.0, 10.0).flatMap { slope -> listOf(-10.0, -5.0, 0.0, 5.0, 10.0).filter { it - slope >= -5 }.map { Case(weapon, slope, it) } }
    }

    private fun ticks(weapon: Weapon) = ceil(weapon.settle / DT).toInt()

    @Test
    fun `Prone · the barrel and the box stay off the ground on every tick of the raise`() {
        for (case in cases) for (tick in 0..ticks(case.weapon)) {
            val sockets = SOCKETS.getValue(case.weapon)
            val gun = case.at(tick.toDouble() / ticks(case.weapon)).gun
            val muzzle = over(case.slope, gun * sockets.muzzle)
            assertTrue(muzzle > 0.03, "$case, tick $tick: the muzzle is $muzzle m over the ground")
            if (case.weapon.feed == Feed.CLOSED_BOLT && case.weapon != Weapon.SMG) {
                val foot = over(case.slope, gun * (sockets.feed!! + Vec3(0.0, -0.16, -0.06)))
                assertTrue(foot > 0.0, "$case, tick $tick: the box is $foot m in the ground")
            }
        }
    }

    @Test
    fun `Prone · the eye is on the sights and both hands are on the gun`() {
        for (case in cases) {
            val hold = case.at(1.0)
            val misses = Misses(case.weapon, hold)
            assertTrue(misses.eyeMm < 1, "$case: the eye is ${misses.eyeMm} mm off the sight line")
            assertTrue(hold.palmGap < 0.001, "$case: right ${hold.right}, left ${hold.left}")
            assertTrue(hold.right.degrees < 30 && hold.left.degrees < 20, "$case: right ${hold.right}, left ${hold.left}")
            // Standing, the limits are 26 and 20. Here the chest lies nearly square and the neck does the rest. Aiming more
            // than 10 degrees above the ground, his back can arch no further and his head turns more.
            assertTrue(misses.faceDown < 30 && misses.faceAside < if (case.pitch - case.slope > 10) 36 else 28, "$case: his nose points ${misses.faceDown} down and ${misses.faceAside} aside")
        }
    }

    @Test
    fun `Prone · no elbow goes into the ground, and on level ground the firing one rests on it`() {
        for (case in cases) {
            val man = solve(case.at(1.0).pose)
            val (right, left) = listOf(Bone.FOREARM_R, Bone.FOREARM_L).map { over(case.slope, man[it].at) }
            // The middle of the joint is 4 to 5 cm inside the sleeve.
            assertTrue(right > 0.03 && left > 0.03, "$case: the elbows are $right and $left m up")
            // The short stock of the SMG and the steep grip of the shotgun hold his hand higher.
            if (case.slope == 0.0 && case.pitch == 0.0 && case.weapon != Weapon.SMG && case.weapon != Weapon.SHOTGUN) assertTrue(right < 0.09, "$case: the elbow is $right m up")
        }
    }

    @Test
    fun `Prone · the butt plate stays clear of his neck and jaw`() {
        for (case in cases) {
            val hold = case.at(1.0)
            val plate = (hold.gun * Frame(SOCKETS.getValue(case.weapon).butt!!)).inverse()
            val near = skinOf(hold.pose, setOf(Bone.NECK, Bone.HEAD)).minOf { point ->
                val at = plate * point.at
                Vec3(max(0.0, abs(at.x) - 0.021), max(0.0, abs(at.y) - 0.0625), max(0.0, abs(at.z + 0.01) - 0.01)).length
            }
            assertTrue(near > 0.005, "$case: $near m from his neck or jaw")
        }
    }
}
