package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.*
import kotlin.math.atan2
import kotlin.math.roundToInt

/** A visible warning drives the movement. Merely aiming, a hidden cue or a
 * restored pending act with no known start time cannot start a new wind-up. */
internal class GuardTell {
    private var onset = -1L
    private var span = 0
    private var style = Brace.RIFLE
    private var weight = .0
    private var ready = 1.0
    private var shotAt = -1L
    private var shotPitch: Double? = null
    private var kick = .0
    private var returning = .0

    // Degrees at the waist. The pistol comes out to the side, the rifleman
    // rises and leans around cover, and the runner pitches into his next step.
    private enum class Brace(val forward: Double, val side: Double, val settle: Double) {
        PISTOL(2.0, 11.0, .74),
        RIFLE(-8.0, -9.0, .85),
        RUSH(14.0, -3.0, .64),
    }

    fun observe(world: World, id: Long) {
        weight = .0
        ready = 1.0
        kick = .0
        returning = .0
        if (onset < 0 && shotAt < 0 && world.events.none {
                it is Tell && it.who == id || it is Event.Shot && it.who == id
            }) return
        val foe = world.foe(id)
        if (foe == null || !foe.hostile || id !in world.visible) {
            onset = -1L
            shotAt = -1L
            return
        }
        for (event in world.events) {
            if (event is Event.Shot && event.who == id) {
                // Preserve the bore on the shot tick. A blind round must not
                // disclose the elevation of a player he cannot see.
                shotAt = world.tick
                shotPitch = if (foe.aiming) sightPitch(world, foe) else null
                onset = -1L
                return
            }
            if (event !is Tell || event.who != id) continue
            shotAt = -1L
            if (event.act != Act.SHOT && event.act != Act.BURST && event.act != Act.LONGBURST) {
                onset = -1L
                return
            }
            onset = world.tick
            span = (event.seconds * TICKS_PER_SECOND).roundToInt()
            style = when {
                foe.kind == FoeKind.DHAAVA -> Brace.RUSH
                foe.kind.weapon == Weapon.PISTOL -> Brace.PISTOL
                else -> Brace.RIFLE
            }
        }
        if (shotAt >= 0) {
            val age = world.tick - shotAt
            if (age !in 1L..9L) {
                shotAt = -1L
                return
            }
            val climb = when (foe.kind.weapon) {
                Weapon.PISTOL -> 3.2
                Weapon.SMG -> 1.2
                else -> 2.0
            }
            kick = climb * when (age) { 1L -> 1.0; 2L -> .27; else -> .0 }
            if (shotPitch != null) returning = 1.0 - smooth(2.0, 10.0, age.toDouble())
            return
        }
        if (!Minds.of(world)[foe].telling) {
            onset = -1L
            return
        }
        val elapsed = world.tick - onset
        if (onset < 0 || elapsed < 0 || elapsed >= span) return
        val t = (elapsed + 1.0) / span
        ready = smooth(.0, style.settle, t)
        weight = smooth(.0, .36, t) * (1.0 - smooth(.36, style.settle, t))
    }

    fun level(aiming: Boolean, alert: Boolean): Double {
        if (aiming) return .5 + .5 * ready
        return mix(if (alert) .5 else .0, 1.0, returning)
    }

    private fun sightPitch(world: World, foe: Foe): Double {
        val man = world.soldier
        val rise = snowHeight(man.pos.y) + man.eyes - snowHeight(foe.pos.y) - foe.eyes
        return Math.toDegrees(atan2(rise, distance(foe.pos, man.pos)))
    }

    /** A pistol has no stock. The hands lower its sights with the pitch. */
    fun pitch(world: World, foe: Foe, raised: Double): Double {
        val pistol = foe.kind.weapon == Weapon.PISTOL
        if (foe.aiming) return mix(if (pistol) -12.0 else .0, sightPitch(world, foe), ready)
        val lowered = if (pistol) -24.0 * (1.0 - raised) else .0
        return lowered + (shotPitch ?: .0) * returning
    }

    /** Keep feet planted. Both palms and the weapon follow the chest as one. */
    fun brace(base: Pose): Pose {
        if (weight == .0 && kick == .0) return base
        val pose = base.copy()
        pose[Bone.WAIST] = turnZ(-style.side * weight) * turnX(kick - style.forward * weight) * base[Bone.WAIST]
        pose.clamp(Bone.WAIST)
        return pose
    }
}
