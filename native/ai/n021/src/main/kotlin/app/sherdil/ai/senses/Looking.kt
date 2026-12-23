package app.sherdil.ai.senses

import app.sherdil.rules.Action
import app.sherdil.rules.DT
import app.sherdil.rules.Foe
import app.sherdil.rules.Gait
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.World
import app.sherdil.rules.canSee
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.rules.row
import kotlin.math.max

/** Ticks between the looks of a foe who does not see the soldier. */
private const val LOOK_EVERY = 3
private val FULL = Notice.SEEN.aware

/** Seconds to notice a man who stands still in the open, by straight lines between the design's points. */
fun detectSeconds(metres: Double, range: Double): Double = with(Detect) {
    fun line(from: Double, fromSeconds: Double, to: Double, toSeconds: Double) =
        fromSeconds + (toSeconds - fromSeconds) * (metres - from) / (to - from)
    when {
        metres > range -> Double.POSITIVE_INFINITY
        metres <= NEAR_METRES -> line(0.0, TOUCHING_SECONDS, NEAR_METRES, NEAR_SECONDS)
        metres <= FAR_METRES -> line(NEAR_METRES, NEAR_SECONDS, FAR_METRES, FAR_SECONDS)
        else -> line(FAR_METRES, FAR_SECONDS, range, LIMIT_SECONDS)
    }
}

/** The same for a man in this stance who moves like this. */
fun noticeSeconds(metres: Double, range: Double, stance: Stance, gait: Gait) =
    detectSeconds(metres, range) * stance.row.notice * gait.notice

/** Grass hides a man who lies still in it, but not one on a roof above it. */
private fun Soldier.concealed(world: World) =
    stance == Stance.PRONE && gait == Gait.STILL && raised == 0.0 && world.terrain.surface(pos) == Surface.GRASS

/** The rules give a rolling man no gait. He moves faster than a sprint, so he catches the eye at least as much. */
private val Soldier.seenGait get() = if (action is Action.Roll) Gait.SPRINT else gait

/** Seconds this foe needs to notice the soldier as things are now. It is infinite while he cannot see him. */
internal fun noticeTime(world: World, foe: Foe, sense: Sense = Senses.of(world)[foe]): Double {
    val soldier = world.soldier
    val metres = distance(foe.pos, soldier.pos)
    val hidden = metres > Detect.CONCEALED_METRES && soldier.concealed(world)
    if (hidden || !canSee(world, foe, soldier)) return Double.POSITIVE_INFINITY
    val seconds = noticeSeconds(metres, foe.kind.sight, soldier.stance, soldier.seenGait) * sense.noticeFactor
    return if (metres > Detect.CLOSE_METRES) max(seconds, Detect.FASTEST_SECONDS) else seconds
}

/** Every foe looks for the soldier. */
internal fun watch(world: World) {
    val senses = Senses.of(world)
    for (foe in world.foes) look(world, foe, senses[foe])
}

private fun look(world: World, foe: Foe, sense: Sense) {
    // A foe who sees him keeps looking. The others take turns, which saves most of the work.
    val turn = sense.seesNow || (world.tick + foe.id) % LOOK_EVERY == 0L
    val looks = turn && foe.hostile && !sense.far && !sense.asleep
    val seconds = if (looks) noticeTime(world, foe, sense) else Double.POSITIVE_INFINITY
    sense.seesNow = seconds.isFinite()
    if (!sense.seesNow) return fade(sense)
    sense.lastSeen = world.soldier.pos
    sense.lastSeenHeading = world.soldier.heading
    sense.lastSeenTick = world.tick
    val aware = sense.aware + FULL * DT / seconds
    // Adding up many small shares leaves dust, and dust must not cost him a tick.
    learn(world, foe, sense, if (aware > FULL - 1e-9) FULL else aware, world.soldier.pos)
}

private fun fade(sense: Sense) {
    if (sense.aware <= sense.base) return
    if (sense.unseenTicks < Fade.DELAY_TICKS) sense.unseenTicks++
    else sense.aware = max(sense.base, sense.aware - Fade.PER_TICK)
}
