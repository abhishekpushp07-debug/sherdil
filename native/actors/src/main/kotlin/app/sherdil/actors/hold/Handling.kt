package app.sherdil.actors.hold

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.rules.DT
import app.sherdil.rules.Feed
import app.sherdil.rules.Gun
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.Soldier
import app.sherdil.rules.Weapon
import kotlin.math.ceil
import kotlin.math.pow

/** Where both palms and the loose parts of the gun are, in the gun's own metres. A null part is out of sight. */
data class Handling(
    val left: Frame,
    val right: Vec3,

    /** How far the left hand has gone over from holding the gun to holding a part, from 0 to 1. */
    val grasp: Double = 0.0,
    val box: Box? = null,

    /** How far back the bolt, the slide or the pump is, from 0 for closed to 1. */
    val bolt: Double = 0.0,

    /** How far the feed cover of a belt gun stands open, from 0 to 1. */
    val lid: Double = 0.0,
)

/**
 * The one box, loose round or end of a belt in view, in the gun or in his left hand. It turns about the point that meets the feed socket. It is fresh
 * from the pouch until it has gone in. Empty means that the picture shows no round in it.
 */
data class Box(val place: Frame, val fresh: Boolean, val empty: Boolean) {
    val at get() = place.at
}

/**
 * A place on the way to the pouch: a point on the gun, then a share of the way from the gun's origin to the pouch. The
 * pouch rides on his chest and the gun does not, so where it is has to be asked at the moment of drawing.
 */
internal data class Reach(val at: Vec3, val pouch: Double = 0.0) {
    fun on(pouch: Vec3) = at + pouch * this.pouch
}

internal fun mix(a: Reach, b: Reach, share: Double) = Reach(mix(a.at, b.at, share), mix(a.pouch, b.pouch, share))
internal val POUCH_REACH = Reach(Vec3.ZERO, 1.0)

/** What the hands do on one tick. */
internal data class Work(
    val left: Reach,
    val grasp: Double = 0.0,

    /** Where the box, the round or the end of the belt is. */
    val part: Part,
    val fresh: Boolean = false,
    val empty: Boolean = false,

    /** The palm of the right hand, which leaves the grip only for the bolt. */
    val right: Vec3 = Vec3.ZERO,
    val bolt: Double = 0.0,
    val lid: Double = 0.0,
)

internal enum class Part { UNSEEN, IN_HAND, IN_GUN }

/** Follows one soldier's hands from tick to tick. Each piece of work starts where the hands really were. */
internal class HandWork {
    private var gun: Gun? = null
    private var before: Work? = null
    private var now: Work? = null

    /** The hands when the present piece of work began, and the ticks since a reload ended. */
    private var from: Work? = null
    private var idle = 0
    private var wasSeated = false

    private var dipBefore = 0.0
    private var dipNow = 0.0

    fun advance(soldier: Soldier, wasLoading: Boolean, seated: Boolean, shot: Boolean) {
        val held = soldier.gun
        if (held?.serial != gun?.serial) {
            now = held?.let(::atWork)
            from = now
        }
        gun = held
        before = now
        dipBefore = dipNow
        val loading = loading(soldier)
        if (held == null) {
            dipNow = 0.0
            return
        }
        // He feeds single rounds with the gun up, because the rules may fire as soon as one is in.
        val down = loading != null && held.weapon.feed != Feed.PER_ROUND
        dipNow = (dipNow + if (down) DIP_STEP else -1 / (settleTicks(held.weapon) - 1.0)).coerceIn(0.0, 1.0)
        if (!seated && !wasSeated && wasLoading != (loading != null)) {
            // An old belt that he had just taken hold of stays in the tray.
            if (held.weapon.feed == Feed.BELT && now!!.part == Part.IN_HAND) before = now!!.copy(part = atWork(held).part)
            from = before
            idle = 0
        }
        // After a shot he closes his hand round a loose round, because he needs that hand on the gun again within a tenth of a second.
        val single = held.weapon.feed == Feed.PER_ROUND
        if (shot && single) {
            val rest = atWork(held)
            from = before!!.copy(part = rest.part, right = Vec3.ZERO, bolt = rest.bolt)
            idle = 0
        }
        val start = from!!
        val next = when {
            seated -> reloading(held, Loading(ReloadStage.END, 1.0), start)
            loading != null -> reloading(held, loading, start)
            else -> returning(held, start, ++idle)
        }
        // A gun never fires with its action open or without his hand on the grip. Nobody knows of a shot before it leaves.
        now = if (shot) next.copy(right = Vec3.ZERO, bolt = atWork(held).bolt, lid = 0.0) else next
        if (seated || shot && !single) {
            // A round that is in the gun is no longer in his hand.
            from = if (seated) now!!.copy(part = atWork(held).part) else now
            idle = 0
        }
        wasSeated = seated
    }

    /** How far the gun has come down from his eye to be loaded, from 0 to 1. */
    fun dip(fraction: Double) = smooth(mix(dipBefore, dipNow, fraction))

