package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.*
import kotlin.math.atan
import kotlin.math.roundToInt

internal class Tumble(val pose: Pose, val gun: Frame?, val place: Placement)

// A half-second shoulder roll. The feet push off, the right shoulder takes
// the weight, and the knees come through under the chest before he stands.
private val sweep = intArrayOf(0, 6,16,32,54,84,119,154,189,224,260,294,325,350,366,378)
private val bank = intArrayOf(0, 4,12,24,35,44,47,42,34,29,22,11,4,0,0,0)
private val twist = intArrayOf(0, 3,10,20,30,40,53,49,44,41,38,29,17,8,2,0)
private val knee = intArrayOf(0, 33,64,84,94,99,103,103,104,103,101,99,98,94,91,83)
private val fold = intArrayOf(0, 46,83,110,126,130,133,136,140,143,145,146,139,127,112,103)
private val lift = intArrayOf(960, 909,842,741,554,535,525,440,357,287,198,259,401,516,584,647)
private val lowSpin = intArrayOf(66, 66, 65, 62)
private val lowKnee = intArrayOf(-16, 3, 25, 56)
private val lowFold = intArrayOf(24, 56, 91, 119)
private val lowLift = intArrayOf(166, 307, 456, 518)
private val bentLift = intArrayOf(611, 670, 759, 743)
private val spine = arrayOf(WAIST, SPINE, CHEST)

