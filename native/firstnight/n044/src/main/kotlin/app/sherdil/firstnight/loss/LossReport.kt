package app.sherdil.firstnight.loss

import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn

/**
 * A loss together with where the player was looking when it happened. Neither changes once it is made.
 * The heading is the camera's, in radians clockwise from north.
 */
data class LossReport(val loss: Loss, val viewHeading: Double) {
    /** What hurt him, or null when nothing recorded says so. */
    val cause: Cause? get() = hit?.cause

    /** What he could do differently, as far as the screen may say. An exposed side would point at a hidden man. */
    val reason: Reason? get() =
        (loss.primary as? LossCause.SoldierFell)?.reason?.takeUnless { it == Reason.EXPOSED_SIDE && hit?.seen == false }

    /** Null when the soldier could not see him, because the screen must not give a hidden man away. */
    val shooter: Shooter? get() {
        val kind = hit?.takeIf { it.seen }?.kind ?: return null
        // A blast is measured from its centre, which says nothing about where the man stood.
        return if (cause == Cause.BLAST) Shooter(kind, distance = null, bearing = null) else Shooter(kind, hit?.distance, bearing)
    }

    /**
     * Where the harm came from, in radians clockwise from the middle of that last view, or null when it has no
     * direction. It also knows about hidden men, so a screen gets only the bearing of the shooter above.
     */
    internal val bearing: Double? get() {
        val fall = loss.primary as? LossCause.SoldierFell ?: return null
        val origin = fall.hit?.origin?.takeIf { it != fall.at && viewHeading.isFinite() } ?: return null
        return turn(viewHeading, headingOf(origin - fall.at))
    }

    private val hit get() = (loss.primary as? LossCause.SoldierFell)?.hit
}

/**
 * What the player may be told about the man who killed him. The distance is in metres, and the bearing is in radians
 * clockwise from the middle of the last view.
 */
data class Shooter(val kind: FoeKind, val distance: Double?, val bearing: Double?)

/** The host calls this once, on the tick the run is lost, and keeps that first report while the camera moves on. */
fun World.lossReport(viewHeading: Double): LossReport? = loss?.let { LossReport(it, viewHeading) }
