package app.sherdil.firstnight.loss

import app.sherdil.rules.World

/**
 * A loss together with where the player was looking when it happened. Neither changes once it is made.
 * The heading is the camera's, in radians clockwise from north.
 */
data class LossReport(val loss: Loss, val viewHeading: Double)

/** The host calls this once, on the tick the run is lost, and keeps that first report while the camera moves on. */
fun World.lossReport(viewHeading: Double): LossReport? = loss?.let { LossReport(it, viewHeading) }
