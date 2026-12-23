package app.sherdil.ai.n027

import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals

class BorderMenTest {
    /** An author may put men on the border itself. Each harder level still finds room for their copies. */
    @Test
    fun `Levels · men on the border of the map can be copied`() {
        fun men(x: Double) = Scenario(
            "border", Size(200.0, 200.0), Vec2(100.0, 100.0), foes = listOf(80.0, 90.0, 100.0).mapIndexed { i, y -> ScenarioFoe(1L + i, FoeKind.BANDOOKCHI, Vec2(x, y)) },
        ).let { scenario -> Difficulty.entries.map { scenario.atLevel(1, it).foes.size } }
        for (x in listOf(0.0, 0.2, 0.34, 0.35, 199.9)) assertEquals(men(50.0), men(x), "At $x")
    }
}
