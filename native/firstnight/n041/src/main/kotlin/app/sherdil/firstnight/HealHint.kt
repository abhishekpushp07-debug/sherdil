package app.sherdil.firstnight

import app.sherdil.rules.Action
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Feed
import app.sherdil.rules.Part
import app.sherdil.rules.Remedy
import app.sherdil.rules.Rules
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

private const val HURT_BELOW = 60.0
private const val QUIET_TICKS = 2L * TICKS_PER_SECOND

/** So long he must be able to heal without a break, or the button would blink whenever he slips out of cover and back. */
private const val STEADY_TICKS = TICKS_PER_SECOND / 2L
private const val ROUNDS = 2
private const val ROUND_TICKS = 12 * TICKS_PER_SECOND
private const val REST_TICKS = 30L * TICKS_PER_SECOND

/**
 * Tells him that he can bandage himself, when he is hurt and safe enough to do it. A hit or a step out of cover only stops
 * the clock of a round, so he always gets the whole time to read it. A retry takes it back with the world.
 */
class HealHint : Part {
    internal var shown = false

    /** The rounds that are used up, the ticks of the one that runs, and when the last one ended. */
    internal var rounds = 0
    internal var ticks = 0
    internal var ended: Long? = null
    internal var lastHit: Long? = null

    /** The first tick of the time in which he could heal behind cover, up to now. */
    internal var steadySince: Long? = null

    /** He has healed himself once, so there is nothing left to tell. */
    internal var learned = false

    internal fun follow(world: World) {
        val soldier = world.soldier
        if (world.events.any { it is Event.HealStarted }) learned = true
        if (world.events.any { it is Event.Hit && it.target == soldier.id }) lastHit = world.tick
        val quiet = lastHit?.let { world.tick - it >= QUIET_TICKS } ?: true
        val rested = ended?.let { world.tick - it > REST_TICKS } ?: true
        val could = soldier.shelter != null && soldier.handsCanHeal && soldier.hp < HURT_BELOW && soldier.bag.any { it.itemId == Remedy.BANDAGE.id }
        steadySince = if (could) steadySince ?: world.tick else null
        val steady = steadySince?.let { world.tick - it >= STEADY_TICKS } ?: false
        shown = !learned && rounds < ROUNDS && rested && quiet && steady
        if (shown) ticks++
        // Broken off with less than half a second left, it would come back only to blink.
        if (ticks < ROUND_TICKS && (shown || ticks <= ROUND_TICKS - STEADY_TICKS)) return
        rounds++
        ticks = 0
        ended = world.tick
    }

    override fun copy() = HealHint().also {
        it.shown = shown
        it.rounds = rounds
        it.ticks = ticks
        it.ended = ended
        it.lastHit = lastHit
        it.steadySince = steadySince
        it.learned = learned
    }

    override fun digest(into: Digest) = with(into) {
        add(shown)
        add(rounds)
        add(ticks)
        addOptional(ended) { add(it) }
        addOptional(lastHit) { add(it) }
        addOptional(steadySince) { add(it) }
        add(learned)
    }

    companion object {
        const val NAME = "n041.heal"
    }
}

/** The rules let him give up a reload to heal, but nothing else, and not a belt past its middle. Belts are left out whole. */
private val Soldier.handsCanHeal get() = action == null || action is Action.Reload && gun?.weapon?.feed != Feed.BELT

/** While this is not null the heal button pulses, and the word stands beside it. */
val World.healHint: Word? get() = Word.HEAL.takeIf { status == Status.PLAYING && (parts[HealHint.NAME] as HealHint?)?.shown == true }

/** It only looks, after everything that can hurt or heal him in a tick. */
fun Rules.withHealHint(): Rules = with(Stage.END) { world -> (world.parts.getOrPut(HealHint.NAME) { HealHint() } as HealHint).follow(world) }

object HealHintCodec : PartCodec<HealHint> {
    override val name = HealHint.NAME
    override val version = 1

    override fun write(part: HealHint, to: SaveWriter) = with(to) {
        flag(part.shown)
        int(part.rounds)
        int(part.ticks)
        optional(part.ended) { long(it) }
        optional(part.lastHit) { long(it) }
        optional(part.steadySince) { long(it) }
        flag(part.learned)
    }

    override fun read(from: SaveReader, version: Int) = HealHint().apply {
        with(from) {
            shown = flag()
            rounds = int()
            ticks = int()
            ended = optional { long() }
            lastHit = optional { long() }
            steadySince = optional { long() }
            learned = flag()
        }
    }
}
