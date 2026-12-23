package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ScenarioTest {
    private val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(5.0, 5.0, 2.0, 0.6), id = 1)
    private val item = ScenarioItem(2, "bandage", Vec2(3.0, 3.0))
    private val foe = ScenarioFoe(3, FoeKind.BANDOOKCHI, Vec2(8.0, 8.0))
    private val fine = Scenario(
        "yard", Size(20.0, 20.0), Vec2(10.0, 10.0), cover = listOf(wall), items = listOf(item), foes = listOf(foe),
    )

    private fun oneProblem(expected: String, scenario: Scenario) = assertEquals(listOf(expected), scenario.problems())

    @Test
    fun `Scenario · cover outside the map is refused`() {
        assertEquals(emptyList(), fine.problems())
        oneProblem("Cover 1 is outside the map", fine.copy(cover = listOf(wall.copy(shape = Shape.Box(19.0, 5.0, 2.0, 1.0)))))
        oneProblem("Cover 1 is outside the map", fine.copy(cover = listOf(wall.copy(shape = Shape.Circle(1.0, 5.0, 1.1)))))
        oneProblem("Cover 1 is outside the map", fine.copy(cover = listOf(wall.copy(shape = Shape.Box(5.0, 19.5, 2.0, 0.6)))))
        for (shape in listOf(Shape.Box(-0.1, 5.0, 2.0, 1.0), Shape.Box(5.0, -0.1, 2.0, 1.0), Shape.Circle(19.0, 5.0, 1.1), Shape.Circle(5.0, 19.0, 1.1))) {
            oneProblem("Cover 1 is outside the map", fine.copy(cover = listOf(wall.copy(shape = shape))))
        }
        oneProblem("Item 2 is outside the map", fine.copy(items = listOf(item.copy(pos = Vec2(3.0, 20.1)))))
        oneProblem("Foe 3 is outside the map", fine.copy(foes = listOf(foe.copy(pos = Vec2(-0.1, 8.0)))))
        oneProblem("Duplicate id 3", fine.copy(items = listOf(item.copy(id = 3))))
        oneProblem("Duplicate id 1", fine.copy(foes = listOf(foe.copy(id = 1))))
        oneProblem("Soldier starts inside cover 1", fine.copy(soldier = Vec2(6.0, 5.3)))
        oneProblem("Soldier starts inside cover 9", fine.copy(cover = listOf(wall, wall.copy(id = 9, shape = Shape.Circle(10.0, 10.0, 1.0)))))
        oneProblem("Soldier starts inside cover 1", fine.copy(cover = listOf(wall.copy(shape = Shape.Circle(10.0, 11.5, 2.0)))))
        oneProblem("Foe 3 starts inside cover 1", fine.copy(foes = listOf(foe.copy(pos = Vec2(6.0, 5.3)))))
        // A man may lean on a wall or stand right against a boulder.
        assertEquals(emptyList(), fine.copy(foes = listOf(foe.copy(pos = Vec2(5.0, 5.3)))).problems())
        assertEquals(emptyList(), fine.copy(foes = listOf(foe.copy(pos = Vec2(16.0, 15.0))), cover = listOf(wall.copy(shape = Shape.Circle(15.0, 15.0, 1.0)))).problems())
        oneProblem("Foe 3 starts inside cover 1", fine.copy(foes = listOf(foe.copy(pos = Vec2(5.001, 5.3)))))
        oneProblem("Soldier starts inside cover #1", fine.copy(soldier = Vec2(6.0, 5.3), cover = listOf(wall.copy(id = null))))
    }

    @Test
    fun `Scenario · edges are inside and broken numbers are refused`() {
        assertEquals(emptyList(), fine.copy(cover = listOf(wall.copy(shape = Shape.Circle(2.0, 2.0, 2.0)))).problems())
        assertEquals(emptyList(), fine.copy(foes = listOf(foe.copy(pos = Vec2(20.0, 0.0)))).problems())
        oneProblem("Map has invalid dimensions", fine.copy(size = Size(Double.NaN, 20.0)))
        oneProblem("Cover 1 has invalid dimensions", fine.copy(cover = listOf(wall.copy(shape = Shape.Box(5.0, 5.0, 0.0, 1.0)))))
        oneProblem("Soldier starts outside the map", fine.copy(soldier = Vec2(Double.NaN, 1.0)))
        oneProblem("Foe 3 patrols outside the map", fine.copy(foes = listOf(foe.copy(routine = Routine.Patrol(listOf(Vec2(21.0, 1.0)))))))
    }

    @Test
    fun `Scenario · range is valid`() {
        val range = SCENARIOS.getValue("range")()
        assertEquals("range", range.id)
        assertEquals(emptyList(), range.problems())
        val distances = range.foes.map { (_, _, pos) ->
            val dx = pos.x - range.soldier.x
            val dy = pos.y - range.soldier.y
            sqrt(dx * dx + dy * dy)
        }
        assertEquals(3, distances.size)
        listOf(15.0, 45.0, 90.0).zip(distances).forEach { (want, got) -> assert(abs(want - got) < 1e-9) { "$want is $got" } }
    }

    @Test
    fun `Scenario · cover comes from known kinds`() {
        val placed = fine.copy(cover = CoverKind.entries.map { ScenarioCover(it.id, wall.shape) })
        assertEquals(emptyList(), placed.problems())
        assertEquals(CoverKind.entries.map { it to it.hp }, placed.world(seed = 7).cover.map { it.kind to it.hp })

        for (name in listOf("cloth_wall", "SANDBAG_WALL", "")) {
            val broken = fine.copy(cover = listOf(wall, ScenarioCover(name, wall.shape)))
            oneProblem("Cover #2 has unknown kind $name", broken)
            assertFailsWith<IllegalArgumentException> { broken.world(seed = 7) }
        }
        // Pieces without an id each get their own.
        assertNull(placed.world(seed = 7).problem())
        // One bad piece can need two repairs, and the author hears of both.
        assertEquals(
            listOf("Cover 9 has unknown kind cloth_wall", "Cover 9 is outside the map"),
            fine.copy(cover = listOf(ScenarioCover("cloth_wall", Shape.Circle(0.0, 0.0, 1.0), id = 9))).problems(),
        )
    }

    @Test
    fun `Scenario · foes scaled for one level never play on another`() {
        for (scaled in Difficulty.entries) for (played in Difficulty.entries) {
            val scenario = fine.copy(level = scaled)
            if (scaled == played) {
                assertEquals(fine.world(7, Options(played)).fingerprint(), scenario.world(7, Options(played)).fingerprint())
            } else {
                val refusal = assertFailsWith<IllegalArgumentException> { scenario.world(7, Options(played)) }
                assertEquals("Scenario yard is scaled for $scaled, not $played", refusal.message)
            }
        }
    }
}
