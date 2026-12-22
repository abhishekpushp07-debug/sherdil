package app.sherdil.ai.senses

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Vec2
import app.sherdil.rules.canSee
import com.google.gson.JsonParser
import kotlin.test.Test
import kotlin.test.assertEquals

class FoesTest {
    @Test
    fun `Foes · one table equals the design`() {
        val design = JsonParser.parseString(repoText("design2/enemies.json")).asJsonArray.map { it.asJsonObject }
        val numbers = listOf("hp", "skill", "react", "vision", "cone", "speed")
        assertEquals(12, design.size)
        assertEquals(
            design.map { row -> listOf(row["id"].asString, row["weapon"].asString, row["squad"].asString) + numbers.map { row[it].asDouble } },
            FoeKind.entries.map {
                listOf(it.id, it.weapon.id, it.squad.name.lowercase(), it.hp, it.skill, it.react, it.sight, it.cone, it.speed)
            },
        )

        // Sight and health read this table: only the marksman sees a standing man 200 m away.
        for (kind in FoeKind.entries) {
            val world = duel(200.0, kind)
            assertEquals(kind == FoeKind.NISHANCHI, canSee(world, world.foes[0], world.soldier), kind.id)
            assertEquals(kind.hp, world.foe(world.addFoe(kind, Vec2(1.0, 1.0)))?.hp)
        }
    }
}
