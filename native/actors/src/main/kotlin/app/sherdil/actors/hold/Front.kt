package app.sherdil.actors.hold

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Placement
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.mix
import app.sherdil.actors.rig.slerp
import app.sherdil.actors.rig.smooth
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.turnZ
import app.sherdil.rules.DT
import app.sherdil.rules.DUCK_TICKS
import app.sherdil.rules.Guard
import app.sherdil.rules.PEEK_TICKS
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.contains
import app.sherdil.rules.gap

/**
 * What keeps a man from holding his gun out. [ducked] goes from 0 to 1, where he is down behind cover.
 * At a [ready] of 1 he is about to fire, and then the barrel has to lie on the line of the round, wall or no wall. [height] gives how
 * high the ground or a wall is at a place of the model, or is null where nothing is near.
 * The room can change at once when he turns beside a wall, so [pace] says how far the gun has come by now. A foe never ducks in this way.
 */
class Front(val ducked: Double = 0.0, val ready: Double = 0.0, internal val pace: (Double) -> Double = { it }, val height: ((Vec3) -> Double)? = null) {
    companion object {
        val OPEN = Front()
    }
}

/** No gun reaches farther than this from his feet, in metres. */
private const val REACHES = 1.7

/** How high the ground and the cover round this man are, seen from his feet, or null when nothing can touch his gun. */
fun World.heights(placement: Placement): ((Vec3) -> Double)? {
    val feet = placement.feet
    val near = cover.filter { it.shape.gap(Vec2(feet.x, feet.z)) < REACHES }
    if (near.isEmpty() && terrain.level) return null
    val frame = placement.frame
    return { place ->
        val there = frame * place
        val at = Vec2(there.x, there.z)
        terrain.height(at) - feet.y + (near.filter { at in it.shape }.maxOfOrNull { it.kind.height.metres } ?: 0.0)
    }
}

/**
 * How far the soldier is down behind his cover. He is down on the tick that protects him. He begins to straighten his back
 * only when he is up, or his helmet would be over the edge before the rules show him, and is done before the first shot.
 * When a round is still due on his way down, he stays on the line until it has left.
 */
internal class Duck {
    private var before: Double? = null
    private var now = 0.0
    private var late = false
    private var gun: Long? = null
    private var rounds = 0
    private var kept = false

    fun advance(soldier: Soldier) {
        val fired = soldier.gun != null && soldier.gun?.serial == gun && soldier.gun!!.rounds < rounds
        gun = soldier.gun?.serial
        rounds = soldier.gun?.rounds ?: 0
        val shelter = soldier.shelter
        // The rules keep the old guard and count its ticks until the change is complete.
        val down = shelter != null && (shelter.guard == Guard.DUCKED) == (shelter.ticks == 0)
        // A round that could have left by now is one that the rules keep back, and it may never come.
        val fires = down && (fired || !kept && shelter!!.guard == Guard.PEEKING && soldier.firesWithin(DUCK_TICKS - 1 - shelter.ticks))
        kept = !fired && soldier.firesWithin(0)
        if (!down) late = false else if (fires) late = true
        val step = when {
            fired && down -> -1.0
            fires -> 0.0
            // A little early, so that his helmet is no higher than it has to be when the tick that protects him begins.
            down -> if (late) LATE else 1 / (DUCK_TICKS - 0.4)
            shelter != null && shelter.guard == Guard.DUCKED -> 0.0
            else -> -1.0 / (PEEK_TICKS - 1)
        }
        val first = before == null
        before = now
        now = (now + step).coerceIn(0.0, 1.0)
        if (first) {
            now = if (down) 1.0 else 0.0
            before = now
        }
    }

    fun at(fraction: Double) = mix(before ?: now, now, fraction)
}

/**
 * How far the gun is drawn in. It remembers what was drawn last, so that the gun never goes faster than a man can move it.
 * Asked twice for one moment it answers the same.
 */
internal class DrawnIn {
    private var at: Double? = null
    private var share = 0.0

    /** [now] counts ticks. */
    fun toward(wanted: Double, now: Double): Double {
        val most = at?.let { (now - it).coerceAtLeast(0.0) * PACE } ?: 1.0
        share += (wanted - share).coerceIn(-most, most)
        at = maxOf(now, at ?: now)
        return share
    }
}

/** So much of the duck he then makes up in a tick. */
private const val LATE = 1.0 / 4

/** A round due exactly at the end of a tick belongs to the next one. */
private const val HAIR = 1e-9

/** Whether a round leaves his gun in the next ticks. The rules let him settle and fire on until the tick on which he is down. */
private fun Soldier.firesWithin(ticks: Int) = aim.settledOn != null && aim.settle <= ticks && gun!!.let { it.rounds > 0 && it.cooldown < ticks * DT + if (ticks == 0) HAIR else -HAIR }

/** The middle between his shoulders, seen from the bone of his chest. */
private val SHOULDERS = Vec3(0.0, Bone.UPPER_ARM_R.rest.y, Bone.UPPER_ARM_R.rest.z) - Bone.CHEST.rest

/**
 * Close to his chest a gun needs the least room: a long one lies across him with the muzzle up to his left, below the
 * edge of the lowest cover, and a pistol points up. Found by a search over all guns, standing, crouched and ducked.
 */
