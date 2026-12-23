package app.sherdil.ai.minds

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import kotlin.math.roundToInt

/** What a kind of foe does after a warning. From the act of each kind in design2/enemies.json. */
enum class Act { TURN, BURST, RUSH, THROW, OPEN, SHOT, ADVANCE, CALL, SHELL, DIVE, PUSH, LONGBURST }

/** He shows for so many seconds what he is about to do. */
data class Tell(val who: Long, val act: Act, val at: Vec2, val seconds: Double) : Event

/** The warning is over and he does it now. */
data class Acted(val who: Long, val act: Act) : Event

/** An act he has announced, and the ticks until he does it. */
data class Pending(val act: Act, val ticksLeft: Int) {
    internal fun digest(into: Digest) = with(into) {
        add(act)
        add(ticksLeft)
    }
}

/**
 * Warns the player before an act. Call it from a rule that runs after the minds. The act follows as [Acted] when the
 * seconds are over, also when another phase moves him or rounds pin him. It does not follow when he dies, surrenders, runs
 * for an exit or goes far away. He finishes one warning before the next, so this answers false while another is running.
 */
fun startTell(world: World, foe: Foe, act: Act, seconds: Double): Boolean {
    if (!foe.hostile || Senses.of(world)[foe].far) return false
    val mind = mindOf(world, foe)
    // A man in his bed cannot warn, and neither can one who still gets up.
    if (mind.out || mind.rise > 0 || mind.pending != null) return false
    mind.pending = Pending(act, (seconds * TICKS_PER_SECOND).roundToInt())
    world.events += Tell(foe.id, act, foe.pos, seconds)
    return true
}

/** Takes a running warning back, so that he does not do what he announced. */
fun cancelTell(world: World, foe: Foe) {
    Minds.of(world)[foe].pending = null
}

/** Lets one tick of his warning pass. */
internal fun countDown(world: World, foe: Foe, mind: Mind) {
    val pending = mind.pending ?: return
    if (pending.ticksLeft > 1) {
        mind.pending = pending.copy(ticksLeft = pending.ticksLeft - 1)
        return
    }
    mind.pending = null
    world.events += Acted(foe.id, pending.act)
}
