package app.sherdil.checkpoint

import app.sherdil.ai.fight.Fighting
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
import app.sherdil.save.Best
import app.sherdil.save.Capture
import app.sherdil.save.Claim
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

val OWNERS = listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec)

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

/** Somebody's search for a way has begun, and it will go on in the next tick. */
fun searching(world: World): Boolean = Fighting::class.java.getDeclaredField("seeking").apply { isAccessible = true }.getBoolean(Fighting.of(world))

/**
 * N023 does not save what is left in its searcher from a search that has ended. One that is going on is compared by its bytes.
 * Grid.renamed says only what the last change of the cover cost. Fighting.refresh reads it in that same tick, and nobody later.
 */
private val REBUILT = setOf("Fighting.seeker", "Grid.renamed")

/** A won mission of which only the izzat matters. Each attempt has one of its own. */
fun ProfileStore.countIzzat(attempt: Long, izzat: (Int) -> Int): Won = win(attempt, "mission $attempt", Best(ticks = 9), izzat)

/** A won mission of which only the time and the level matter. The profile did not see it begin, so it pays nothing. */
fun ProfileStore.recordWin(scenario: String, best: Best): Set<Claim> = win(attempt = 900, scenario, best) { it }.pay

fun assertSamePlay(expected: World, actual: World) = assertSameWorld(expected, actual, REBUILT)
