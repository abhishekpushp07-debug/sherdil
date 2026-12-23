package app.sherdil.firstnight

import app.sherdil.rules.REACH
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance

/** The voice of the radio that lies in the snow. It is a loop: play it at this place and loudness while it is there. */
data class Fragment(val at: Vec2, val loudness: Double)

/** So that he can hear it from the far end of the post. */
private const val FAINTEST = 0.1

/** It speaks from the moment the post is safe until he takes it. It is full when he can reach it. Null is silence. */
fun World.fragment(): Fragment? {
    val night = Night.of(this)
    val at = night.radioAt
    if (at == null || night.step !== night.collect || status != Status.PLAYING) return null
    return Fragment(at, maxOf(FAINTEST, REACH / maxOf(REACH, distance(soldier.pos, at))))
}
