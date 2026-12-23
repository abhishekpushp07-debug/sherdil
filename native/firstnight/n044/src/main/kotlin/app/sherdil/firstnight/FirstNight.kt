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
import app.sherdil.rules.Rules
import app.sherdil.save.PartCodec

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

    /** For every part of the night that can be saved today. */
    val codecs: List<PartCodec<*>> =
        listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec, DirectorCodec, LossCodec, HealHintCodec)

    fun attempt(seed: Long, options: Options = Options(), slot: SaveSlot = SaveSlot.CAMPAIGN) =
        Attempt(mission, rules, seed, options, slot = slot)
}

/** In the order of the campaign. */
val MISSIONS: List<Mission> = listOf(FirstNight.mission)
