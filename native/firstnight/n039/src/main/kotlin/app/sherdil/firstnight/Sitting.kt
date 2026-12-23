package app.sherdil.firstnight

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Grade
import app.sherdil.ai.n026.Harmed
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.gradeAfter
import app.sherdil.rules.Cause
import app.sherdil.rules.Digest
import app.sherdil.rules.Event
import app.sherdil.rules.Part
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import app.sherdil.save.PartCodec
import app.sherdil.save.SaveReader
import app.sherdil.save.SaveWriter
import java.util.TreeMap

/**
 * What the player did in this attempt, with the parts he had to play again. It lives outside the world, so a retry takes nothing
 * back, and it never changes how the world plays. A save keeps it beside the world.
 */
class Sitting : Part {
    var retries = 0
        internal set
    internal var ticks = 0
    internal val kills = linkedMapOf<Weapon?, Int>()
    internal var shots = 0
    internal var hits = 0
    internal var silentKills = 0
    internal var damageTaken = 0.0
    internal val deeds = linkedSetOf<Deed>()

    /** What other modules remember through a retry, such as a line that was spoken already. They put their module before the name. */
    val notes: MutableMap<String, Int> = TreeMap()

    internal fun count(world: World) {
        ticks++
        val soldier = world.soldier.id
        for (event in world.events) when (event) {
            is Event.Shot -> if (event.who == soldier) shots++
            is Event.Hit -> when {
                event.target == soldier -> damageTaken += event.damage
                event.who == soldier && event.cause == Cause.BULLET -> hits++
            }
            is Event.Kill -> if (event.who == soldier && event.target != soldier) {
                kills.merge(event.weapon, 1, Int::plus)
                if (isSilent(world, event)) silentKills++
            }
            is Harmed -> deeds += Deed(event.who, DeedKind.HARM)
            is Tied -> deeds += Deed(event.who, DeedKind.TIE)
        }
    }

    internal fun result(world: World) = NightResult(
        world.status, gradeAfter(Grade.S, deeds.toList()), ticks, kills.toMap(), shots, hits, silentKills, damageTaken, world.soldier.hp,
        retries, deeds.toList(), world.nightView().goals,
    )

    override fun copy() = Sitting().also {
        it.retries = retries
        it.ticks = ticks
        it.kills += kills
        it.shots = shots
        it.hits = hits
        it.silentKills = silentKills
        it.damageTaken = damageTaken
        it.deeds += deeds
        it.notes += notes
    }

    override fun digest(into: Digest) = with(into) {
        add(retries)
        add(ticks)
        addAll(kills.entries) { (weapon, count) ->
            addOptional(weapon) { add(it) }
            add(count)
        }
        add(shots)
        add(hits)
        add(silentKills)
        add(damageTaken)
        addAll(deeds) {
            add(it.who)
            add(it.kind)
        }
        addAll(notes.entries) { (name, number) ->
            add(name)
            add(number)
        }
    }
}

/** Give it to `Records` as `sittings`. */
object SittingCodec : PartCodec<Sitting> {
    override val name = "n039.sitting"
    override val version = 1

    override fun write(part: Sitting, to: SaveWriter) = with(to) {
        int(part.retries)
        int(part.ticks)
        list(part.kills.entries) { (weapon, count) ->
            optional(weapon) { choice(it) }
            int(count)
        }
        int(part.shots)
        int(part.hits)
        int(part.silentKills)
        double(part.damageTaken)
        list(part.deeds) {
            long(it.who)
            choice(it.kind)
        }
        list(part.notes.entries) { (name, number) ->
            text(name)
            int(number)
        }
    }

    override fun read(from: SaveReader, version: Int) = Sitting().apply {
        with(from) {
            retries = int()
            ticks = int()
            kills += list { optional { choice(Weapon.entries) } to int() }
            shots = int()
            hits = int()
            silentKills = int()
            damageTaken = double()
            deeds += list { Deed(long(), choice(DeedKind.entries)) }
            notes += list { text() to int() }
        }
    }
}

/** Everyone its noise reaches hears a kill. A blade makes no noise. */
private fun isSilent(world: World, kill: Event.Kill) = world.events.none { noise ->
    noise is Event.Noise && noise.at == kill.from && world.foes.any { it.hostile && distance(it.pos, noise.at) <= noise.radius }
}
