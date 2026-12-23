package app.sherdil.ai.squads

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals

class DoorTest {
    @Test
    fun `Squad · men who meet in a door all get through`() {
        // The only way between the two yards is a door of a metre and a half. Three men on each side are told of a place on the other.
        val men = List(6) { man(it + 1L, 45.0 + it % 3 * 2.5, if (it < 3) 40.0 else 60.0) }
        val walls = listOf(Shape.Box(0.0, 50.0, 47.0, 1.0), Shape.Box(48.5, 50.0, 51.5, 1.0)).map { ScenarioCover(CoverKind.BRICK_WALL, it) }
        val yards = Scenario("door", Size(100.0, 100.0), soldier = Vec2(95.0, 5.0), cover = walls, foes = men)
        val two = listOf(PlannedSquad(1, listOf(1, 2, 3)), PlannedSquad(2, listOf(4, 5, 6)))
        for (squads in listOf(two, listOf(PlannedSquad(1, (1L..6L).toList())))) for (seed in 1L..3L) {
            val world = yards.copy(setups = listOf(SquadPlan(squads))).world(seed)
            play(world, 1)
            for (foe in world.foes) {
                val squad = Squads.of(world)[foe]!!
                val place = Vec2(48.0, if (foe.id < 4) 65.0 else 35.0)
                brief(world, foe, squad.members.single { it.id == foe.id }, squad, Contact(place, seen = 0, message = 1))
            }
            val through = sortedMapOf<Long, Long>()
            repeat(1_800) {
                play(world, 1)
                for (foe in world.foes) if (if (foe.id < 4) foe.pos.y > 51.5 else foe.pos.y < 49.5) through.putIfAbsent(foe.id, world.tick)
            }
            println("door, squads ${squads.size}, seed $seed: through at $through")
            assertEquals((1L..6L).toSet(), through.keys.toSet(), "Squads ${squads.size}, seed $seed")
        }
    }
}
