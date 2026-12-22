package app.sherdil.firstnight.loss

import app.sherdil.rules.FoeKind
import app.sherdil.rules.WeaponClass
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
     * is recorded or no direction exists. It is the plain truth, so show the shooter below and never this.
     */
    val bearing: Double? get() {
        val fall = loss.primary as? Cause.SoldierFell ?: return null
        val origin = fall.hit?.origin?.takeIf { it != fall.at && viewHeading.isFinite() } ?: return null
        return turn(viewHeading, headingOf(origin - fall.at))
    }

    /** Null when nothing recorded says what killed him. */
    val damage: Damage? get() = when (hit?.weapon?.type) {
        null -> null
        WeaponClass.MELEE -> Damage.BLADE
        WeaponClass.LAUNCHER -> Damage.BLAST
        else -> Damage.BULLET
    }

    /** Null when the soldier could not see him, because the screen must not give a hidden man away. */
    val shooter: Shooter? get() = hit?.takeIf { it.seen }?.let { hit -> hit.kind?.let { Shooter(it, hit.distance, bearing) } }

    private val hit get() = (loss.primary as? Cause.SoldierFell)?.hit
}

enum class Damage { BULLET, BLAST, BLADE }

/** What the player may be told about the man who killed him. The distance is in metres and the bearing is as above. */
data class Shooter(val kind: FoeKind, val distance: Double?, val bearing: Double?)

/** The host calls this once, on the tick the run is lost, and keeps that first report while the camera moves on. */
fun World.lossReport(viewHeading: Double): LossReport? = loss?.let { LossReport(it, viewHeading) }
