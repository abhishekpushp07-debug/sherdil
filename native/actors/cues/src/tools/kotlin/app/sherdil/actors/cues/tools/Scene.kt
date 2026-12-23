package app.sherdil.actors.cues.tools

import app.sherdil.actors.cues.Cues
import app.sherdil.actors.foe.Doing
import app.sherdil.actors.foe.FoeBody
import app.sherdil.actors.foe.FoeMoment
import app.sherdil.ai.n026.withMorale
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI

/** The whole enemy by the real rules. No round kills the soldier, because a world stands still once he is dead. */
val REAL = Rules.BASE.withMorale().with(Stage.INPUT) { it.soldier.hp = 1000.0 }

/** One foe twenty metres north of the soldier, on open ground. He faces him unless told otherwise. */
fun duel(kind: FoeKind = FoeKind.BANDOOKCHI, cover: List<ScenarioCover> = emptyList(), facing: Double = PI, seed: Long = 3): World =
    Scenario("duel", Size(80.0, 80.0), soldier = Vec2(40.0, 50.0), cover = cover, foes = listOf(ScenarioFoe(1, kind, Vec2(40.0, 30.0)))).world(seed)
        .also { it.foe(1)!!.heading = facing }

/** One finished tick of one man: what he does, what happened, the way the rules turn him, and his picture at the end of it. */
class Frame(val tick: Long, val doing: Doing?, val events: List<Event>, val heading: Double, val drawn: FoeMoment)

/** Plays a world and draws one man in every tick. */
fun film(world: World, ticks: Int, id: Long = 1, rules: Rules = REAL, input: (World) -> Input = { Input(holdFire = true) }): List<Frame> {
    val cues = Cues()
    val body = FoeBody(id)
    return List(ticks) {
        rules.step(world, input(world))
        cues.observe(world)
        body.observe(world, cues[id])
        Frame(world.tick, cues[id], world.events.toList(), world.foe(id)!!.heading, body.sample(1.0)!!)
    }
}
