package app.sherdil.ai.n027

import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Part
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.hostile
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.slide
import app.sherdil.rules.times

/** Stands in for the phases below. It keeps its state in the world, as they do. */
class Fake : Part {
    /** Everyone else is calm. */
    val threats = sortedMapOf<Long, Threat>()
    var hold = false
    val far = sortedSetOf<Long>()

    /** Where each man heard the last noise. */
    val heard = sortedMapOf<Long, Vec2>()

    /** The next point of each man's beat, and the ticks he still rests before he goes there. */
    val beats = sortedMapOf<Long, Pair<Int, Int>>()

    /** How often each man walked his routine and looked for the soldier. Only the tests read these. */
    val walks = sortedMapOf<Long, Int>()
    val looks = sortedMapOf<Long, Int>()

    override fun copy() = Fake().also {
        it.threats += threats
        it.hold = hold
        it.far += far
        it.beats += beats
        it.heard += heard
    }

    override fun digest(into: Digest) = with(into) {
        addAll(threats.entries) { (id, threat) ->
            add(id)
            add(threat)
        }
        add(hold)
        addAll(far) { add(it) }
        addAll(heard.entries) { (id, at) ->
            add(id)
            add(at)
        }
        addAll(beats.entries) { (id, beat) ->
            add(id)
            add(beat.first)
            add(beat.second)
        }
    }

    companion object {
        fun of(world: World) = world.parts.getOrPut("fake") { Fake() } as Fake
    }
}

object FakeBelow : Below {
    override fun threat(world: World, foe: Foe) = Fake.of(world).threats[foe.id] ?: Threat.CALM

    override fun isFar(world: World, foe: Foe) = foe.id in Fake.of(world).far

    override fun setFar(world: World, foe: Foe, far: Boolean) {
        if (far) Fake.of(world).far += foe.id else Fake.of(world).far -= foe.id
    }

    override fun walkRoutine(world: World, foe: Foe, ticks: Int) {
        Fake.of(world).walks.merge(foe.id, 1, Int::plus)
        repeat(ticks) { walkBeat(world, foe) }
    }

    override fun holdPushes(world: World, hold: Boolean) {
        Fake.of(world).hold = hold
    }
}

private const val BEAT_SPEED = 1.4
private const val BEAT_REST_TICKS = 90

private fun walkBeat(world: World, foe: Foe) {
    val points = (foe.routine as? Routine.Patrol)?.points ?: return
    val beats = Fake.of(world).beats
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

/** Senses and minds as N021 and N022 have them: far foes are left out, and calm ones follow their routine. */
fun Rules.withFakeMinds(): Rules = this
    .with(Stage.SENSES) { world ->
        for (foe in world.foes) if (foe.hostile && !FakeBelow.isFar(world, foe)) Fake.of(world).looks.merge(foe.id, 1, Int::plus)
    }
    .with(Stage.AI) { world ->
        for (foe in world.foes) if (!FakeBelow.isFar(world, foe) && FakeBelow.threatOf(world, foe) == Threat.CALM) {
            FakeBelow.walkRoutine(world, foe, ticks = 1)
        }
    }

/** Asks for a squad of plain riflemen, from this tick on. */
fun World.expect(caller: Vec2, entries: List<Vec2>, men: Int = 1, optional: Boolean = true) =
    expectSquad(this, List(men) { FoeKind.BANDOOKCHI }, caller, entries, optional)

fun World.expect(entry: Vec2, men: Int = 1, optional: Boolean = true) = expect(entry, listOf(entry), men, optional)
