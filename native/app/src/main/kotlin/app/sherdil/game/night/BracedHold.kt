package app.sherdil.game.night

import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.actors.rig.Bone.*
import app.sherdil.rules.Weapon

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
    val joint = slerp(Quat.IDENTITY, across, 1.0/3)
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
    val distance = when (weapon) {
        Weapon.INSAS -> .125 - .058 * reaching * smooth(1.0, .86, raised)
        Weapon.PISTOL -> .236
        Weapon.ROCKET -> .115
        Weapon.KHUKRI -> .165
        else -> .125
    }
    // Project the eye onto the weapon’s sight line instead of lowering the muzzle
    // by the same angle as the torso. Keep the stock clear of the snow at rest.
    val at = eye + turn * Vec3(-optic.x, -optic.y - .060 * (1 - up), -distance)
    val gun = if (upright == null) Frame(at, turn) else Frame(
        mix(upright.gun.at, at, amount), slerp(upright.gun.turn, turn, amount))
    val right = p.reachHand(Side.RIGHT, gun * sockets.grip, ground * Vec3(1.04 + .14*weight, -1.0, .25))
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
    val left = p.reachHand(Side.LEFT, fore, ground * Vec3(elbow, -1.0, .1))
    for (digit in Digit.entries) {
        p.curl(Side.RIGHT, digit, if (digit == Digit.INDEX || digit == Digit.THUMB) 38.0 else 61.0)
        p.curl(Side.LEFT, digit, if (weapon == Weapon.KHUKRI) 10.0 else 43.0)
    }
    return Hold(p, gun, right, left)
}
