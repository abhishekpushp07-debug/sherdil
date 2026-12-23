package app.sherdil.game.night

import app.sherdil.actors.rig.*
import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.*
import kotlin.math.roundToInt

/** A visible warning drives the movement. Merely aiming, a hidden cue or a
 * restored pending act with no known start time cannot start a new wind-up. */
internal class GuardTell {
    private var onset = -1L
    private var span = 0
    private var style = Brace.RIFLE
    private var weight = .0
    var ready = 1.0
        private set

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
        val foe = world.foe(id)
        if (foe == null || !foe.hostile || id !in world.visible || !Minds.of(world)[foe].telling) {
            onset = -1L
            return
        }
        for (event in world.events) {
            if (event is Event.Shot && event.who == id) {
                onset = -1L
                return
            }
            if (event !is Tell || event.who != id) continue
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
        val elapsed = world.tick - onset
        if (onset < 0 || elapsed < 0 || elapsed >= span) return
        val t = (elapsed + 1.0) / span
        ready = smooth(.0, style.settle, t)
        weight = smooth(.0, .36, t) * (1.0 - smooth(.36, style.settle, t))
    }

    /** Keep feet planted. Both palms and the weapon follow the chest as one. */
    fun brace(base: Pose): Pose {
        if (weight == .0) return base
        val pose = base.copy()
        pose[Bone.WAIST] = turnZ(-style.side * weight) * turnX(-style.forward * weight) * base[Bone.WAIST]
        pose.clamp(Bone.WAIST)
        return pose
    }
}
