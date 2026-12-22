package app.sherdil.firstnight.loss

import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn

/**
 * A loss together with where the player was looking when it happened. Neither changes once it is made.
 * The heading is the camera's, in radians clockwise from north.
 */
data class LossReport(val loss: Loss, val viewHeading: Double) {
    /**
     * Where the fatal round came from, in radians clockwise from the middle of that last view. It is null when no shot
     * is recorded or no direction exists. It is the plain truth, so ask the explanation what the player may be shown.
     */
    val bearing: Double? get() {
        val fall = loss.primary as? Cause.SoldierFell ?: return null
        val origin = fall.hit?.origin?.takeIf { it != fall.at && viewHeading.isFinite() } ?: return null
        return turn(viewHeading, headingOf(origin - fall.at))
    }
}

/** The host calls this once, on the tick the run is lost, and keeps that first report while the camera moves on. */
fun World.lossReport(viewHeading: Double): LossReport? = loss?.let { LossReport(it, viewHeading) }
