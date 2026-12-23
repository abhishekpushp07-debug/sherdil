package app.sherdil.checkpoint

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.World
import app.sherdil.rules.scenarios.range
import app.sherdil.save.Capture
import app.sherdil.save.PartCodec
import app.sherdil.save.Place
import app.sherdil.save.Reading
import app.sherdil.save.Records
import app.sherdil.save.assertSameWorld
import java.io.File
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import kotlin.test.assertContentEquals
import kotlin.test.assertIs

val RECORDS = Records(rules = 1, { id -> Place(range()).takeIf { id == "range" } })

/** A run on the range. The rounds in his hand tell one save from another. */
fun world(rounds: Int, difficulty: Difficulty = Difficulty.JAWAN): World = range().world(seed = 7, Options(difficulty)).also {
    repeat(rounds) { _ -> Rules.BASE.step(it, Input(mx = 1.0, holdFire = true)) }
    it.soldier.gun!!.rounds = rounds
}

fun capture(rounds: Int, attempt: Long = 1, step: Int = 1): Capture = assertIs<Capture>(RECORDS.capture(world(rounds), attempt, step))

val Found.rounds get() = assertIs<Found.Game>(this).world.soldier.gun!!.rounds

/** The real disk, with the way a desktop has to sync a folder. */
fun disk(folder: File): Files = DiskFiles(folder) { FileChannel.open(it.toPath(), StandardOpenOption.READ).use { open -> open.force(true) } }

private val OWNERS = listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec)

/** The owners' codecs, and a stand-in for each part that has none. */
fun codecsFor(world: World, owners: List<PartCodec<*>> = OWNERS) = owners + (world.parts.keys - owners.map { it.name }.toSet()).map(::StandInCodec)

/**
 * Through the bytes and back. The opened world is compared at once, so a lost field shows even when no later tick needs it.
 * Parts are saved with the codec of their owner. One stands in for those that have none yet.
 * The owner's own assertPartIsSaved is needed as well, because a run does not notice every lost field.
 */
fun savedAndOpened(scenario: Scenario, world: World, codecs: List<PartCodec<*>> = OWNERS): World {
    val records = Records(rules = 1, { Place(scenario) }, codecsFor(world, codecs))
    val captured = records.capture(world, attempt = 1, step = 1)
    val bytes = records.write(assertIs<Capture>(captured, "The world was not saved: $captured"))
    val reading = records.read(bytes)
    return assertIs<Reading.Opened>(reading, "The save did not open: $reading").world.also { opened ->
        assertSamePlay(world, opened)
        // A part may keep a thing in another shape until its first tick, and then only its bytes can be compared.
        assertContentEquals(bytes, records.write(assertIs<Capture>(records.capture(opened, attempt = 1, step = 1))))
    }
}

/**
 * N023 begins a search for a way again after loading. It saves the pieces of cover in its grid, but keeps them in another field
 * until the first tick, so savedAndOpened compares them by their bytes.
 */
private val REBUILT = setOf("Fighting.grid", "Fighting.loaded", "Fighting.seeker", "Fighting.seeking")

fun assertSamePlay(expected: World, actual: World) = assertSameWorld(expected, actual, REBUILT)
