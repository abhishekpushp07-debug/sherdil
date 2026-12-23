package app.sherdil.actors.foe

import app.sherdil.actors.hold.smooth
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Quat
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.slerp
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
private const val KICK_TICKS = 12

/** A hit takes so many ticks to bend him, holds him there until the second time, and lets go of him by the third. */
private const val HIT_BENDS = 3.7
private const val HIT_HOLDS = 6.0
private const val HIT_TICKS = 16.0

/** However many rounds hit him at once, they move him no further than this many times one full hit. */
private const val MOST = 0.9

/** One full hit tilts the trunk and the head so far, in degrees, pushes his hips so far, in metres, and drops the muzzle. */
private const val HIT_TILT = 15.0
private const val HIT_HEAD = 20.0
private const val HIT_PUSH = 0.06

/** One shoulder is knocked round by so many degrees. */
private const val HIT_TWIST = 25.0

/** His knees give by so many metres, which shows from the front too. */
private const val HIT_SINK = 0.155
private const val HIT_DIP = 30.0

/** The face of a man on his belly drops by so many degrees, and goes aside by this share of what it does when he stands. */
private const val HIT_DROP = 16.0
private const val ASIDE_FLAT = 0.6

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

/**
 * What all jolts do to him at one moment. The way is on the map, the lengths are shares of a full hit, or of a kick of a rifle. [hit] is how hard he is
 * struck from all sides together, so his knees give even where two rounds push against each other. [round] is 1 or -1 for the shoulder.
 */
internal class Jolt(val east: Double, val south: Double, val hit: Double, val head: Double, val kick: Double, private val round: Double) {
    /** Degrees the muzzle goes up, before anything holds it down. */
    val climb get() = kick * KICK_CLIMB
    val dip get() = hit * HIT_DIP

    /** Degrees his shoulders turn, to his left when positive. */
    val twist get() = hit * round * HIT_TWIST
}

/** Rounds that leave his gun and rounds that hit him. Each push depends only on its age, so a new one joins those that still run. */
internal class Jolts(private val id: Long) {
    private class Kick(val from: Double, val push: Double)
    private class Blow(val from: Double, val east: Double, val south: Double, val force: Double, val head: Double)

    private val kicks = ArrayList<Kick>()
    private val blows = ArrayList<Blow>()

    /** Which shoulder goes back. It stays the same while one hit follows another, or he would dance. */
    private var round = 1.0

    fun observe(world: World, foe: Foe, first: Boolean, aims: Boolean) {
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
                // With the gun at his shoulder his left side is ahead and can only be knocked back.
                if (blows.isEmpty()) round = if (aims || (tick + id) % 2 == 0L) 1.0 else -1.0
                blows += Blow(tick - 1.0, away.x * force, away.y * force, force, if (event.head) 1.7 else 1.0)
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
        var hit = 0.0
        var head = 1.0
        for (it in blows) {
            val now = shove(time - it.from)
            east += it.east * now
            south += it.south * now
            hit += it.force * now
            head += (it.head - 1) * now
        }
        val share = 1 / sqrt(1 + hit * hit / (MOST * MOST))
        return Jolt(east * share, south * share, hit * share, min(head, 1.7), kick, round)
    }

    /** Rises at once to 1 and fades, and is gone at the end. */
    private fun push(age: Double, end: Double) = if (age <= 0 || age >= end) 0.0 else age * StrictMath.exp(1 - age) * (1 - age / end)

    /** The same for a heavy body, which takes a moment to give way and another to find its feet. */
    private fun shove(age: Double) = smooth((age / HIT_BENDS).coerceIn(0.0, 1.0)) * (1 - smooth(((age - HIT_HOLDS) / (HIT_TICKS - HIT_HOLDS)).coerceIn(0.0, 1.0)))
}

/** How his hips lean and where they go for a jolt, seen from the model. [aim] is the way his gun points. In a crouch his knees have less to give, and [flat] on the ground
 * nothing gives way: his hips stay where they are, and his head and shoulders drop. */
internal class Give(jolt: Jolt, low: Double, private val aim: Vec3, toModel: Quat, private val flat: Double) {
    private val hit = toModel * Vec3(jolt.east, 0.0, jolt.south)
    private val lean = (hit * HIT_TILT - aim * (jolt.kick * KICK_TILT)) * (1 - flat)
    private val drop = jolt.hit * jolt.head * HIT_DROP
    private val nod = hit * (HIT_HEAD * jolt.head)
    val tilt = toward(lean)

    /** How far a round from ahead takes his cheek off the stock, from 0 to 1. */
    val off = (-(hit dot aim)).coerceIn(0.0, 0.8)
    val push = (hit * HIT_PUSH - aim * (jolt.kick * KICK_PUSH)).let { it - Vec3.UP * (it.length * 0.4 + jolt.hit * HIT_SINK * (1 - 0.5 * low)) } * (1 - flat)

    /** His head goes further than the trunk. Whatever his hands hold stays where it is. */
    fun nod(pose: Pose) {
        if (nod.length < 1e-6 && drop < 1e-6) return
        // On his belly his neck is bent back already, so his face goes down, and aside when the round comes from there.
        val down = Quat.ofRotationVector((aim cross Vec3.UP).unit() * Math.toRadians(-drop))
        pose.turnHead(if (flat <= 0) toward(nod) else slerp(toward(nod), down * toward((nod - aim * (nod dot aim)) * ASIDE_FLAT), flat))
    }

    /** Tips what stands upright over by so many degrees. */
    private fun toward(way: Vec3) = Quat.ofRotationVector((Vec3.UP cross way) * Math.toRadians(1.0))
}
