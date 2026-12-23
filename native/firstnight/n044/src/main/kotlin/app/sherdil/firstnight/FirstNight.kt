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
import app.sherdil.save.Fingers
import app.sherdil.save.PartCodec
import app.sherdil.save.Records
import app.sherdil.save.StepSaves
import app.sherdil.save.forgetFingers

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
    fun resume(world: World, sitting: Part?, slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Attempt(mission, rules, world, sitting as Sitting, slot = slot)

    /** The step he is in, as [StepSaves] counts it: from 1, and 0 when the night is over. */
    fun stepOf(world: World) = mission.steps.indexOf(Night.of(world).step) + 1

    /**
     * After a loss he plays the last step again. Null when he has not lost. The order matters: the save holds the world of the
     * checkpoint, and only then are the fingers forgotten.
     */
    fun retry(attempt: Attempt, saves: StepSaves): Retried? {
        if (attempt.world.status != Status.LOST) return null
        attempt.retry()
        val save = saves.afterRetry(attempt.world, stepOf(attempt.world), attempt.sitting)
        return Retried(save, attempt.world.forgetFingers())
    }
}

/**
 * What the host needs to go on after a retry. The save makes the loss last when he closes the game now. It is null when he has
 * no checkpoint yet, or on a level or in a mode without any. Then he plays from the beginning of the night.
 */
class Retried(val save: Captured?, val fingers: Fingers)

/** In the order of the campaign. Start the first one with [FirstNight.attempt]: with other rules the door of the armoury never opens. */
val MISSIONS: List<Mission> = listOf(FirstNight.mission)
