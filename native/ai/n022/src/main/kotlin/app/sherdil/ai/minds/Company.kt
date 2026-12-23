package app.sherdil.ai.minds

import app.sherdil.ai.senses.Sense
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile

/** Two men say something to each other. The words come from a later phase. */
data class Chatter(val who: Long, val with: Long) : Event

/** Seconds from one remark to the next. */
private const val REMARK_LEAST = 6.0
private const val REMARK_MOST = 10.0

/** One tick of a talk. A man whose partner is gone for good keeps watch in his place. */
internal fun chat(world: World, foe: Foe, mind: Mind, sense: Sense, duty: Duty.Chat, walker: Walker) {
    val partner = world.foe(duty.with)
    val other = partner?.let { Minds.of(world)[it] }
    if (partner == null || other == null || !partner.hostile || other.out || (other.duty as? Duty.Chat)?.with != foe.id) {
        return watch(world, foe, mind, walker)
    }
    // Something may have stopped him on the way to his place.
    val listens = other.there && other.state == State.Routine && distance(partner.pos, other.route.single()) <= ARRIVAL_METRES
    stay(world, foe, mind, walker, if (listens) Pose.TALK else Pose.STAND)
    // The one with the lower number speaks for both, or each remark would come twice.
    val speaks = mind.pose == Pose.TALK && other.pose == Pose.TALK && foe.id < partner.id
    if (!speaks || sense.far || Senses.of(world)[partner].far) return
    if (mind.waits { world.ticks(REMARK_LEAST, REMARK_MOST) }) return
    mind.ticksLeft = null
    world.events += Chatter(foe.id, partner.id)
}
