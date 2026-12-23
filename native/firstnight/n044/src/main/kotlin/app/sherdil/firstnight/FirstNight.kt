package app.sherdil.firstnight

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n027.DirectorCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.firstnight.loss.LossCodec
import app.sherdil.rules.Options
import app.sherdil.rules.Part
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.World
import app.sherdil.save.Captured
import app.sherdil.save.PartCodec
import app.sherdil.save.Records
import app.sherdil.save.StepSaves

/** The whole first night in one place, so the app, the tools and the tests all play the same one. */
object FirstNight {
    /**
     * The number of these rules in saves and run logs. It stays 1 until the first release. After that, whoever prepares a
     * release raises it by one when a saved run would play on differently.
     */
    const val REVISION = 1

    /** The map and the rules belong together, or nobody could open the armoury. */
    private val night = nightWithDoor()

    val mission: Mission = night.first

    /** Only here is it said in which order rules are added. The mission's own rule is missing, because [Attempt] and a replay add it. */
    val rules: Rules = night.second

    /** For every part of the night. */
    val codecs: List<PartCodec<*>> =
        listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec, LossCodec, NightCodec(mission), HealHintCodec)

    private val place = mission.place()

    /** Turns this night into a save and back, together with its [Sitting]. */
    val records = Records(REVISION, { id -> place.takeIf { id == it.scenario.id } }, codecs, SittingCodec)

    fun attempt(seed: Long, options: Options = Options(), slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Attempt(mission, rules, seed, options, slot = slot)

    /** Goes on with what a save held. A loss before the next step leads back to this very world, so change nothing in it before. */
    fun resume(world: World, sitting: Part?, slot: SaveSlot) =
        Attempt(mission, rules, world, sitting as Sitting, slot = slot)

    /**
     * The step he is in, as [StepSaves] counts it: from 1, and 0 when the night is over. It is looked up in the night's own mission,
     * because on most levels the defence has other men than the authored one.
     */
    fun stepOf(world: World) = with(Night.of(world)) { mission.steps.indexOf(step) + 1 }

    /**
     * After a loss he plays the last step again. The answer makes the loss last when he closes the game now. It is null when nothing
     * is to be saved: he has not lost, he has no checkpoint yet, or his level or practice keeps none on the disk. That does not say
     * where he goes on. In practice too it is the checkpoint in memory, and stepOf() tells the step.
     */
    fun retry(attempt: Attempt, saves: StepSaves): Captured? {
        if (attempt.world.status != Status.LOST) return null
        attempt.retry()
        return saves.afterRetry(attempt.world, stepOf(attempt.world), attempt.sitting)
    }
}

/** In the order of the campaign. Start the first one with [FirstNight.attempt]: with other rules the door of the armoury never opens. */
val MISSIONS: List<Mission> = listOf(FirstNight.mission)
