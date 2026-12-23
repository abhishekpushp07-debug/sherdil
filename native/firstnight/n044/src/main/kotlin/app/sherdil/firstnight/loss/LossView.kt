package app.sherdil.firstnight.loss

import app.sherdil.rules.Vec2
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import kotlin.math.PI
import kotlin.math.atan2

/**
 * A picture of the field. The place is in metres and the height is above the ground the soldier stands on. The heading
 * is in radians clockwise from north, and a positive pitch looks up. The angle is what the picture holds from bottom to top.
 */
data class View(val at: Vec2, val height: Double, val heading: Double, val pitch: Double, val angle: Double)

/** Everything a man can cover while he falls: the top of his head, and this far to every side of his feet. */
private const val TOP = 1.8
private const val SIDE = 1.0

/** Radians a second, the same as when the camera turns to a new target. */
private const val TURN = 120 * PI / 180

/**
 * The picture this long after the soldier fell. The camera stays where it was and looks up, until he is below the lower
 * edge. So it never comes nearer, and the arrow to the shooter stays true. A lost post does not move it.
 */
fun LossReport.viewAfter(seconds: Double, last: View, lessMotion: Boolean = false): View {
    val fall = loss.primary as? LossCause.SoldierFell ?: return last
    val away = fall.at - last.at
    val ahead = forward(last.heading)
    val metres = away.x * ahead.x + away.y * ahead.y
    // His far side is the highest in the picture when the camera is above his head, and his near side when it is below.
    val highest = maxOf(atan2(TOP - last.height, metres - SIDE), atan2(TOP - last.height, metres + SIDE))
    // Straight up is the end. Only a camera closer than about a metre and below his head still sees him there.
    val clear = minOf(highest + last.angle / 2, PI / 2)
    val turned = last.pitch + seconds * if (lessMotion) TURN / 2 else TURN
    return last.copy(pitch = maxOf(last.pitch, minOf(clear, turned)))
}