internal fun shoulderRoll(body: Soldier, weapon: Weapon?, low: Double, facing: Double?): Tumble {
    val roll = body.action as Action.Roll
    val t = ((ROLL_TICKS - roll.ticksLeft) * 15.0 / ROLL_TICKS).roundToInt().coerceIn(0, 15)
    val tick = t.toDouble()
    val tight = smooth(1.0, 6.0, tick) * smooth(15.0, 10.0, tick)
    val gather = smooth(.0, 4.0, tick) * smooth(15.0, 11.0, tick)
    val yaw = facing?.let(Math::toRadians) ?: roll.heading
    val path = smooth(.0, 5.0, tick) * smooth(15.0, 10.0, tick)
    val heading = yaw + Math.IEEEremainder(roll.heading - yaw, 2 * Math.PI) * path
    val z = body.pos.y
    val world = Quat.about(Vec3.UP, -heading)
    // Start stretched out when rolling from prone. At a change of grade
    // support the whole contact patch on its chord, including the pack.
    val half = if (low > .0 && t < 4) .88 else .43
    val near = snowHeight(z - half)
    val far = snowHeight(z + half)
    val floor = maxOf(snowHeight(z), (near + far) * .5)
    val pitch = atan((near - far) / (2 * half))
    val slope = world.inverse() * Quat.about(Vec3.RIGHT, pitch) * world
    val prone = if (low > .0) smooth(4.0, .0, tick) else .0
    val crouch = if (roll.then == Stance.CROUCH) smooth(4.0, .0, tick) else .0
    fun start(plain: Int, curled: IntArray, bent: Double): Double = when {
        prone > .0 -> curled[t].toDouble()
        else -> mix(plain.toDouble(), bent, crouch)
    }
    val front = start(sweep[t], lowSpin, 21.0)
    val rollTurn = turnX(-front) * turnZ(bank[t].toDouble()) * turnY(twist[t].toDouble())
    val p = Pose()
    p[PELVIS] = slope * rollTurn
    val carry = when (t) {
        7 -> if (body.pack >= 2) 5 else 0
        8 -> if (body.pack >= 2) 146 else 115
        9 -> 133
        10 -> when (body.pack) { 1 -> 119; 2 -> 161; else -> 186 }
        11 -> if (body.pack >= 3) 31 else 0
        else -> 0
    }
    val height = when {
        prone > .0 -> lowLift[t]
        crouch > .0 -> bentLift[t]
        else -> lift[t] + maxOf(if (body.pack > 0) carry else 0, slingLift(body, t))
    } * .001
    val radius = rollTurn * Vec3(.0, .07, -.19)
    p.pelvis = slope * Vec3(-radius.x, height, -radius.z) - PELVIS.rest
    for (side in Side.entries) {
        val later = (1 - tight) * gather * side.sign
        val up = start(knee[t], lowKnee, 98.0)
        val shin = start(fold[t], lowFold, 117.0)
        p[thigh(side)] = turnZ(side.sign * 4.0) * turnX(up + 10.0 * later - 12.0 * tight)
        p[shin(side)] = turnX(-shin - 8.0 * later)
        p[foot(side)] = turnX(23.0 - 38.0 * tight + 15.0 * prone)
    }
    // Let the braced shoulder lead from prone. A two-handed pistol hold
    // starts closer to square than a rifle with the stock shouldered.
    val pistol = weapon == Weapon.PISTOL
    val sidearm = if (pistol) 1 - gather else .0
    val back = turnX(-6.0 - 7.0 * tight + 5.0 * prone) *
        turnZ(12.0 * tight - 7.0 * prone) * turnY((-11.0 + 8.0 * sidearm) * (1 - tight) * (1 - prone))
    for (bone in spine) {
        p[bone] = back
        p.clamp(bone)
    }
    p[NECK] = turnX(8.0 - 40.0 * tight + 19.0 * prone) * turnZ(13.0 * tight) * turnY(14.0 - 23.0 * tight)
    p[HEAD] = turnX(8.0 - 36.0 * tight + 19.0 * prone) * turnZ(13.0 * tight) * turnY(16.0 - 23.0 * tight)
    val chest = p.frame(CHEST)
    val place = Placement(Vec3(body.pos.x, floor + body.raised, z), heading)
    if (weapon == null) {
        for (side in Side.entries) p.reachWrist(side, chest * Vec3(.055 * side.sign, .035, -.30))
        return Tumble(p, null, place)
    }
    val sockets = SOCKETS.getValue(weapon)
    val tube = weapon == Weapon.ROCKET
    val extra = maxOf(.0, (sockets.butt?.z ?: .28) - .28)
    val high = tick > 10.0 || roll.then == Stance.CROUCH
    // Bring the pistol up before the elbows straighten. Sweep long barrels
    // across the chest early so the muzzle clears the snow on the way in.
    val pitchIn = if (!pistol) -11.0 else if (high) 28.0 else 10.0
    val across = if (extra > .0 || tube) 48.0 * prone * gather else .0
    val aim = turnY(mix(if (pistol) 8.0 else 33.0, if (tube) 80.0 else 82.0, gather) + across) *
        turnX(mix(pitchIn, 4.0, gather) + (if (pistol) 57.0 else 76.0) * prone) *
        turnZ(8.0 + 39.0 * prone - 8.0 * sidearm)
    // Center longer stocks across the forearms, clear of the tucked knee.
    val ready = when {
        prone > .0 && pistol -> Vec3(-.05, .48, -.24)
        prone > .0 && tube -> Vec3(.20, .385, -.385)
        prone > .0 && extra > .0 -> Vec3(.055, .365, -.31)
        prone > .0 -> Vec3(.0, .390, -.35)
        pistol -> Vec3(-.03, if (high) .48 else .31, -.475)
        extra > .0 -> Vec3(.065, .060, -.390)
        else -> Vec3(-.025, .040, -.395)
    }
    val guard = when {
        pistol -> Vec3(.0, .12, -.36)
        tube -> Vec3(-.188, .14, -.39)
        extra > .0 -> Vec3(.15 - extra, .170, -.35)
        weapon == Weapon.CARBINE -> Vec3(.15, .068, -.34)
        else -> Vec3(.15, .05, -.33)
    }
    val gun = chest * Frame(mix(ready, guard, gather), aim)
    var pole = chest.turn * Vec3(.8, -1.0, .2)
    if (prone > .0) pole = mix(pole, slope * Vec3(1.04, -1.0, .25), prone)
    p.reachHand(Side.RIGHT, gun * sockets.grip, pole)
    val grip = sockets.support ?: Frame(Vec3(.0, .0, -.15))
    p.reachHand(Side.LEFT, gun * grip, chest.turn * Vec3(-.5, -1.0, .1))
    for (digit in Digit.entries) {
        p.curl(Side.RIGHT, digit, if (digit == Digit.INDEX || digit == Digit.THUMB) 38.0 else 61.0)
        p.curl(Side.LEFT, digit, 43.0)
    }
    return Tumble(p, gun, place)
}
