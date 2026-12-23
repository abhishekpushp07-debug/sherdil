package app.sherdil.game.night

import app.sherdil.rules.Foe
import app.sherdil.rules.eyes
import kotlin.math.abs

internal enum class ThreatMark { NONE, EDGE, RING }

internal inline fun threatMark(onScreen: Boolean, warns: Boolean, height: () -> Float): ThreatMark = when {
    !warns -> ThreatMark.NONE
    !onScreen -> ThreatMark.EDGE
    height() < 14f -> ThreatMark.RING
    else -> ThreatMark.NONE
}

/** Project from boots to crown on the same snow as the actor. HUD units have a 720 px short side. */
internal fun ChaseCamera.figureHeight(foe: Foe, scale: Float): Float {
    val pos = foe.pos
    val snow = snowHeight(pos.y)
    val foot = project(pos.x, snow + foe.raised, pos.y)
    val head = project(pos.x, snow + foe.eyes + .2, pos.y)
    return abs(foot.y - head.y) / scale
}
