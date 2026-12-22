package app.sherdil.ai.n027

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.contains
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.lineOfSight
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DirectorTest {
    @Test
    fun `Director · one function scales reaction skill and damage`() {
        val rifleman = Difficulty.entries.map { tuned(FoeKind.BANDOOKCHI, it) }
        listOf(1.26, 0.9, 0.72, 0.585).zip(rifleman) { react, tuned -> assertEquals(react, tuned.react, 1e-9) }
        listOf(11.9, 17.0, 23.8, 30.6).zip(rifleman) { hurt, tuned -> assertEquals(hurt, Weapon.AK.damage * tuned.damage, 1e-9) }

        val kinds = Design.rows("enemies")
        val levels = Design.rows("difficulty")
        assertEquals(kinds.keys, FoeKind.entries.map { it.id }.toSet())
        assertEquals(levels.keys, Difficulty.entries.map { it.name.lowercase() }.toSet())
        for (kind in FoeKind.entries) for (difficulty in Difficulty.entries) {
            val man = kinds.getValue(kind.id)
            val level = levels.getValue(difficulty.name.lowercase())
            val authored = Tuned(
                man.number("react") * level.number("reaction"),
                man.number("skill") * level.number("skill"),
                level.number("enemy_damage"),
            )
            assertEquals(authored, tuned(kind, difficulty), "$kind on $difficulty")
        }
    }

    /** Men on a grid with a wall beside each and a beat to walk, then an intel man, a radio man and a leader. */
    private fun camp(extras: Int) = Scenario(
        id = "camp",
        size = Size(120.0, 120.0),
        soldier = Vec2(60.0, 110.0),
        cover = List(extras) { ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(it % 10 * 10.0 + 6.0, it / 10 * 10.0 + 3.0, 1.0, 4.0)) },
        foes = List(extras) {
            val at = Vec2(it % 10 * 10.0 + 5.0, it / 10 * 10.0 + 5.0)
            ScenarioFoe(1L + it, FoeKind.BANDOOKCHI, at, Routine.Patrol(listOf(at, Vec2(at.x, at.y + 3.0))))
        } + ScenarioFoe(INTEL, FoeKind.BANDOOKCHI, Vec2(20.0, 80.0)) +
            ScenarioFoe(902, FoeKind.RADIOWALA, Vec2(40.0, 80.0)) + ScenarioFoe(903, FoeKind.SARDAR, Vec2(60.0, 80.0)),
    )

    @Test
    fun `Director · enemy numbers scale by level`() {
        val named = setOf(INTEL, 902L, 903L)
        fun Scenario.at(level: Difficulty, seed: Long = 7) = worldAtLevel(seed, Options(level), setOf(INTEL))
        fun extras(count: Int) = Difficulty.entries.map { level -> camp(count).at(level).foes.count { it.id !in named } }
        assertEquals(listOf(16, 20, 23, 25), extras(20))
        assertEquals(listOf(8, 10, 12, 13), extras(10))
        // 57.5 is just under a half when it is worked out in doubles.
        assertEquals(58, extras(50)[Difficulty.COMMANDO.ordinal])
        assertEquals(listOf(0, 0, 0, 0), extras(0))

        val camp = camp(20)
        val authored = camp.foes.associateBy { it.id }
        for (level in Difficulty.entries) for (seed in 1L..50L) {
            val world = camp.at(level, seed)
            assertEquals(world.fingerprint(), camp.at(level, seed).fingerprint())
            assertNull(world.problem())
            assertTrue(world.foes.map { it.id }.containsAll(named))
            for (foe in world.foes) assertTrue(world.cover.none { foe.pos in it.shape }, "Foe ${foe.id} stands in cover")
            for (copy in world.foes.filter { it.id !in authored }) {
                val original = camp.foes.single { it.routine == copy.routine && it.kind == copy.kind }
                assertEquals(2.0, distance(original.pos, copy.pos), 1e-9)
                assertTrue(distance(copy.pos, world.soldier.pos) >= distance(original.pos, world.soldier.pos))
                assertTrue(world.foes.none { it !== copy && distance(it.pos, copy.pos) < 0.7 }, "Two men in one place")
            }
        }
        val men = (1L..10L).map { seed -> camp.at(Difficulty.RANGROOT, seed).foes.map { it.id } }
        assertTrue(men.distinct().size > 5, "The seed chooses who stays")
        val normal = camp.at(Difficulty.JAWAN)
        assertEquals(camp.world(7).fingerprint(), normal.fingerprint(), "The standard level changes nothing")
        assertEquals(normal.rng.next(), camp.at(Difficulty.SHERDIL).rng.next(), "Choosing men does not use up the run's chances")

        assertFailsWith<IllegalArgumentException> { camp.worldAtLevel(7, named = setOf(12_345L)) }
    }

    @Test
    fun `Director · a man without room is not copied`() {
        // The first man fills a closet. The second has a free side only toward the soldier.
        val closet = listOf(Shape.Box(8.0, 8.0, 4.0, 0.5), Shape.Box(8.0, 11.5, 4.0, 0.5), Shape.Box(8.0, 8.0, 0.5, 4.0), Shape.Box(11.5, 8.0, 0.5, 4.0))
        fun scenario(vararg men: Vec2) = Scenario(
            "closet", Size(60.0, 60.0), soldier = Vec2(10.0, 50.0),
            cover = closet.map { ScenarioCover(CoverKind.BRICK_WALL, it) },
            foes = men.mapIndexed { index, at -> ScenarioFoe(1L + index, FoeKind.PEHREDAR, at) },
        )
        val boxedIn = Vec2(10.0, 10.0)
        for (seed in 1L..20L) {
            val world = scenario(boxedIn, Vec2(40.0, 30.0)).worldAtLevel(seed, Options(Difficulty.SHERDIL))
            assertEquals(3, world.foes.size)
            assertEquals(2.0, distance(Vec2(40.0, 30.0), world.foes.last().pos), 1e-9)
        }
        val failure = assertFailsWith<IllegalStateException> {
            scenario(boxedIn, boxedIn).worldAtLevel(1, Options(Difficulty.SHERDIL))
        }
        assertTrue("closet" in failure.message.orEmpty())
    }

    /** The soldier stands at 200, 200 on open ground, with whatever cover the test needs. */
    private fun field(vararg cover: Pair<CoverKind, Shape>, weather: Weather = Weather.CLEAR) = Scenario(
        "field", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0), cover = cover.map { ScenarioCover(it.first, it.second) }, weather = weather,
    ).world(seed = 7)

    private fun north(metres: Double) = Vec2(200.0, 200.0 - metres)

    @Test
    fun `Director · entry needs distance and no sight`() {
        val authored = Design.section("view", "entry")
        assertEquals(authored.number("min_m"), Entry.MIN_METRES)
        assertEquals(authored.number("sight_m"), Entry.SIGHT_METRES)

        // Whatever the soldier does and whatever the weather, the answers stay the same.
        fun check(world: World, expected: Map<Vec2, Boolean>) {
            for (heading in 0..3) for (stance in Stance.entries) {
                world.soldier.heading = heading * PI / 2
                world.soldier.stance = stance
                for ((point, fair) in expected) assertEquals(fair, fairPoint(world, point), "$point, heading $heading, $stance")
            }
        }
        for (weather in Weather.entries) {
            check(
                field(weather = weather),
                mapOf(
                    north(0.0) to false, north(24.0) to false, north(60.0) to false, north(149.0) to false,
                    north(150.0) to false, north(151.0) to true, north(200.0) to true, north(200.5) to false,
                    Vec2(200.0, Double.NaN) to false,
                ),
            )
            val behindWall = mapOf(north(24.0) to false, north(25.0) to true, north(26.0) to true, north(60.0) to true, Vec2(200.0, 260.0) to false)
            check(field(CoverKind.STONE_WALL_HIGH to Shape.Box(150.0, 180.0, 100.0, 1.0), weather = weather), behindWall)
        }
        check(field(CoverKind.SANDBAG_WALL to Shape.Box(150.0, 180.0, 100.0, 1.0)), mapOf(north(60.0) to false))

        val boulder = field(CoverKind.BOULDER to Shape.Circle(200.0, 100.0, 5.0), CoverKind.BOULDER to Shape.Circle(200.0, 20.0, 5.0))
        check(boulder, mapOf(north(95.0) to false, north(100.0) to false, north(180.0) to false, north(106.0) to true))
        // Low cover on a bank hides a man from someone a little higher, yet he looks out over it.
        val bank = Scenario(
            "bank", Size(400.0, 400.0), soldier = Vec2(200.0, 200.0),
            cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(150.0, 175.4, 100.0, 1.0))),
            zones = listOf(
                Zone(Shape.Box(100.0, 180.0, 200.0, 50.0), Surface.GROUND, ground = 2.9),
                Zone(Shape.Box(150.0, 175.0, 100.0, 2.0), Surface.GROUND, ground = 0.7),
            ),
        ).world(seed = 7)
        assertFalse(lineOfSight(bank, bank.soldier.pos, 1.6, north(26.0), 1.6))
        check(bank, mapOf(north(26.0) to false))
    }

    private companion object {
        const val INTEL = 901L
    }
}
