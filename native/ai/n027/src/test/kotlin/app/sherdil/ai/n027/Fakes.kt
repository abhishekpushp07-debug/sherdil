package app.sherdil.ai.n027

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.walkRoutine
import app.sherdil.ai.minds.withMinds
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.Senses
import app.sherdil.ai.squads.expectSquad
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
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

/**
 * Every near man lives his routine through N022's own code, one tick at a time, and nobody senses or fights. Beside
 * it one sees what the director does with the ticks of far men, and nothing else.
 */
fun Rules.withRoutines(): Rules = with(Stage.AI) { world ->
    for (foe in world.foes) if (!world.isFar(foe) && threatOf(world, foe) == Threat.CALM) walkRoutine(world, foe, ticks = 1)
}
