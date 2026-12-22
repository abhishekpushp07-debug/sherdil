package app.sherdil.firstnight.loss

import app.sherdil.rules.World

/** A loss together with where the player was looking when it happened. Neither changes once it is made. */
data class LossReport(val loss: Loss, val viewHeading: Double)

/** Call it once, when the run is lost, with the last heading of the camera. */
fun World.lossReport(viewHeading: Double): LossReport? = loss?.let { LossReport(it, viewHeading) }