    fun at(pouch: Vec3, fraction: Double): Handling? {
        val to = now ?: return null
        val from = before ?: to
        val work = when {
            fraction <= 0.0 -> from
            fraction >= 1.0 -> to
            else -> from.copy(
                left = mix(from.left, to.left, fraction),
                grasp = mix(from.grasp, to.grasp, fraction),
                part = between(from.part, to.part),
                right = mix(from.right, to.right, fraction),
                bolt = mix(from.bolt, to.bolt, fraction),
                lid = mix(from.lid, to.lid, fraction),
            )
        }
        return place(gun!!.weapon, work, pouch)
    }
}

/** On its way in or out a part goes with the palm, also through the tick on which it seats. */
private fun between(from: Part, to: Part) = when {
    from == Part.IN_GUN && to == Part.UNSEEN -> from
    from == Part.UNSEEN || to == Part.UNSEEN -> Part.UNSEEN
    from == Part.IN_HAND || to == Part.IN_HAND -> Part.IN_HAND
    else -> Part.IN_GUN
}

/** The gun comes down in a third of a second. It is back at his eye a tick before he can have settled. */
private const val DIP_STEP = 0.1

private fun settleTicks(weapon: Weapon) = ceil(weapon.settle / DT)

/** How far a box has to come straight out before it is free of the gun. A pistol's fills the whole grip. */
private fun boxDepth(weapon: Weapon) = if (weapon == Weapon.PISTOL) 0.13 else 0.06

/** The part of the middle stage that he spends on pulling the old box out. */
private const val PULL_SHARE = 0.15

/** The push home begins this much farther from the well than the box needs, in metres, so the hand keeps moving. */
private const val RUN_UP = 0.04

/** The parts by which he has changed boxes in the pouch, and has drawn the new one up and out of it. */
private const val CHANGE_SHARE = 0.42
private const val DRAWN_SHARE = 0.55
internal val DRAWN = Reach(Vec3(0.0, 0.05, -0.06), 1.0)

/** The AK's box hangs on a catch at its front, so its foot swings ahead by this many degrees as it comes out. At the pouch it hangs straight again. */
private const val ROCK = 25.0

/** The left hand on what it carries. Upright boxes, cartridges and belts: fingers ahead round it, thumb up. */
private fun partHold(weapon: Weapon) = when (weapon) {
    // The box lies on its side, so he takes it from behind and above.
    Weapon.SMG -> turnX(65.0) * Quat.ofAxes(-Vec3.UP, Vec3.RIGHT, -Vec3.FORWARD)
    // A shell goes in from below, on an open palm.
    Weapon.SHOTGUN, Weapon.UBGL -> SOCKETS.getValue(weapon).support!!.turn
    // The work is on top of these guns, so the fingers point up to it.
    Weapon.SNIPER, Weapon.LMG -> UPRIGHT * turnX(25.0)
    else -> UPRIGHT
}
private val UPRIGHT = turnY(-20.0)

/** Puts the hands and the part where they are drawn. */
private fun place(weapon: Weapon, work: Work, pouch: Vec3): Handling {
    val sockets = SOCKETS.getValue(weapon)
    val palm = work.left.on(pouch)
    val grip = partGrip(weapon)
    val well = sockets.feed!!
    // On its way to the pouch a part comes upright, and his wrist with it, whichever way it sits in the gun.
    val atPouch = if (weapon == Weapon.PISTOL) turnX(-PISTOL_UP) * UPRIGHT else UPRIGHT
    val upright = slerp(Quat.IDENTITY, atPouch * partHold(weapon).inverse(), work.left.pouch)
    val top = if (work.part == Part.IN_HAND) palm - upright * grip else well
    val out = ((top - well) dot grip.unit()) / boxDepth(weapon)
    val rock = if (weapon == Weapon.AK && work.part == Part.IN_HAND) turnX(ROCK * out.coerceIn(0.0, 1.0) * (1 - work.left.pouch)) else Quat.IDENTITY
    return Handling(
        left = Frame(palm + (rock * grip - grip), slerp(sockets.support!!.turn, rock * upright * partHold(weapon), work.grasp)),
        right = work.right,
        grasp = work.grasp,
        box = if (work.part == Part.UNSEEN) null else Box(Frame(top, rock * upright), work.fresh, work.empty),
        bolt = work.bolt,
        lid = work.lid,
    )
}

internal fun atRest(weapon: Weapon) = SOCKETS.getValue(weapon).let { Handling(it.support!!, it.grip.at) }

internal fun atWork(gun: Gun) = Work(
    left = Reach(SOCKETS.getValue(gun.weapon).support!!.at),
    part = when (gun.weapon.feed) {
        Feed.CLOSED_BOLT -> Part.IN_GUN
        Feed.BELT -> if (gun.rounds > 0) Part.IN_GUN else Part.UNSEEN
        // Rounds in a tube, under a bolt or in a barrel are out of sight.
        else -> Part.UNSEEN
    },
    empty = gun.rounds == 0,
    // The slide stays back after the last round and runs forward on the tick that brings new ones.
    bolt = if (gun.weapon == Weapon.PISTOL && gun.rounds == 0) 1.0 else 0.0,
)

