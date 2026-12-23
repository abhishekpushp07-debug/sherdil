package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Part
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times

/** Asks for a squad of plain riflemen, from this tick on. */
fun World.expect(caller: Vec2, entries: List<Vec2>, men: Int = 1, optional: Boolean = true) =
    expectSquad(this, List(men) { FoeKind.BANDOOKCHI }, caller, entries, optional)

fun World.expect(entry: Vec2, men: Int = 1, optional: Boolean = true) = expect(entry, listOf(entry), men, optional)

fun World.isFar(foe: Foe) = Senses.of(this)[foe].far

/** Gives him an awareness that does not fade, or takes him out of the fight. [engage] is the way to make him fight. */
internal fun World.alarm(foe: Foe, threat: Threat) {
    if (threat == Threat.OUT) {
        mindOf(this, foe).out = true
        return
    }
    val sense = Senses.of(this)[foe]
    sense.base = when (threat) {
        Threat.CALM -> 0.0
        Threat.SUSPICIOUS -> Notice.SUSPICIOUS.aware
        else -> Notice.ALERT.aware
    }
    sense.aware = sense.base
    check(threatOf(this, foe) == threat) { "Foe ${foe.id} is ${threatOf(this, foe)}, not $threat" }
}

/** Lets men who can see the soldier open the fight with the real senses and minds. It takes three ticks, one look for each of them. */
fun World.engage(men: List<Foe>) {
    for (man in men) {
        man.heading = headingOf(soldier.pos - man.pos)
        val sense = Senses.of(this)[man]
        sense.aware = Notice.SEEN.aware
        sense.far = false
    }
    repeat(3) { Rules.BASE.withMinds().step(this, Input(holdFire = true)) }
    for (man in men) check(Minds.of(this)[man].state is State.Combat) { "Foe ${man.id} is ${Minds.of(this)[man].state}" }
}

/** Where each man is on his beat. N022 has no routine step yet, so the tests walk one of their own. */
class Beats : Part {
    /** The next point of each man's beat, and the ticks he still rests before he goes there. */
    val next = sortedMapOf<Long, Pair<Int, Int>>()

    /** How often each man walked. Only the tests read it. */
    val walks = sortedMapOf<Long, Int>()

    override fun copy() = Beats().also { it.next += next }

    override fun digest(into: Digest) = into.addAll(next.entries) { (id, beat) ->
        add(id)
        add(beat.first)
        add(beat.second)
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("beats") { Beats() } as Beats
    }
}

fun walkBeat(world: World, foe: Foe, ticks: Int) {
    Beats.of(world).walks.merge(foe.id, 1, Int::plus)
    repeat(ticks) { walkBeat(world, foe) }
}

private const val BEAT_SPEED = 1.4
private const val BEAT_REST_TICKS = 90

private fun walkBeat(world: World, foe: Foe) {
    val points = (foe.routine as? Routine.Patrol)?.points ?: return
    val beats = Beats.of(world).next
    val (next, rest) = beats[foe.id] ?: (0 to 0)
    if (rest > 0) {
        beats[foe.id] = next to rest - 1
        return
    }
    val way = points[next] - foe.pos
    val step = BEAT_SPEED * DT
    foe.pos = slide(world, foe.pos, if (way.length <= step) way else way * (step / way.length)).end
    if (foe.pos == points[next]) beats[foe.id] = (next + 1) % points.size to BEAT_REST_TICKS
}

/** Whoever is near and calm walks his beat, one tick at a time. */
fun Rules.withBeats(): Rules = with(Stage.AI) { world ->
    for (foe in world.foes) if (!world.isFar(foe) && threatOf(world, foe) == Threat.CALM) walkBeat(world, foe, ticks = 1)
}
