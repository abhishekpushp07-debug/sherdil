package app.sherdil.firstnight

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.checkpoint.CheckpointStore
import app.sherdil.checkpoint.DiskFiles
import app.sherdil.checkpoint.Files
import app.sherdil.checkpoint.Found
import app.sherdil.checkpoint.ProfileStore
import app.sherdil.checkpoint.Saved
import app.sherdil.checkpoint.Won
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.save.Best
import app.sherdil.save.Capture
import app.sherdil.save.Captured
import app.sherdil.save.Claim
import app.sherdil.save.Mode
import app.sherdil.save.Records
import app.sherdil.save.StepSaves
import app.sherdil.save.forgetFingers
import java.io.File
import java.io.IOException
import java.nio.channels.FileChannel
import java.nio.file.StandardOpenOption
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

internal const val ATTEMPT = 5_000_000_007

/** The real files of one phone. Every call begins anew, as after a start of the game. */
internal class Phone(val folder: File) {
    private val mission = chowki7()
    val records = Records(
        rules = 1, { mission.place() },
        listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec, LossCodec, NightCodec(mission)),
        SittingCodec,
    )

    // A desktop syncs a folder like this.
    val files: Files = DiskFiles(folder) { FileChannel.open(it.toPath(), StandardOpenOption.READ).use { open -> open.force(true) } }

    /** The disk as the profile sees it, so a test can make it fail. */
    var profileFiles = files
    val profiles get() = ProfileStore(profileFiles)
    private val checkpoints get() = CheckpointStore(files, records, profiles::open)

    /** Everything he was given, also by a game that has been closed since. */
    val paid = mutableListOf<Claim>()

    /** How often a host told the end of a won night. */
    var told = 0

    fun begin(number: Long = ATTEMPT) {
        paid += profiles.begin(number)
    }

    fun win(night: Attempt, number: Long = ATTEMPT): Won {
        told++
        val result = night.result()!!
        val best = Best(result.ticks.toLong(), night.world.options.difficulty)
        return profiles.win(number, mission.scenario.id, best) { izzatAfter(it, night.deeds) }.also { paid += it.pay }
    }

    fun save(capture: Captured) = assertEquals(Saved.Done, checkpoints.save(assertIs<Capture>(capture, "$capture")))
    fun offer() = checkpoints.open()
    fun find() = assertIs<Found.Game>(offer())
    fun open(found: Found.Game = find()): Game {
        paid += profiles.resume(found.header.attempt)
        return Game(this, Attempt(mission, RealEnemy().rules, found.world, assertIs<Sitting>(found.sitting), slot = SaveSlot.CAMPAIGN), found.header.step, found.header.attempt)
    }
}

/** The host loop of the contract, with a save at every change of step and the one call after a won night. */
internal class Game(private val phone: Phone, val attempt: Attempt, step: Int, private val number: Long = ATTEMPT) {
    val night get() = Night.of(attempt.world)
    val message = RadioMessage(attempt)
    val ending = Ending(message)
    private val saves = StepSaves(phone.records, Mode.CAMPAIGN, number, step)
    private var fingers = attempt.world.forgetFingers()
    val said = mutableListOf<Phrase>()
    var ignitions = 0

    /** What the profile says about this night. Null until it has answered. */
    var won: Won? = null
    val izzatLine get() = won?.let { attempt.izzatLine(it.counted, it.later) }

    fun tick(touch: Input = Input()) {
        if (attempt.world.status == Status.PLAYING) {
            attempt.step(fingers.input(touch))
            if (attempt.world.status == Status.PLAYING) saves.afterTick(attempt.world, place(), attempt.sitting)?.let(phone::save)
            message.step()?.let { said += it }
        }
        val cues = ending.step()
        if (cues.ignition) ignitions++
        cues.phrase?.let { said += it }
        if (ending.result != null && won == null && attempt.slot != SaveSlot.PRACTICE) {
            // The disk did not take it, so the next tick asks again.
            won = try { phone.win(attempt, number) } catch (_: IOException) { null }
        }
    }

    fun retry() {
        attempt.retry()
        saves.afterRetry(attempt.world, place(), attempt.sitting)?.let(phone::save)
        fingers = attempt.world.forgetFingers()
    }

    /** The number of the step he is at, from 1. */
    private fun place() = night.mission.steps.indexOf(night.step) + 1

    fun toTheResult() {
        repeat(2000) { if (ending.result == null) tick() }
        assertNotNull(ending.result)
    }
}
