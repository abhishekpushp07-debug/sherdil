package app.sherdil.ai.n027

import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** What the director knows, in the fingerprint of the world and in its copies. */
class DirectorStateTest {
    private val rules = Rules.BASE.withDirector()

    /** Two men stand behind a wall, more than 80 m away. */
    private fun world(level: Difficulty = Difficulty.JAWAN) = Scenario(
        "state", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0),
        cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(100.0, 260.0, 200.0, 1.0))),
        foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(190.0, 300.0)), ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(210.0, 300.0))),
    ).world(seed = 7, Options(level, autoReload = true))

    @Test
    fun `Fingerprint · level director and lod count`() {
        val levels = Difficulty.entries.map { world(it).fingerprint() }
        assertEquals(levels.size, levels.toSet().size, "The level counts")

        // Both men are far by now and owe a few ticks.
        val world = world()
        repeat(34) { rules.step(world, Input()) }
        assertEquals(world.fingerprint(), world.copy().fingerprint())
        val changes = mapOf<String, (World) -> Unit>(
            "heat" to { Director.of(it).intensity = 0.01 },
            "last tick of the fight" to { Director.of(it).lastFight++ },
            "start of the ease" to { Director.of(it).easedAt = 0 },
            "a wounded man" to { Director.of(it).wounded += 1 },
            "a tick a far man owes" to { Director.of(it).lived.apply { put(firstKey(), getValue(firstKey()) - 1) } },
            "who owes them" to { Director.of(it).lived.apply { put(3, remove(lastKey())!!) } },
            "far flag of the first man" to { Senses.of(it)[1L].far = false },
            "far flag of the second man" to { Senses.of(it)[2L].far = false },
        )
        for ((field, change) in changes) {
            val altered = world.copy().also(change)
            assertNotEquals(world.fingerprint(), altered.fingerprint(), field)
            assertEquals(altered.fingerprint(), altered.copy().fingerprint(), "A copy keeps the $field")
        }
    }
}
