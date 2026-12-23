package app.sherdil.actors.hold

import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.rules.Feed
import app.sherdil.rules.Gun
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Soldier
import app.sherdil.rules.Weapon

/** Where both palms and the loose parts of the gun are, in the gun's own metres. A null part is out of sight. */
data class Handling(
    val left: Vec3,
    val right: Vec3,

    val box: Box? = null,

    /** How far back the bolt, the slide or the pump is, from 0 for closed to 1. */
    val bolt: Double = 0.0,
)

/**
 * The one box in view, in the gun or in his left hand, measured where it meets the feed socket. It is fresh from the
 * pouch until it has gone in. Empty means that the picture shows no round in it.
 */
data class Box(val at: Vec3, val fresh: Boolean, val empty: Boolean)

/** Follows one soldier's hands from tick to tick. Each piece of work starts where the hands really were. */
internal class HandWork {
    private var gun: Long? = null
    private var before: Handling? = null
    private var now: Handling? = null

    /** The hands when the present piece of work began, and the ticks since a reload ended. */
    private var from: Handling? = null
    private var idle = 0

    fun advance(soldier: Soldier, wasLoading: Boolean, seated: Boolean, pouch: Vec3) {
        val held = soldier.gun
        if (held?.serial != gun) {
            gun = held?.serial
            now = held?.let(::atRest)
            from = now
        }
        before = now
        if (held == null) return
        val loading = loading(soldier)
        if (!seated && wasLoading != (loading != null)) {
            from = now
            idle = 0
        }
        val start = from!!
        now = when {
            seated -> reloading(held, Loading(ReloadStage.END, 1.0), start, pouch)
            loading != null -> reloading(held, loading, start, pouch)
            else -> returning(held, start, ++idle)
        }
        if (seated) {
            from = now
            idle = 0
        }
    }

    fun at(fraction: Double): Handling? {
        val to = now ?: return null
        val from = before ?: return to
        if (fraction >= 1.0) return to
        return Handling(
            left = mix(from.left, to.left, fraction),
            right = mix(from.right, to.right, fraction),
            // The box follows the palm all the way, also through the tick on which one box becomes the other.
            box = from.box?.let { box -> box.copy(at = mix(box.at, to.box!!.at, fraction)) },
            bolt = mix(from.bolt, to.bolt, fraction),
        )
    }
}

/** How far a box has to come straight out before it is free of the gun. A pistol's fills the whole grip. */
private fun boxDepth(weapon: Weapon) = if (weapon == Weapon.PISTOL) 0.11 else 0.06

/** The part of the middle stage that he spends on pulling the old box out. */
private const val PULL_SHARE = 0.15

internal fun atRest(gun: Gun): Handling {
    val sockets = SOCKETS.getValue(gun.weapon)
    return Handling(
        left = sockets.support!!.at,
        right = sockets.grip.at,
        box = if (gun.weapon.feed == Feed.CLOSED_BOLT) Box(sockets.feed!!, fresh = false, empty = gun.rounds == 0) else null,
        // The slide stays back after the last round and runs forward on the tick that brings new ones.
        bolt = if (gun.weapon == Weapon.PISTOL && gun.rounds == 0) 1.0 else 0.0,
    )
}

private fun reloading(gun: Gun, loading: Loading, from: Handling, pouch: Vec3) = when (gun.weapon.feed) {
    Feed.CLOSED_BOLT -> changeBox(gun, loading, from, pouch)
    else -> atRest(gun)
}

/** From the gun's edge to the palm on a seated box. The SMG's lies on its side, and only the pistol's foot sticks out. */
private fun boxGrip(weapon: Weapon) = when (weapon) {
    Weapon.SMG -> Vec3(-0.08, 0.0, 0.0)
    Weapon.PISTOL -> Vec3(0.0, -0.03, 0.0)
    else -> Vec3(0.0, -0.08, 0.0)
}

/**
 * The left hand takes the old box to the pouch and comes back with the new one. It never lets a box go, so a reload
 * that is given up always has one to put back.
 */
private fun changeBox(gun: Gun, loading: Loading, from: Handling, pouch: Vec3): Handling {
    val rest = atRest(gun)
    val well = SOCKETS.getValue(gun.weapon).feed!!
    val grip = boxGrip(gun.weapon)
    val seated = well + grip
    val clear = seated + grip.unit() * boxDepth(gun.weapon)
    val share = loading.share
    fun old(at: Vec3) = Box(at, fresh = false, empty = gun.rounds == 0)
    fun new(at: Vec3) = Box(at, fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START -> rest.copy(left = mix(from.left, seated, smooth(share)))
        ReloadStage.MID -> if (share < 0.5) {
            // He stops for a moment where the box comes free, so it never turns inside the well.
            val palm = if (share < PULL_SHARE) mix(seated, clear, smooth(share / PULL_SHARE))
            else mix(clear, pouch, smooth((share - PULL_SHARE) / (0.5 - PULL_SHARE)))
            rest.copy(left = palm, box = old(palm - grip))
        } else {
            val palm = mix(pouch, clear, smooth(share * 2 - 1))
            rest.copy(left = palm, box = new(palm - grip))
        }
        // It goes in faster and faster, so it is plainly open until the tick that seats it.
        ReloadStage.END -> {
            val palm = mix(clear, seated, share * share)
            rest.copy(left = palm, box = new(if (share == 1.0) well else palm - grip))
        }
    }
}

/** The way home after a reload, whether it was finished or given up. */
private fun returning(gun: Gun, from: Handling, ticks: Int): Handling {
    val rest = atRest(gun)
    val well = SOCKETS.getValue(gun.weapon).feed!!
    val box = from.box
    if (box == null || box.at == well) return rest.copy(left = steps(ticks, from.left, rest.left to 4))

    val grip = boxGrip(gun.weapon)
    val seated = well + grip
    val out = grip.unit()
    val depth = boxDepth(gun.weapon)
    val way = from.left - seated
    val free = (way dot out) > depth || (way - out * (way dot out)).length > 0.001
    val left = if (free) steps(ticks, from.left, seated + out * depth to 4, seated to 2, rest.left to 3)
    else steps(ticks, from.left, seated to 2, rest.left to 3)
    return rest.copy(left = left, box = if (ticks >= if (free) 6 else 2) rest.box else box.copy(at = left - grip))
}

/** Goes to one place after another, each in its own number of ticks, so that every corner falls on a tick. */
private fun steps(ticks: Int, from: Vec3, vararg legs: Pair<Vec3, Int>): Vec3 {
    var at = from
    var left = ticks
    for ((to, takes) in legs) {
        if (left < takes) return mix(at, to, left.toDouble() / takes)
        left -= takes
        at = to
    }
    return at
}

internal fun smooth(share: Double) = share * share * (3 - 2 * share)
