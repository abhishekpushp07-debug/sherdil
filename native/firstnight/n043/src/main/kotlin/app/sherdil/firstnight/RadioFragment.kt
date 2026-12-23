package app.sherdil.firstnight

import app.sherdil.rules.REACH
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.length

/** The voice of the radio that lies in the snow. It is a loop: play it at this place and loudness while it is there. */
data class Fragment(val at: Vec2, val loudness: Double)

/** In the farthest corner of the map it is still there. */
private const val FAINTEST = 0.1

/** It speaks from the moment the post is safe until he takes it, louder with every step towards it, and in full where he can reach it. Null is silence. */
fun World.fragment(): Fragment? {
    val night = Night.of(this)
    val at = night.radioAt
    if (at == null || night.step !== night.collect || status != Status.PLAYING) return null
    val farthest = Vec2(maxOf(at.x, size.w - at.x), maxOf(at.y, size.h - at.y)).length
    val away = (distance(soldier.pos, at) - REACH) / (farthest - REACH)
    return Fragment(at, 1 - (1 - FAINTEST) * maxOf(0.0, away))
}
