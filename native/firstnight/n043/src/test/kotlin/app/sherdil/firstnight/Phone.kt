package app.sherdil.firstnight

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.checkpoint.CheckpointStore
import app.sherdil.checkpoint.DiskFiles
import app.sherdil.checkpoint.Found
import app.sherdil.checkpoint.Saved
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.Input
import app.sherdil.rules.Status
import app.sherdil.save.Capture
import app.sherdil.save.Captured
import app.sherdil.save.Mode
import app.sherdil.save.Records
import app.sherdil.save.StepSaves
import app.sherdil.save.forgetFingers
import java.io.File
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
    val files get() = DiskFiles(folder) { FileChannel.open(it.toPath(), StandardOpenOption.READ).use { open -> open.force(true) } }

    fun save(capture: Captured) = assertEquals(Saved.Done, CheckpointStore(files, records).save(assertIs<Capture>(capture, "$capture")))
    fun find() = assertIs<Found.Game>(CheckpointStore(files, records).open())
    fun open(found: Found.Game = find()) = Game(this, Attempt(mission, RealEnemy().rules, found.world, assertIs<Sitting>(found.sitting)), found.header.step)
}

/** The host loop of the contract, with a save at every change of step. */
internal class Game(private val phone: Phone, val attempt: Attempt, step: Int) {
    val night get() = Night.of(attempt.world)
    val message = RadioMessage(attempt)
    val ending = Ending(message)
    private val saves = StepSaves(phone.records, Mode.CAMPAIGN, ATTEMPT, step)
    private var fingers = attempt.world.forgetFingers()
    val said = mutableListOf<Phrase>()
    var ignitions = 0

    fun tick(touch: Input = Input()) {
        if (attempt.world.status == Status.PLAYING) {
            attempt.step(fingers.input(touch))
            if (attempt.world.status == Status.PLAYING) saves.afterTick(attempt.world, place(), attempt.sitting)?.let(phone::save)
            message.step()?.let { said += it }
        }
        val cues = ending.step()
        if (cues.ignition) ignitions++
        cues.phrase?.let { said += it }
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
