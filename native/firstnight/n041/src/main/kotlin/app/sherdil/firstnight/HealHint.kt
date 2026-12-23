package app.sherdil.firstnight

import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Remedy
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter

private const val HURT_BELOW = 60.0
private const val QUIET_TICKS = 2L * TICKS_PER_SECOND
private const val SHOWINGS = 2

/** Tells him that he can bandage himself, when he is hurt and safe enough to do it. A retry takes it back with the world. */
class HealHint : Part {
    internal var shown = false
    internal var showings = 0
    internal var lastHit: Long? = null

    /** He has healed himself once, so there is nothing left to tell. */
    internal var learned = false

    internal fun follow(world: World) {
        val soldier = world.soldier
        if (world.events.any { it is Event.HealStarted }) learned = true
        if (world.events.any { it is Event.Hit && it.target == soldier.id }) lastHit = world.tick
        val quiet = lastHit?.let { world.tick - it >= QUIET_TICKS } ?: true
        val wanted = !learned && quiet && soldier.shelter != null && soldier.hp < HURT_BELOW && soldier.bag.any { it.itemId == Remedy.BANDAGE.id }
        if (wanted && !shown && showings == SHOWINGS) return
        if (wanted && !shown) showings++
        shown = wanted
    }

    override fun copy() = HealHint().also {
        it.shown = shown
        it.showings = showings
        it.lastHit = lastHit
        it.learned = learned
    }

    override fun digest(into: Digest) = with(into) {
        add(shown)
        add(showings)
        addOptional(lastHit) { add(it) }
        add(learned)
    }

    companion object {
        const val NAME = "n041.heal"
    }
}

/** While this is not null the heal button pulses, and the word stands beside it. */
val World.healHint: Word? get() = Word.HEAL.takeIf { status == Status.PLAYING && (parts[HealHint.NAME] as HealHint?)?.shown == true }

/** It only looks, after everything that can hurt or heal him in a tick. */
fun Rules.withHealHint(): Rules = with(Stage.END) { world -> (world.parts.getOrPut(HealHint.NAME) { HealHint() } as HealHint).follow(world) }

object HealHintCodec : PartCodec<HealHint> {
    override val name = HealHint.NAME
    override val version = 1

    override fun write(part: HealHint, to: SaveWriter) = with(to) {
        flag(part.shown)
        int(part.showings)
        optional(part.lastHit) { long(it) }
        flag(part.learned)
    }

    override fun read(from: SaveReader, version: Int) = HealHint().apply {
        with(from) {
            shown = flag()
            showings = int()
            lastHit = optional { long() }
            learned = flag()
        }
    }
}
