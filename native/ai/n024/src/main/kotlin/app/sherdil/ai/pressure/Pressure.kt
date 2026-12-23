package app.sherdil.ai.pressure

import app.sherdil.ai.fight.Spot
import app.sherdil.ai.fight.withFighting
import app.sherdil.rules.Digest
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.World

/** What this phase remembers about a run. */
class Pressure : Part {
    /** While true, no new flank, push or grenade starts. Running ones finish. */
    var hold = false

    /** Whoever had a round pass close, by id. */
    internal val strains = sortedMapOf<Long, Strain>()

    /** The live grenades, oldest first. */
    val grenades: List<Grenade> get() = live
    internal val live = mutableListOf<Grenade>()

    internal var spell: Spell? = null

    /** The tick at which the last throw began, or at which two men found no place to go. */
    internal var lastTry: Long? = null
    internal var windUp: WindUp? = null

    /** The tick at which the last push began. */
    internal var lastPush: Long? = null

    /** Grenades each foe has used. */
    internal val used = sortedMapOf<Long, Int>()

    /** Every man who goes round the soldier, by id. */
    internal val flanks = sortedMapOf<Long, Flank>()

    /** Where each man who closes in is going, by id. */
    internal val pushes = sortedMapOf<Long, Spot>()

    /** Every man who fell back, by id. */
    internal val hurt = sortedMapOf<Long, Hurt>()

    /** Who has healed once. The next time he fights on. */
    internal val healed = sortedSetOf<Long>()

    /** The last shot of the soldier that each foe heard exactly, by id. */
    internal val shots = sortedMapOf<Long, Known>()

    /** The height of the floor on which each foe last saw the soldier, by id, unless it was the ground. */
    internal val floors = sortedMapOf<Long, Double>()

    override fun copy() = Pressure().also {
        it.hold = hold
        it.strains += strains
        it.live += live
        it.spell = spell
        it.lastTry = lastTry
        it.windUp = windUp
        it.lastPush = lastPush
        it.used += used
        it.flanks += flanks
        it.pushes += pushes
        it.hurt += hurt
        it.healed += healed
        it.shots += shots
        it.floors += floors
    }

    override fun digest(into: Digest) = with(into) {
        add(hold)
        addAll(strains.entries) { (who, strain) ->
            add(who)
            add(strain.value)
            add(strain.since)
        }
        addAll(live) { it.digest(this) }
        addOptional(spell) { it.digest(this) }
        addOptional(lastTry) { add(it) }
        addOptional(windUp) {
            add(it.by)
            add(it.target)
            addRaised(it.raised)
        }
        addOptional(lastPush) { add(it) }
        addAll(used.entries) { (who, count) ->
            add(who)
            add(count)
        }
        addAll(flanks.entries) { (who, flank) ->
            add(who)
            flank.digest(this)
        }
        addAll(pushes.entries) { (who, spot) ->
            add(who)
            add(spot.cover)
            add(spot.at)
            add(spot.peek)
        }
        addAll(hurt.entries) { (who, one) ->
            add(who)
            addOptional(one.goal) { add(it) }
            add(one.quiet)
        }
        addAll(healed) { add(it) }
        addAll(shots.entries) { (who, shot) ->
            add(who)
            add(shot.at)
            add(shot.front.heading)
            add(shot.tick)
            addRaised(shot.raised)
        }
        for ((who, raised) in floors) {
            add(who)
            add(raised)
        }
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("n024") { Pressure() } as Pressure
    }
}

/** On the ground nothing is added, so a map without floors keeps the print it had before there were any. */
internal fun Digest.addRaised(raised: Double) {
    if (raised != 0.0) add(raised)
}

/** Suppression, flanking and grenades, with the senses, the minds and the fight they stand on. */
fun Rules.withPressure(): Rules = withFighting()
    // The first tick makes the part, so a screen that only reads it never changes the run.
    .with(Stage.INPUT) { Pressure.of(it) }
    .with(Stage.AI, ::countDucked)
    // Whoever has warned of a grenade throws it before he may fall back.
    .with(Stage.AI, ::letGo)
    .with(Stage.AI, ::fallBack)
    .with(Stage.AI, ::waitToThrow)
    .with(Stage.AI, ::flushOut)
    .with(Stage.AI, ::standStill)
    .with(Stage.AI, ::slowPinned)
    .with(Stage.AI, ::goRound)
    .with(Stage.AI, ::closeIn)
    .with(Stage.FIRE, ::burnFuses)
    .with(Stage.DAMAGE, ::fumble)
    .with(Stage.DAMAGE, ::suppress)
    .with(Stage.DAMAGE, ::startle)
    .with(Stage.DAMAGE, ::patchUp)
    .with(Stage.DAMAGE, ::stopRunners)
    // After they have looked and listened.
    .with(Stage.END, ::rememberFloors)
    .with(Stage.END, ::rememberShots)
