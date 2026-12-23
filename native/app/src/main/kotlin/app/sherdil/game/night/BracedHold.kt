package app.sherdil.game.night

import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.Weapon
import kotlin.math.abs

/** Keep the optic above the forearms when the pelvis rotates toward the ground. */
internal fun bracedHold(legs: Pose, weapon: Weapon, amount: Double, heading: Double,
    pitch: Double, raised: Double, dip: Double, upright: Hold?, crawl: Double, slope: Quat): Hold {
    val p = legs.copy()
    val sockets = SOCKETS.getValue(weapon)
    val facing = turnY(-heading)
    val up = raised * (1.0 - dip)
    val ground = slope * facing
    val level = slerp(ground, facing, up) * turnX(pitch.coerceIn(-13.0, 30.0))
    // Rotate into the planted forearm as the opposite knee comes forward.
    val weight = crawl * (1 - up)
    val across = p[PELVIS].inverse() * (ground * turnX(-69.0 + 2 * weight) * turnZ(-22.0 + 5 * weight))
    val pistol = weapon == Weapon.PISTOL
    val twist = slerp(Quat.IDENTITY, across, 1.0/3)
    val joint = if (pistol) BRACED_SPINE.clamp(twist) else twist
    fun blend(bone: Bone, turn: Quat) {
        p[bone] = if (upright == null) turn else slerp(upright.pose[bone], turn, amount)
        p.clamp(bone)
    }
    blend(WAIST, joint)
    blend(SPINE, joint)
    blend(CHEST, joint)
    val chest = p.frame(CHEST)
    val look = slerp(ground, facing, up) * turnX(-6.0 + .55 * pitch) * turnZ(-6.0 * up)
    val head = chest.turn.inverse() * look
    blend(NECK, slerp(Quat.IDENTITY, head, .5))
    blend(HEAD, p.frame(NECK).turn.inverse() * look)
    val eye = p.frame(HEAD) * AIMING_EYE
    val turn = level * turnX(-5.0 * (1 - up)) * turnZ(7.0)
    val optic = sockets.sight?.rear ?: Vec3.ZERO
    // A turn to the right can outrun the support hand while the hips catch up.
    // Tuck the rifle along its own axis and open the elbow. The stock returns
    // to the same point before a shot, without changing the barrel direction.
    val reaching = if (weapon == Weapon.INSAS) {
        val yaw = Math.IEEEremainder(heading, 360.0)
        smooth(24.0, 56.0, yaw) * smooth(96.0, 72.0, yaw) * amount * smooth(.0, .4, raised)
    } else .0
    // Pass the sidearm close to the chest while turning. Both offsets fade
    // out before firing. Use turn magnitude so neither side wraps at 180°.
    val turnAngle = if (pistol) abs(Math.IEEEremainder(heading, 360.0)) else .0
    val tuck = if (pistol) amount * smooth(1.0, .72, raised) else .0
    val distance = when (weapon) {
        Weapon.INSAS -> .125 - .058 * reaching * smooth(1.0, .86, raised)
        Weapon.PISTOL -> .236 - .105 * tuck * smooth(60.0, 155.0, turnAngle)
        Weapon.ROCKET -> .115
        Weapon.KHUKRI -> .165
        else -> .125
    }
    // Project the eye onto the weapon’s sight line instead of lowering the muzzle
    // by the same angle as the torso. Keep the stock clear of the snow at rest.
    var at = eye + turn * Vec3(-optic.x, -optic.y - .060 * (1 - up), -distance)
    if (tuck > .0) at += chest.turn * (Vec3.FORWARD * (.075 * tuck * smooth(123.0, 165.0, turnAngle)))
    val gun = if (upright == null) Frame(at, turn) else Frame(
        mix(upright.gun.at, at, amount), slerp(upright.gun.turn, turn, amount))
    var rightPole = ground * Vec3(1.04 + .14*weight, -1.0, .25)
    var holdLeft = .0
    if (turnAngle > 62.0) {
        // Let the far shoulder lead as the grip crosses the chest.
        val lateral = (chest.inverse() * gun.at).x
        val stretch = smooth(62.0, 95.0, turnAngle) * amount
        rightPole = mix(rightPole, chest.turn * Vec3(1.4, -1.0, -1.0), stretch * smooth(.10, .0, lateral))
        holdLeft = stretch * smooth(-.10, .0, lateral)
    }
    val grip = gun * sockets.grip
    val right = p.reachHand(Side.RIGHT, grip, rightPole)
    var fore = sockets.support?.let { gun * it }
        ?: Frame(chest.at + ground * Vec3(-.22, -.165, -.29), ground * turnX(82.0))
    var elbow = -.44 - 2.0 * reaching + .14*weight
    // At close range, slide the support palm up to 24 mm back on the straight
    // handguard, or flare the elbow when the fore-end folds toward the chest.
    if (weapon == Weapon.INSAS && pitch > 6.5) {
        val close = smooth(6.5, 13.5, pitch) * amount * smooth(.0, .65, raised)
        val span = (fore.at - chest * (UPPER_ARM_L.rest - CHEST.rest)).length
        val shift = .024 * close * smooth(.680, .715, span)
        fore = Frame(fore.at + gun.turn * Vec3(.0, .0, shift), fore.turn)
        elbow -= .57 * close * smooth(.62, .54, span)
    }
    val left = p.reachHand(Side.LEFT, fore, ground * Vec3(elbow - .96 * holdLeft, -1.0, .1 * (1 - holdLeft)))
    for (digit in Digit.entries) {
        p.curl(Side.RIGHT, digit, if (digit == Digit.INDEX || digit == Digit.THUMB) 38.0 else 61.0)
        p.curl(Side.LEFT, digit, if (weapon == Weapon.KHUKRI) 10.0 else 43.0)
    }
    if (pistol) return Hold(p, gun, p.seat(Side.RIGHT, grip, right), p.seat(Side.LEFT, fore, left))
    return Hold(p, gun, right, left)
}

// With the elbows down a fast half turn can twist the back but cannot
// arch the three spine joints far enough to lift the head out of prone.
private val BRACED_SPINE = Swing(Span(-35.0, 1.5), Span(-18.0, 18.0), Span(-15.0, 15.0))

private val ARM_CHAIN = Side.entries.associateWith { arrayOf(clavicle(it), upperArm(it), forearm(it), hand(it)) }

// A stockless grip can fold a wrist against its stop in a fast prone turn.
// Distribute any remaining palm error across the arm, respecting each limit.
private fun Pose.seat(side: Side, goal: Frame, previous: Miss): Miss {
    if (previous.metres < .0007) return previous
    val socket = palm(side)
    val chain = ARM_CHAIN.getValue(side)
    var best = frame(socket.bone) * socket.local.at
    var gap = previous.metres
    for (pass in 1..5) {
        for (bone in chain) {
            val axis = frame(bone)
            val point = axis.inverse()
            val from = point * best
            val to = point * goal.at
            if (from.length < .001 || to.length < .001) continue
            val prior = this[bone]
            this[bone] = prior * Quat.arc(from.unit(), to.unit())
            clamp(bone)
            val trial = axis * ((prior.inverse() * this[bone]) * from)
            val distance = (goal.at - trial).length
            if (distance < gap) {
                best = trial
                gap = distance
            } else this[bone] = prior
        }
        if (gap < .0005) break
    }
    return Miss(gap, (frame(socket.bone) * socket.local).turn.degreesTo(goal.turn))
}
