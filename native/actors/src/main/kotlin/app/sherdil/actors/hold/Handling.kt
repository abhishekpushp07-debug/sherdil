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

    /** The box that is in the gun, or that he is taking away from it. It is measured where it meets the feed socket. */
    val oldBox: Vec3? = null,

    /** The box that he is bringing. Once it is in, it is the old one. */
    val newBox: Vec3? = null,

    /** How far back the bolt, the slide or the pump is, from 0 for closed to 1. */
    val bolt: Double = 0.0,
)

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
        fun part(a: Vec3?, b: Vec3?) = if (a == null || b == null) a else mix(a, b, fraction)
        return Handling(
            left = mix(from.left, to.left, fraction),
            right = mix(from.right, to.right, fraction),
            oldBox = part(from.oldBox, to.oldBox),
            newBox = part(from.newBox, to.newBox),
            bolt = mix(from.bolt, to.bolt, fraction),
        )
    }
}

/** How long the left hand needs to come home, and how long when it first has to put a box back. */
private const val HOME_TICKS = 4
private const val PUT_BACK_TICKS = 8

/** How far a box stops short of the gun before the last push. */
private const val SHORT_OF_SEAT = 0.06

internal fun atRest(gun: Gun): Handling {
    val sockets = SOCKETS.getValue(gun.weapon)
    return Handling(
        left = sockets.support!!,
        right = sockets.grip,
        oldBox = sockets.feed.takeIf { gun.weapon.feed == Feed.CLOSED_BOLT },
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
    val clear = seated + grip * (SHORT_OF_SEAT / grip.length)
    val share = loading.share
    return when (loading.stage) {
        ReloadStage.START -> rest.copy(left = mix(from.left, seated, smooth(share)))
        ReloadStage.MID -> if (share < 0.5) {
            val palm = along(smooth(share * 2), seated, clear, pouch)
            rest.copy(left = palm, oldBox = palm - grip)
        } else {
            val palm = mix(pouch, clear, smooth(share * 2 - 1))
            rest.copy(left = palm, oldBox = null, newBox = palm - grip)
        }
        // It goes in faster and faster, so it is plainly open until the tick that seats it.
        ReloadStage.END -> {
            val palm = mix(clear, seated, share * share)
            rest.copy(left = palm, oldBox = null, newBox = if (share == 1.0) well else palm - grip)
        }
    }
}

/** The way home after a reload, whether it was finished or given up. */
private fun returning(gun: Gun, from: Handling, ticks: Int): Handling {
    val rest = atRest(gun)
    val well = SOCKETS.getValue(gun.weapon).feed!!
    val box = from.oldBox ?: from.newBox
    if (box == null || box == well) {
        return if (ticks >= HOME_TICKS) rest else rest.copy(left = mix(from.left, rest.left, ticks / HOME_TICKS.toDouble()))
    }
    if (ticks >= PUT_BACK_TICKS) return rest
    val grip = boxGrip(gun.weapon)
    val seated = well + grip
    val back = (seated - from.left).length
    val share = ticks / PUT_BACK_TICKS.toDouble()
    val isIn = share * (back + (rest.left - seated).length) >= back
    val left = along(share, from.left, seated, rest.left)
    return rest.copy(left = left, oldBox = if (isIn) well else left - grip)
}

/** The place this much of the way along a broken line, from 0 to 1. */
private fun along(share: Double, vararg line: Vec3): Vec3 {
    var left = share * line.asList().zipWithNext { a, b -> (b - a).length }.sum()
    for (i in 1 until line.size) {
        val leg = (line[i] - line[i - 1]).length
        if (left < leg) return mix(line[i - 1], line[i], left / leg)
        left -= leg
    }
    return line.last()
}

private fun smooth(share: Double) = share * share * (3 - 2 * share)
