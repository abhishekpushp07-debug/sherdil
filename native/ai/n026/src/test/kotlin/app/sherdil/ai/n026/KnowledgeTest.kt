package app.sherdil.ai.n026

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

class KnowledgeTest {
    private val rules = Rules.BASE.withMorale()

    /** These men stand within reach of the soldier. */
    private fun scenario(facts: Map<Long, String>?, men: List<Long> = listOf(1, 2)) = Scenario(
        "knowledge", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0),
        foes = men.mapIndexed { index, id -> ScenarioFoe(id, FoeKind.BANDOOKCHI, Vec2(49.5 + index, 49.0), always = true) },
        setups = listOfNotNull(facts?.let(::Knowledge)),
    )

    /** He ties both of them, who have their hands up. Answers what each one tells. */
    private fun World.told(): Map<Long, String> {
        foes.forEach { it.surrendered = true }
        return (1..130).flatMap {
            rules.step(this, Input(tie = true, holdFire = true))
            events.filterIsInstance<Intel>()
        }.associate { it.who to it.id }
    }

    @Test
    fun `Morale · a tied man tells what the author gave him`() {
        assertEquals(mapOf(1L to "remaining", 2L to "bridge"), scenario(mapOf(2L to "bridge")).world(7).told())
        assertEquals(mapOf(1L to "remaining", 2L to "remaining"), scenario(null).world(7).told(), "Without the setup nobody knows anything special")
    }

    @Test
    fun `Morale · a world without knowledge gets no part from a look`() {
        val world = scenario(null).world(7)
        world.foes.forEach { it.surrendered = true }
        assertEquals(0.0, tiePrompt(world)?.progress)
        assertNull(world.parts[Morale.NAME])
    }

    @Test
    fun `Morale · a replay with one changed fact is refused`() {
        val authored = scenario(mapOf(1L to "bridge", 2L to "radio"))
        val log = InputLog("knowledge", seed = 7)
        val live = authored.world(7)
        repeat(30) {
            val input = Input(holdFire = true)
            log.record(live, input)
            rules.step(live, input)
        }
        assertEquals(live.fingerprint(), log.play(authored, rules).fingerprint())
        for (changed in listOf(mapOf(1L to "bridge", 2L to "gate"), mapOf(1L to "bridge"), mapOf(1L to "radio", 2L to "bridge"))) {
            assertFails("$changed") { log.play(scenario(changed), rules) }
        }
    }

    @Test
    fun `Morale · knowledge follows the men of a level`() {
        val authored = Knowledge(mapOf(1L to "bridge", 2L to "radio"))
        assertEquals(authored, authored.withMen(emptySet(), emptyMap()))
        val level = authored.withMen(gone = setOf(1), copies = mapOf(60L to 2L)) as Knowledge
        assertEquals(mapOf(2L to "radio"), level.facts, "The copy of a man knows nothing special")
        assertEquals(mapOf(2L to "radio", 60L to "remaining"), scenario(level.facts, men = listOf(2, 60)).world(7).told())
    }

    @Test
    fun `Morale · knowledge says what an author must repair`() {
        assertEquals(emptyList(), scenario(mapOf(1L to "bridge")).problems())
        assertEquals(
            listOf("Knowledge names foe 9, who is not in the scenario", "Foe 2 knows an empty text, so give him an id or leave him out"),
            scenario(mapOf(9L to "bridge", 2L to " ")).problems(),
        )
    }

    @Test
    fun `Morale · no level may take a man away with what he knows`() {
        fun problems(kind: FoeKind, always: Boolean) = Scenario(
            "knowledge", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0),
            foes = listOf(ScenarioFoe(1, kind, Vec2(50.0, 40.0), always = always)), setups = listOf(Knowledge(mapOf(1L to "bridge"))),
        ).problems()
        for (kind in FoeKind.entries) {
            val stays = kind == FoeKind.RADIOWALA || kind == FoeKind.SARDAR
            val expected = if (stays) emptyList() else listOf("Foe 1 knows bridge, but an easier level may take him out, so mark him always")
            assertEquals(expected, problems(kind, always = false), "$kind")
            assertEquals(emptyList(), problems(kind, always = true), "$kind")
        }
    }

    @Test
    fun `Morale · two worlds of one scenario share no knowledge`() {
        val authored = scenario(mapOf(1L to "bridge"))
        val (one, two) = List(2) { authored.world(7) }
        Morale.of(one).intel.clear()
        assertEquals(two.fingerprint(), authored.world(7).fingerprint())
        assertNotEquals(one.fingerprint(), two.fingerprint())
    }
}
