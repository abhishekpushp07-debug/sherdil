package app.sherdil.actors.foe

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.clamp
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.minus
import app.sherdil.rules.times
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sqrt

/** Ticks from a jolt to its strongest moment, and after how many it is over. */
private const val KICK_PEAK = 1.2
private const val HIT_PEAK = 3.0
private const val KICK_TICKS = 12
private const val HIT_TICKS = 20

/** However many rounds hit him at once, they move him no further than this many times one full hit. */
private const val MOST = 1.2

/** One full hit tilts the trunk and the head so far, in degrees, pushes his hips so far, in metres, and drops the muzzle. */
private const val HIT_TILT = 13.0
private const val HIT_HEAD = 20.0
private const val HIT_PUSH = 0.04

/** His knees give by so many metres, which shows from the front too. */
private const val HIT_SINK = 0.06
private const val HIT_DIP = 18.0

/** The same for one round of a common rifle that leaves his gun. */
private const val KICK_TILT = 1.3
private const val KICK_PUSH = 0.007
private const val KICK_CLIMB = 1.1

/** How hard each gun pushes him, beside a common rifle. */
private val Weapon.push get() = when (this) {
    Weapon.KHUKRI -> 0.0
    Weapon.SMG -> 0.6
    Weapon.PISTOL, Weapon.CARBINE -> 0.8
    Weapon.LMG, Weapon.DMR, Weapon.UBGL -> 1.6
    Weapon.SNIPER, Weapon.ROCKET -> 3.0
    else -> 1.0
}

/** What all jolts do to him at one moment. The way is on the map, the lengths are shares of a full hit, or of a kick of a rifle. */
internal class Jolt(val east: Double, val south: Double, val head: Double, val kick: Double) {
    val hit = hypot(east, south)

    /** Degrees the muzzle goes up, before anything holds it down. */
    val climb get() = kick * KICK_CLIMB
    val dip get() = hit * HIT_DIP
}

/** Rounds that leave his gun and rounds that hit him. Each push depends only on its age, so a new one joins those that still run. */
internal class Jolts(private val id: Long) {
    private class Kick(val from: Double, val push: Double)
    private class Blow(val from: Double, val east: Double, val south: Double, val head: Double)

    private val kicks = ArrayList<Kick>()
    private val blows = ArrayList<Blow>()

    fun observe(world: World, foe: Foe, first: Boolean) {
        val tick = world.tick
        if (first) {
            kicks.clear()
            blows.clear()
        }
        kicks.removeAll { tick - it.from > KICK_TICKS + 1 }
        blows.removeAll { tick - it.from > HIT_TICKS + 1 }
        for (event in world.events) {
            // The round leaves on the line at the end of the tick, and only then the gun kicks.
            if (event is Event.Shot && event.who == id) kicks += Kick(tick.toDouble(), event.weapon.push)
            if (event is Event.Hit && event.target == id) {
                val way = event.at - event.from
                val metres = hypot(way.x, way.y)
                val away = if (metres < 1e-6) forward(foe.heading) * -1.0 else way * (1 / metres)
                val force = min(1.0, 0.55 + event.damage / 80)
                blows += Blow(tick - 1.0, away.x * force, away.y * force, if (event.head) 1.7 else 1.0)
            }
        }
    }

    /** Null when nothing moves him. The time is in ticks. */
    fun at(time: Double): Jolt? {
        if (kicks.isEmpty() && blows.isEmpty()) return null
        var kick = 0.0
        for (it in kicks) kick += it.push * push((time - it.from) / KICK_PEAK, KICK_TICKS / KICK_PEAK)
        var east = 0.0
        var south = 0.0
        var head = 1.0
        for (it in blows) {
            val now = shove((time - it.from) / HIT_PEAK, HIT_TICKS / HIT_PEAK)
            east += it.east * now
            south += it.south * now
            head += (it.head - 1) * now
        }
        val share = 1 / sqrt(1 + (east * east + south * south) / (MOST * MOST))
        return Jolt(east * share, south * share, min(head, 1.7), kick)
    }

    /** Rises at once to 1 and fades, and is gone at the end. */
    private fun push(age: Double, end: Double) = if (age <= 0 || age >= end) 0.0 else age * StrictMath.exp(1 - age) * (1 - age / end)

    /** The same for a heavy body, which takes a moment to give way. */
    private fun shove(age: Double, end: Double) = if (age <= 0 || age >= end) 0.0 else age * age * StrictMath.exp(2 - 2 * age) * (1 - age / end)
}

/** How his hips lean and where they go for a jolt, seen from the model. [aim] is the way his gun points. */
internal class Give(jolt: Jolt, aim: Vec3, toModel: Quat, share: Double) {
    private val hit = toModel * Vec3(jolt.east, 0.0, jolt.south)
    private val lean = (hit * HIT_TILT - aim * (jolt.kick * KICK_TILT)) * share
    private val nod = hit * (HIT_HEAD * jolt.head * share)
    val tilt = toward(lean)
    val push = ((hit * HIT_PUSH - aim * (jolt.kick * KICK_PUSH)) * share).let { it - Vec3.UP * (it.length * 0.4 + jolt.hit * HIT_SINK * share) }

    /** His head goes further than the trunk. Whatever his hands hold stays where it is. */
    fun nod(pose: Pose) {
        if (nod.length < 1e-6) return
        val half = toward(nod * 0.5)
        for (bone in listOf(Bone.NECK, Bone.HEAD)) {
            val parent = pose.frame(bone.parent!!).turn
            pose[bone] = parent.inverse() * half * parent * pose[bone]
            pose.clamp(bone)
        }
    }

    /** Tips what stands upright over by so many degrees. */
    private fun toward(way: Vec3) = Quat.ofRotationVector((Vec3.UP cross way) * Math.toRadians(1.0))
}