private fun reloading(gun: Gun, loading: Loading, from: Work) = when (gun.weapon.feed) {
    Feed.CLOSED_BOLT -> changeBox(gun, loading, from)
    Feed.PER_ROUND -> if (gun.weapon == Weapon.SNIPER) feedBolt(gun, loading, from) else feedShell(gun, loading, from)
    // The rocket comes in from behind him, which no pose does yet.
    Feed.WHOLE -> if (gun.weapon == Weapon.UBGL) feedShell(gun, loading, from) else atWork(gun)
    Feed.BELT -> layBelt(gun, loading, from)
}

/** From a part to the palm that holds it. The SMG's box lies on its side, and only the foot of the pistol's sticks out. */
internal fun partGrip(weapon: Weapon) = when (weapon) {
    Weapon.SMG -> Vec3(-0.08, 0.0, 0.0)
    Weapon.PISTOL -> Vec3(0.0, -0.03, 0.0)
    Weapon.SHOTGUN, Weapon.UBGL -> Vec3(0.0, -0.035, 0.0)
    Weapon.SNIPER -> Vec3(-0.05, 0.0, 0.0)
    Weapon.LMG -> Vec3(-0.07, 0.0, 0.0)
    else -> Vec3(0.0, -0.08, 0.0)
}

/**
 * The left hand takes the old box to the pouch and comes back with the new one. It never lets a box go, so a reload
 * that is given up always has one to put back.
 */
private fun changeBox(gun: Gun, loading: Loading, from: Work): Work {
    val rest = atWork(gun)
    val grip = partGrip(gun.weapon)
    val seated = SOCKETS.getValue(gun.weapon).feed!! + grip
    val clear = Reach(seated + grip.unit() * boxDepth(gun.weapon))
    val below = Reach(seated + grip.unit() * (boxDepth(gun.weapon) + RUN_UP))
    val share = loading.share
    val old = rest.copy(grasp = 1.0, part = Part.IN_HAND)
    val new = old.copy(fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START -> smooth(share).let { rest.copy(left = mix(from.left, Reach(seated), it), grasp = mix(from.grasp, 1.0, it)) }
        ReloadStage.MID -> when {
            // He stops for a moment where the box comes free, so it never turns inside the well.
            share < PULL_SHARE -> old.copy(left = mix(Reach(seated), clear, smooth(share / PULL_SHARE)))
            share < CHANGE_SHARE -> old.copy(left = mix(clear, POUCH_REACH, smooth((share - PULL_SHARE) / (CHANGE_SHARE - PULL_SHARE))))
            share < DRAWN_SHARE -> new.copy(left = mix(POUCH_REACH, DRAWN, smooth((share - CHANGE_SHARE) / (DRAWN_SHARE - CHANGE_SHARE))))
            // A steady carry that is still moving when it reaches the well, so the hand never hangs below it.
            else -> new.copy(left = mix(DRAWN, below, ((share - DRAWN_SHARE) / (1 - DRAWN_SHARE)).let { (it + smooth(it)) / 2 }))
        }
        // It goes in faster and faster, so it is plainly open until the tick that seats it.
        ReloadStage.END -> new.copy(left = mix(below, Reach(seated), share.pow(1.5)), part = if (share < 1.0) Part.IN_HAND else Part.IN_GUN)
    }
}

/** The way home after a reload, whether it was finished or given up. */
private fun returning(gun: Gun, from: Work, ticks: Int): Work {
    if (gun.weapon.feed == Feed.BELT) return leaveBelt(gun, from, ticks)
    if (gun.weapon.feed != Feed.CLOSED_BOLT) return leaving(gun, from, ticks)
    val rest = atWork(gun)
    if (from.part != Part.IN_HAND) return rest.copy(left = steps(ticks.toDouble(), from.left, rest.left to 4), grasp = from.grasp * (1 - ticks / 4.0).coerceAtLeast(0.0))

    val grip = partGrip(gun.weapon)
    val seated = SOCKETS.getValue(gun.weapon).feed!! + grip
    val clear = Reach(seated + grip.unit() * boxDepth(gun.weapon))
    val inside = from.left.pouch == 0.0 && (from.left.at - seated).length <= boxDepth(gun.weapon) + 1e-9
    val left = if (inside) steps(ticks.toDouble(), from.left, Reach(seated) to 2, rest.left to 3)
    else steps(ticks.toDouble(), from.left, clear to 4, Reach(seated) to 2, rest.left to 3)
    val seatedOn = if (inside) 2 else 6
    if (ticks < seatedOn) return from.copy(left = left, bolt = rest.bolt)
    return rest.copy(left = left, grasp = (1 - (ticks - seatedOn) / 3.0).coerceAtLeast(0.0))
}

/** Goes to one place after another, each in its own number of ticks, so that every corner falls on a tick. */
internal fun steps(at: Double, from: Reach, vararg legs: Pair<Reach, Int>): Reach {
    var start = from
    var left = at
    for ((to, takes) in legs) {
        if (left < takes) return mix(start, to, left / takes)
        left -= takes
        start = to
    }
    return start
}

internal fun smooth(share: Double) = share * share * (3 - 2 * share)
