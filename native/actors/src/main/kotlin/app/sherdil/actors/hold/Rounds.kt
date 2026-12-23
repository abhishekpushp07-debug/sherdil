package app.sherdil.actors.hold

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.turnX
import app.sherdil.rules.Gun
import app.sherdil.rules.ReloadStage
import kotlin.math.pow

/** Starts gently and is still moving at the end, for a hand that goes on into the next piece of work. */
private fun starting(share: Double) = (share + share * share * (2 - share)) / 2

/** The left hand on its way to the pouch. */
private fun Work.reaching(from: Work, share: Double) = copy(left = mix(from.left, POUCH_REACH, (share + smooth(share)) / 2), grasp = mix(from.grasp, 1.0, share))

/** A shotgun's first stage lasts five ticks, which is short for the way to the pouch, so he takes a part of the next one too. */
private const val REACHED = 0.75
private const val AT_SHELLS = 0.25

/** One shell from the pouch to the port, for a gun that takes them one by one or has one barrel to fill. */
internal fun feedShell(gun: Gun, loading: Loading, from: Work): Work {
    val rest = atWork(gun)
    val port = SOCKETS.getValue(gun.weapon).feed!! + partGrip(gun.weapon)
    val below = Reach(port + Vec3(0.0, -0.06, 0.02))
    val share = loading.share
    val shell = rest.copy(grasp = 1.0, part = Part.IN_HAND, fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START -> rest.reaching(from, share * REACHED)
        ReloadStage.MID -> if (share < AT_SHELLS) rest.reaching(from, REACHED + (1 - REACHED) * share / AT_SHELLS)
        else shell.copy(left = mix(POUCH_REACH, below, starting((share - AT_SHELLS) / (1 - AT_SHELLS))))
        ReloadStage.END -> shell.copy(left = mix(below, Reach(port), share))
    }
}

/** How far the bolt is drawn back, in metres. The hand goes with it. */
const val BOLT_TRAVEL = 0.08

/** The right palm on the knob of the bolt. */
private fun knob(gun: Gun, back: Double) = SOCKETS.getValue(gun.weapon).bolt!! + Vec3(0.015, 0.0, BOLT_TRAVEL * back)

/** The part of the first stage in which his right hand goes to the bolt, and of the middle one that brings the cartridge over the open action. */
private const val ON_BOLT = 0.4
private const val OVER = 0.75

/** The right hand opens the bolt while the left one fetches a cartridge, and closes it behind the cartridge. */
internal fun feedBolt(gun: Gun, loading: Loading, from: Work): Work {
    val port = SOCKETS.getValue(gun.weapon).feed!! + partGrip(gun.weapon)
    val over = Reach(port + Vec3(-0.02, 0.05, 0.02))
    val share = loading.share
    val open = atWork(gun).copy(right = knob(gun, 1.0), bolt = 1.0, grasp = 1.0, fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START -> {
            val pulled = if (share < ON_BOLT) 0.0 else smooth((share - ON_BOLT) / (1 - ON_BOLT))
            open.reaching(from, share).copy(
                right = if (share < ON_BOLT) mix(from.right, knob(gun, 0.0), smooth(share / ON_BOLT)) else knob(gun, pulled),
                bolt = pulled,
            )
        }
        ReloadStage.MID -> open.copy(
            part = Part.IN_HAND,
            left = if (share < OVER) mix(POUCH_REACH, over, starting(share / OVER)) else mix(over, Reach(port), (share - OVER) / (1 - OVER)),
        )
        // The cartridge lies in the action until the bolt has gone home over it.
        ReloadStage.END -> open.copy(
            left = mix(Reach(port), Reach(port + Vec3(-0.05, -0.05, 0.0)), smooth(share)),
            right = knob(gun, 1 - share), bolt = 1 - share, part = if (share < 1.0) Part.IN_GUN else Part.UNSEEN,
        )
    }
}

/** The feed cover turns on its front end, this many degrees when it stands open. */
private const val LID_OPENS = 70.0

/** Where the feed cover hangs: the upper front edge of the receiver, seen from the middle of the belt in the tray. */
private val LID_HINGE = Vec3(0.0, -0.01, -0.05)

/** The end he lifts, seen from the hinge. Shut, the cover lies on top of the belt. */
val LID_END = Vec3(0.0, 0.0175, 0.15)

/** The feed cover about its hinge, in the gun's own metres. */
fun lidHinge(feed: Vec3, open: Double) = Frame(feed + LID_HINGE, turnX(-LID_OPENS * open))

