package app.sherdil.game.night

import app.sherdil.actors.hold.Hold
import app.sherdil.actors.hold.POUCH_ON_CHEST
import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A visual observer. Only the mission clock decides whether the dressing is still in use. */
internal class DressingMotion {
    private var progress = 0.0
    private var effort = 0.0
    private var linger = 0
    var opacity = 0f
        private set
    var length = 0f
        private set

    fun observe(world: World, fired: Boolean) {
        val next = world.treatmentFraction
        val man = world.soldier
        if (next > .0) {
            progress = next
            effort = 1.0
            length = smooth(.26, .79, next).toFloat()
            opacity = smooth(.26, .33, next).toFloat()
            linger = if (next > .98) 54 else 0
        } else {
            // A new action owns both hands immediately. If he simply runs
            // or is hit, let the supporting arm return over a third of a second.
            effort = if (man.action != null || fired || man.hp <= .0) .0 else maxOf(.0, effort - .10)
            if (linger > 0) {
                linger--
                opacity = smooth(.0, 18.0, linger.toDouble()).toFloat()
            } else if (opacity > 0f) opacity = minOf(opacity, smooth(.0, 1.0, effort).toFloat())
            if (opacity == 0f) length = 0f
        }
    }

    fun apply(held: Hold, weapon: Weapon, heading: Double, prone: Double): Hold {
        if (effort <= .0) return held
        val t = progress
        val weight = smooth(.0, 1.0, effort) * (1.0 - smooth(.82, 1.0, t))
        val lift = weight * smooth(.0, .20, t)
        if (lift < .0001) return held
        val facing = turnY(-heading)
        val man = held.pose.copy()
        val chest = man.frame(Bone.CHEST)
        val sweep = smooth(.27, .80, t)
        val pass = sweep * 4.5 * PI
        // Keep the service hand on the grip. In prone, lower the wrist only
        // as far as its current brace allows so the muzzle stays above snow.
        val sockets = SOCKETS.getValue(weapon)
        val working = chest.at + facing * Vec3(.134, -.158 + .012 * cos(pass), -.363)
        val tilt = facing * turnY(-11.0) * turnX(-51.0) * turnZ(-8.0)
        val gunWeight = lift * (1.0 - prone)
        val gun = Frame(mix(held.gun.at, working, gunWeight), slerp(held.gun.turn, tilt, gunWeight))
        val right = if (gunWeight < .0001) held.right else
            man.reachHand(Side.RIGHT, gun * sockets.grip, facing * Vec3(1.0, -.72, .05))

        // Use the solved forearm, never a world-space mark. Take the roll
        // from the chest, draw it across the sleeve twice, then press it flat.
        val wrist = man.frame(Bone.HAND_R).at
        val axis = (man.frame(Bone.FOREARM_R).at - wrist).unit()
        val pad = wrist + axis * (.083 + .054 * sweep)
        // Separate travel along the arm from the wiping arc. A straight
        // world-space offset puts the palm through the wrist as the elbow bends.
        val radial = facing * Vec3(.0, -.010 + .044 * sin(pass), -.042 - .008 * cos(pass))
        val across = radial - axis * (axis dot radial)
        val normal = if (across.length > .0001) across.unit()
            else (axis cross if (kotlin.math.abs(axis.y) < .9) Vec3.UP else Vec3.RIGHT).unit()
        val around = normal * (.050 + .003 * cos(pass))
        val left = man.frame(Bone.HAND_L) * Socket.PALM_L.local
        val pouch = chest * POUCH_ON_CHEST
        val take = smooth(.015, .145, t)
        val reach = smooth(.145, .31, t)
        val path = mix(mix(left.at, pouch, take), pad + around, reach)
        val arc = sin(reach * PI) * .066 + sin(take * PI) * .046
        val contact = mix(left.at, path + facing * Vec3(.0, -arc, -arc), weight)
        val turn = facing * turnY(-75.0 * reach) * turnX(14.0 + 22.0 * sin(pass))
        val palm = Frame(contact, slerp(left.turn, turn, weight * take))
        val miss = man.reachHand(Side.LEFT, palm, facing * Vec3(-.50, -.90, .02))

        // The fingers relax off the fore-end and close on each pass.
        for (digit in Digit.entries) {
            val flex = if (digit == Digit.THUMB) 14.0 else 21.0 + 9.0 * cos(pass)
            man.curl(Side.LEFT, digit, flex, flex * .84, flex * .47)
            for (i in 1..3) {
                val joint = knuckle(Side.LEFT, digit, i)
                man[joint] = slerp(held.pose[joint], man[joint], weight * take)
            }
        }
        for (joint in listOf(Bone.NECK, Bone.HEAD)) {
            man[joint] = man[joint] * turnY(-8.0 * lift) * turnX(-(14.0 + 2.5 * cos(pass)) * lift)
            man.clamp(joint)
        }
        return Hold(man, gun, right, miss)
    }
}
