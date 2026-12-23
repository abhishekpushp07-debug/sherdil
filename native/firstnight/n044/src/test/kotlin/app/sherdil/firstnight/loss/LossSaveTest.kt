package app.sherdil.firstnight.loss

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.n026.MoraleCodec
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.Cause
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull

/** A field without cover, where the men see him soon. */
private val FIELD = Scenario(
    id = "field", size = Size(120.0, 120.0), soldier = Vec2(60.0, 60.0),
    foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(60.0, 90.0)), ScenarioFoe(2, FoeKind.PEHREDAR, Vec2(90.0, 60.0))),
)

class LossSaveTest {
    // The memory of the director has no codec yet, so he is left out.
    private val rules = Rules.BASE.withMorale()
        // Whatever the men do, the first of them kills him on this tick, the first one that is too long in the open.
        .with(Stage.AI) { if (it.tick == 90L) applyHit(it, Hit(it.soldier.id, damage = 500.0, Cause.BULLET, Vec2(60.0, 90.0), 1L, Weapon.AK)) }
        .withLossRecord { null }

    private fun records(world: World): Records {
        val codecs = listOf(LossCodec, SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec)
        return Records(rules = 1, { Place(FIELD) }, codecs.filter { it.name in world.parts })
    }

    @Test
    fun `Loss save · a night saved in the middle of his three seconds in the open is lost for the same reason`() {
        val whole = FIELD.world(seed = 7)
        var saved = whole.copy()
        while (whole.status == Status.PLAYING) {
            // Through the bytes on many ticks, also right before the last one.
            if (saved.tick in 1L..88L step 29 || saved.tick == 89L) saved = records(saved).saveAndOpen(saved)
            for (world in listOf(whole, saved)) rules.step(world, Input(holdFire = true))
            assertEquals(whole.fingerprint(), saved.fingerprint(), "Tick ${whole.tick}")
        }
        assertEquals(Reason.OPEN_GROUND, assertIs<LossCause.SoldierFell>(whole.loss?.primary).reason)
        assertEquals(assertNotNull(whole.loss), saved.loss)
    }

    @Test
    fun `Loss save · nothing the record remembers is left out of a save`() {
        val world = FIELD.world(seed = 7)
        repeat(20) { rules.step(world, Input(holdFire = true)) }
        assertPartIsSaved(
            LossCodec, world.parts.getValue(LossCodec.name),
            // Taken again on every tick, and a run with a loss is over and never saved.
            rebuilt = setOf("LossWatch.cover", "LossWatch.foes", "LossWatch.visible", "LossWatch.lookedAt", "LossWatch.loss"),
        )
    }
}