/** When each piece of the work on a belt ends, as a share of its stage. */
private const val AT_LID = 0.45
private const val TRAY_CHECKED = 0.4
private const val AT_POUCH = 0.6
private const val BELT_DRAWN = 0.68
private const val BELT_OVER = 0.88
private const val BACK_AT_LID = 0.4

/**
 * The left hand opens the cover and feels along the tray, takes out what is left of the old belt, lays the new one in
 * and closes the cover. Until the middle, while the rules can still give it up, the old belt stays where it is.
 */
internal fun layBelt(gun: Gun, loading: Loading, from: Work): Work {
    val rest = atWork(gun)
    val feed = SOCKETS.getValue(gun.weapon).feed!!
    val tray = Reach(feed + partGrip(gun.weapon))
    val back = Reach(tray.at + Vec3(0.0, 0.01, 0.07))
    val over = Reach(tray.at + Vec3(-0.03, 0.06, 0.0))
    val share = loading.share
    fun onLid(open: Double) = Reach(lidHinge(feed, open) * LID_END + Vec3(-0.03, 0.01, 0.0))
    fun part(from: Double, to: Double) = (share - from) / (to - from)
    val open = rest.copy(grasp = 1.0, lid = 1.0)
    val old = if (rest.part == Part.UNSEEN) open else open.copy(part = Part.IN_HAND)
    val new = open.copy(part = Part.IN_HAND, fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START ->
            if (share < AT_LID) smooth(share / AT_LID).let { rest.copy(left = mix(from.left, onLid(from.lid), it), grasp = mix(from.grasp, 1.0, it), lid = from.lid) }
            else mix(from.lid, 1.0, part(AT_LID, 1.0)).let { open.copy(left = onLid(it), lid = it) }
        ReloadStage.MID -> when {
            share < TRAY_CHECKED / 2 -> open.copy(left = mix(onLid(1.0), back, part(0.0, TRAY_CHECKED / 2)))
            share < TRAY_CHECKED -> open.copy(left = mix(back, tray, part(TRAY_CHECKED / 2, TRAY_CHECKED)))
            share < AT_POUCH -> old.copy(left = mix(tray, POUCH_REACH, smooth(part(TRAY_CHECKED, AT_POUCH))))
            share < BELT_DRAWN -> new.copy(left = mix(POUCH_REACH, DRAWN, smooth(part(AT_POUCH, BELT_DRAWN))))
            share < BELT_OVER -> new.copy(left = mix(DRAWN, over, part(BELT_DRAWN, BELT_OVER).let { (it + smooth(it)) / 2 }))
            else -> new.copy(left = mix(over, tray, part(BELT_OVER, 1.0)))
        }
        ReloadStage.END -> new.copy(part = Part.IN_GUN).let { laid ->
            if (share < BACK_AT_LID) laid.copy(left = mix(tray, onLid(1.0), smooth(share / BACK_AT_LID)))
            else (1 - part(BACK_AT_LID, 1.0).pow(1.5)).let { laid.copy(left = onLid(it), lid = it) }
        }
    }
}

/**
 * The way home from loose rounds, whether he has finished or was stopped. From the gun it takes three ticks, a tenth of
 * a second, and from the pouch five. What he has in his hand stays there until the hand closes on the gun again.
 *
 * A cover that stood open when he was stopped stays open until he loads or fires.
 */
internal fun leaving(gun: Gun, from: Work, ticks: Int): Work {
    val rest = atWork(gun)
    val whole = if (from.left.pouch > 0.3) 5 else 3
    val home = (ticks.toDouble() / whole).coerceAtMost(1.0)
    // An open bolt goes home under his hand before the hand lets go.
    val closed = if (from.bolt == 0.0) 0 else 3
    val bolt = if (ticks < closed) from.bolt * (1 - ticks / 3.0) else 0.0
    return rest.copy(
        left = if (home < 1.0) mix(from.left, rest.left, home) else rest.left, grasp = from.grasp * (1 - home),
        right = when {
            ticks < closed -> mix(from.right, knob(gun, 0.0), ticks / 3.0)
            else -> mix(if (closed == 0) from.right else knob(gun, 0.0), rest.right, ((ticks - closed) / 3.0).coerceAtMost(1.0))
        },
        bolt = bolt,
        lid = from.lid,
        part = if (from.part == Part.IN_HAND && home < 1.0) Part.IN_HAND else rest.part,
        fresh = from.fresh, empty = rest.empty && from.part != Part.IN_HAND,
    )
}