internal fun Pose.close(weapon: Weapon, bearing: Double, ducked: Double): Frame {
    val facing = carried(weapon, bearing, ducked)
    val (at, turn) = when (weapon) {
        Weapon.PISTOL -> Vec3(0.11, -0.14, -0.14) to turnX(50.0)
        Weapon.KHUKRI -> Vec3(0.15, -0.16, -0.12) to turnY(86.0) * turnX(30.0)
        else -> (if (weapon == Weapon.SHOTGUN) Vec3(0.28, -0.27, -0.07) else Vec3(0.26, -0.28, -0.07)) to turnY(81.0) * turnX(32.0) * turnZ(6.5)
    }
    return Frame(frame(Bone.CHEST) * SHOULDERS + facing * at, facing * turn)
}

/** From this share of the way to his shot he no longer draws the gun in. */
private const val FREE = 0.3

/** So much of the way he draws a gun in or puts it out in a tick. */
private const val PACE = 0.25

/** Along the cover his hips point beside it, and what he holds goes with him, a long gun only a little or it would meet the wall. */
private fun Pose.carried(weapon: Weapon, bearing: Double, ducked: Double): Quat {
    val goes = when (weapon) {
        Weapon.PISTOL -> 1.0
        Weapon.KHUKRI -> 0.6
        // His left arm is too short for the tube when his hips point to the right.
        Weapon.ROCKET -> mix(0.05, 0.45, smooth(50.0, -50.0, bearing))
        else -> 0.15
    }
    return facing(bearing * (1 - smooth(ducked) * goes))
}

/** The hand beside the khukri, on its way from [out] to a place before his belly while he is down. */
internal fun Pose.freeHand(out: Frame, bearing: Double, ducked: Double): Frame {
    val facing = carried(Weapon.KHUKRI, bearing, ducked)
    return Frame(mix(out.at, frame(Bone.CHEST) * SHOULDERS + facing * Vec3(-0.13, -0.15, -0.18), smooth(ducked)), slerp(out.turn, facing * turnX(40.0), smooth(ducked)))
}

/** The gun stays this far above the ground or the edge of a wall and this far before the wall itself, in metres. */
private const val ABOVE = 0.05
private const val BEFORE = 0.05

/** He minds the room this far to both sides too, in degrees, because he may turn faster than he can draw a gun in. */
private val SIDES = listOf(0.0, -40.0, 40.0)

/** The search looks at so many places on the way and then halves the last step so often. */
private const val LOOKS = 8
private const val HALVES = 5

/** The points of a gun that meet something first: the line from the butt to the muzzle, a folded bipod under the barrel and the end of the box. */
private val OUTLINES: Map<Weapon, List<Vec3>> = Weapon.entries.associateWith { weapon ->
    val sockets = if (weapon == Weapon.UBGL) HOST else SOCKETS.getValue(weapon)
    val line = (0..6).map { mix(sockets.butt ?: Vec3.ZERO, sockets.muzzle, it / 6.0) }
    val under = line.takeLast(3).map { it + Vec3(0.0, -0.07, 0.0) }
    val box = sockets.feed?.let { feed -> listOf(Vec3(0.0, -0.20, 0.0), Vec3(0.0, -0.18, -0.09), Vec3(-0.08, -0.12, -0.05), Vec3(0.08, -0.12, -0.05)).map { feed + it } }
    line + if (weapon == Weapon.PISTOL) emptyList() else under + box.orEmpty()
}

/**
 * The gun on its way from [out], where he would hold it in the open, to [close]. He draws it in only as far as the room
 * asks for, and once he is [ready] not at all. There has to be room for the gun at [loading] too, where he sinks it to be loaded.
 */
internal fun Front.fit(weapon: Weapon, out: Frame, close: Frame, facing: Quat, loading: Frame = out): Frame {
    fun way(from: Frame, share: Double) = Frame(mix(from.at, close.at, share), slerp(from.turn, close.turn, share))
    // The gun comes in first and his back follows, or the barrel would go down through the edge.
    val least = 1 - (1 - ducked) * (1 - ducked)
    val most = 1 - smooth(FREE, 1.0, ready * (1 - ducked))
    val height = height
    val wanted = if (height == null) 0.0 else {
        val turns = SIDES.map { turnY(it) to turnY(it) * facing * Vec3.FORWARD * BEFORE }
        fun clear(share: Double): Boolean {
            val guns = setOf(way(out, share), way(loading, share))
            return guns.all { gun -> OUTLINES.getValue(weapon).all { point ->
                val from = gun * point - close.at
                turns.all { (turn, ahead) -> val p = close.at + turn * from; maxOf(height(p), height(p + ahead)) + ABOVE < p.y }
            } }
        }
        // No farther than he has to. With no room anywhere it is best at his chest.
        val free = (0..LOOKS).firstOrNull { clear(it.toDouble() / LOOKS) } ?: LOOKS
        if (free == 0) 0.0 else edge(free.toDouble() / LOOKS, ::clear)
    }
    val share = maxOf(least, minOf(pace(wanted), most))
    return if (share == 0.0) out else way(out, share)
}

/** Where on the step before [open] the way gets free. */
private fun edge(open: Double, clear: (Double) -> Boolean): Double {
    var shut = open - 1.0 / LOOKS
    var free = open
    repeat(HALVES) { ((shut + free) / 2).let { if (clear(it)) free = it else shut = it } }
    return free
}
