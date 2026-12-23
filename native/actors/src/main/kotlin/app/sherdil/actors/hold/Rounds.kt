package app.sherdil.actors.hold

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.turnX
import app.sherdil.rules.Gun
import app.sherdil.rules.ReloadStage
import kotlin.math.ceil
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

/** The part of the first stage in which his right hand goes to the bolt, and of the middle one that bring the cartridge over the open action and lay it in. */
private const val ON_BOLT = 0.4
private const val OVER = 0.75
private const val LAID_IN = 0.9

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
            left = if (share < OVER) mix(POUCH_REACH, over, starting(share / OVER)) else mix(over, Reach(port), ((share - OVER) / (LAID_IN - OVER)).coerceAtMost(1.0)),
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

/** The left palm on the lifted end of the cover. */
private fun onLid(feed: Vec3, open: Double) = Reach(lidHinge(feed, open) * LID_END + Vec3(-0.03, 0.01, 0.0))

/** Between the fore-end below and the cover on top his hand goes out to the left, round the gun and the belt. From the feed. */
private val ROUND_IT = Vec3(-0.17, 0.02, -0.06)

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
    fun onLid(open: Double) = onLid(feed, open)
    fun part(from: Double, to: Double) = (share - from) / (to - from)
    val open = rest.copy(grasp = 1.0, lid = 1.0)
    val old = if (rest.part == Part.UNSEEN) open else open.copy(part = Part.IN_HAND)
    val new = open.copy(part = Part.IN_HAND, fresh = true, empty = false)
    return when (loading.stage) {
        ReloadStage.START ->
            if (share < AT_LID) (share / AT_LID).let { rest.copy(left = steps(it * 2, from.left, Reach(feed + ROUND_IT) to 1, onLid(from.lid) to 1), grasp = mix(from.grasp, 1.0, it), lid = from.lid) }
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

/** Ticks from the gun back to the pouch. */
private const val PUT_BACK = 5

/** Ticks to the fore-end from the port and from the pouch. A shot takes the first of them, and its kick moves the gun as well. */
private const val FROM_PORT = 4
private const val FROM_POUCH = 7

/**
 * The way home from loose rounds, whether he has finished or was stopped. The nearer his hand is to the pouch, the longer
 * it takes. A round he has in his hand goes back to the pouch first, if he has not fired.
 */
internal fun leaving(gun: Gun, from: Work, ticks: Int): Work {
    val rest = atWork(gun)
    val holds = from.part == Part.IN_HAND
    val putBack = if (holds) ceil(PUT_BACK * (1 - from.left.pouch)).toInt().coerceAtLeast(1) else 0
    val start = if (holds) POUCH_REACH else from.left
    val home = ((ticks - putBack) / ceil(mix(FROM_PORT.toDouble(), FROM_POUCH.toDouble(), start.pouch))).coerceIn(0.0, 1.0)
    // An open bolt goes home under his hand before the hand lets go.
    val closed = if (from.bolt == 0.0) 0 else 3
    val bolt = if (ticks < closed) from.bolt * (1 - ticks / 3.0) else 0.0
    return rest.copy(
        left = when {
            ticks < putBack -> mix(from.left, start, ticks.toDouble() / putBack)
            home < 1.0 -> mix(start, rest.left, (home + smooth(home)) / 2)
            else -> rest.left
        },
        grasp = from.grasp * (1 - home),
        right = when {
            ticks < closed -> mix(from.right, knob(gun, 0.0), ticks / 3.0)
            else -> mix(if (closed == 0) from.right else knob(gun, 0.0), rest.right, ((ticks - closed) / 3.0).coerceAtMost(1.0))
        },
        bolt = bolt,
        part = if (ticks < putBack) Part.IN_HAND else rest.part,
        fresh = from.fresh, empty = rest.empty && ticks >= putBack,
    )
}

/** Ticks from his work in the gun back to the end of the cover, to shut it, and for each half of the way round the gun. */
private const val BACK_ON_LID = 4
private const val SHUTS = 5
private const val HALF_ROUND = 3

/** The way home from a belt. If the cover is up because he was stopped, he shuts it first. */
internal fun leaveBelt(gun: Gun, from: Work, ticks: Int): Work {
    val rest = atWork(gun)
    val feed = SOCKETS.getValue(gun.weapon).feed!!
    val shut = if (from.lid > 0.0) BACK_ON_LID + SHUTS else 0
    val lid = if (shut == 0) 0.0 else from.lid * (1 - (ticks - BACK_ON_LID).toDouble() / SHUTS).coerceIn(0.0, 1.0)
    val after = if (shut > 0) onLid(feed, 0.0) else from.left
    // From the first half of the way out nothing is between his hand and the fore-end.
    val round = if (from.left.at.z < feed.z + ROUND_IT.z) 0 else HALF_ROUND
    return rest.copy(
        left = when {
            ticks < shut && ticks < BACK_ON_LID -> mix(from.left, onLid(feed, from.lid), ticks.toDouble() / BACK_ON_LID)
            ticks < shut -> onLid(feed, lid)
            else -> steps((ticks - shut).toDouble(), after, (if (round == 0) after else Reach(feed + ROUND_IT)) to round, rest.left to HALF_ROUND)
        },
        grasp = from.grasp * (1 - (ticks - shut).toDouble() / (round + HALF_ROUND)).coerceIn(0.0, 1.0),
        lid = lid,
        fresh = from.fresh,
    )
}
