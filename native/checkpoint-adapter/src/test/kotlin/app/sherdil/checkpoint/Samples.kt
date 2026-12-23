package app.sherdil.checkpoint

import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.Place
import app.sherdil.save.Reading
import app.sherdil.save.Records
import kotlin.test.assertIs

val RECORDS = Records(rules = 1, { Place(range()) })

/** A run on the range. The rounds in his hand tell one save from another. */
fun world(rounds: Int, difficulty: Difficulty = Difficulty.JAWAN): World = range().world(seed = 7, Options(difficulty)).also {
    repeat(rounds) { _ -> Rules.BASE.step(it, Input(mx = 1.0, holdFire = true)) }
    it.soldier.gun!!.rounds = rounds
}

fun capture(rounds: Int, attempt: Long = 1, step: Int = 1): Capture = assertIs<Capture>(RECORDS.capture(world(rounds), attempt, step))

val Found.rounds get() = assertIs<Found.Game>(this).world.soldier.gun!!.rounds

/** Through the bytes and back, with a codec that stands in for each part the world has. */
fun savedAndOpened(scenario: Scenario, world: World): World {
    val records = Records(rules = 1, { Place(scenario) }, world.parts.keys.map(::StandInCodec))
    val bytes = records.write(assertIs<Capture>(records.capture(world, attempt = 1, step = 1)))
    return assertIs<Reading.Opened>(records.read(bytes)).world
}
