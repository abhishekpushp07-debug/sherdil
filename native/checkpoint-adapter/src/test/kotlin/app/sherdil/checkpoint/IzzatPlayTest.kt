package app.sherdil.checkpoint

import app.sherdil.ai.n026.Morale
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.pressure.Exploded
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import org.junit.jupiter.api.io.TempDir
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

/** The real deeds and the real count of N026, kept by the real profile. */
class IzzatPlayTest {
    @TempDir
    lateinit var folder: File

    /** Every call is a new start of the game. */
    private fun profiles() = ProfileStore(disk(folder))

    /** A man has given up. Either the soldier's grenade hurts him, or the soldier ties him up. */
    private fun deeds(grenade: Boolean) = Scenario("yard", Size(60.0, 60.0), Vec2(30.0, 30.0), foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 29.0))))
        .world(seed = 7).let { world ->
            world.foes.single().surrendered = true
            val rules = Rules.BASE.with(Stage.DAMAGE) {
                if (grenade && it.tick == 3L) it.events += Exploded(it.soldier.id, it.foes.single().pos, radius = 1.0, thrownTick = 0)
            }.withMorale()
            repeat(80) { rules.step(world, Input(tie = !grenade)) }
            Morale.of(world).deeds
        }

    @Test
    fun `Izzat · harm to a prisoner costs it and a tied one gives some back, each attempt once, also after a new start`() {
        val harm = deeds(grenade = true)
        val tied = deeds(grenade = false)
        assertEquals(100, profiles().open().izzat)
        repeat(2) { assertEquals(75, profiles().countIzzat(attempt = 1) { izzatAfter(it, harm) }.izzat) }
        repeat(2) { assertEquals(77, profiles().countIzzat(attempt = 2) { izzatAfter(it, tied) }.izzat) }
        assertEquals(77, profiles().countIzzat(attempt = 1) { izzatAfter(it, harm) }.izzat)
        assertEquals(77, profiles().open().izzat)
    }
}
