package app.sherdil.ai.n027

import app.sherdil.ai.n026.withMorale
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.math.max
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** A far man of the whole game beside his twin, who is the same man in the same game without a director. */
class RealTwinDirectorTest {
    private val wall = Shape.Box(100.0, 260.0, 200.0, 1.0)
    private val beats = mapOf(
        "round a crate" to (listOf(Vec2(200.0, 310.0), Vec2(215.0, 310.0)) to listOf(Shape.Box(207.0, 309.5, 1.0, 1.0))),
        "round a wall" to (listOf(Vec2(200.0, 309.0), Vec2(200.0, 316.0)) to listOf(Shape.Box(190.0, 311.0, 20.0, 1.0))),
        "over an open square" to (listOf(Vec2(200.0, 310.0), Vec2(208.0, 310.0), Vec2(208.0, 318.0), Vec2(200.0, 318.0)) to emptyList()),
    )

    private fun world(id: Long, points: List<Vec2>, cover: List<Shape>) = World(
        seed = 7, size = Size(500.0, 500.0), soldier = Soldier(0, Vec2(200.0, 200.0), Player.HP), nextId = 1_000,
        cover = cover.mapIndexed { index, shape -> Cover(1L + index, CoverKind.BRICK_WALL, shape, 1_000.0) },
    ).also { it.foes += Foe(id, FoeKind.PEHREDAR, points[0], 80.0, Routine.Patrol(points)) }

    /** The widest gap to the twin in a minute. In every so many ticks the soldier picks him as his target, which wakes him for that tick. */
    private fun widest(id: Long, beat: String, every: Int?): Double {
        val (points, cover) = beats.getValue(beat)
        val world = world(id, points, cover + wall)
        val twin = world.copy()
        val man = world.foes[0]
        var most = 0.0
        val reached = mutableSetOf<Int>()
        repeat(1_800) { tick ->
            val picked = every != null && tick % every == every - 1
            Rules.BASE.withDirector().step(world, Input(tap = id.takeIf { picked }, holdFire = true))
            Rules.BASE.withMorale().step(twin, Input(holdFire = true))
            assertEquals(!picked, world.isFar(man), "Tick $tick")
            val gap = distance(man.pos, twin.foes[0].pos)
            if (picked) assertEquals(0.0, gap, 1e-9, "$beat: awake at tick $tick he is where his twin is")
            most = max(most, gap)
            points.indices.filterTo(reached) { distance(man.pos, points[it]) < 0.01 }
        }
        assertEquals(points.size, reached.size, "$beat: he comes to every point")
        return most
    }

    @Test
    fun `Director · a far man walks the beat of his near twin`() {
        for (beat in beats.keys) {
            val gaps = (600L..605L).map { widest(it, beat, null) }
            assertTrue(gaps.all { it <= 0.3 }, "$beat: $gaps")
        }
    }

    @Test
    fun `Director · a far man who wakes again and again loses no tick`() {
        for (beat in beats.keys) for (every in listOf(20, 7)) {
            val gaps = (600L..605L).map { widest(it, beat, every) }
            assertTrue(gaps.all { it <= 0.3 }, "$beat, awake every $every: $gaps")
        }
    }

    @Test
    fun `Director · a far man in sight walks round a crate without a stutter`() {
        val (points, cover) = beats.getValue("round a crate")
        val world = world(600, points, cover)
        val twin = world.copy()
        val man = world.foes[0]
        var seen = 0
        repeat(1_800) { tick ->
            Rules.BASE.withDirector().step(world, Input(holdFire = true))
            Rules.BASE.withMorale().step(twin, Input(holdFire = true))
            assertTrue(world.isFar(man))
            if (man.id in world.visible) {
                seen++
                assertEquals(0.0, distance(man.pos, twin.foes[0].pos), 1e-9, "Tick $tick")
            }
        }
        assertTrue(seen > 1_000, "He is in sight for $seen ticks")
    }

    /** A mission may keep a man near by its own rule. He then lives every tick, so he owes none when the rule lets him go. */
    @Test
    fun `Director · a man whom another rule kept near does not jump`() {
        val (points, cover) = beats.getValue("over an open square")
        for (stage in listOf(Stage.NOISE, Stage.SENSES, Stage.AI)) {
            val world = world(601, points, cover + wall)
            val twin = world.copy()
            val man = world.foes[0]
            val rules = Rules.BASE.withDirector().with(stage) { if (it.tick in 100..700) Senses.of(it)[man].far = false }
            var kept = 0
            repeat(1_000) { tick ->
                val before = man.pos
                rules.step(world, Input(holdFire = true))
                Rules.BASE.withMorale().step(twin, Input(holdFire = true))
                if (tick in 100..700 && !world.isFar(man)) kept++
                assertTrue(distance(before, man.pos) <= 0.3, "$stage, tick $tick: he moved ${distance(before, man.pos)} m")
                assertTrue(distance(man.pos, twin.foes[0].pos) <= 0.6, "$stage, tick $tick: ${distance(man.pos, twin.foes[0].pos)} m from his twin")
            }
            assertEquals(601, kept, "The other rule really kept him near")
        }
    }

    /** A rule that keeps him near only now and then, in single ticks, must not cost him the ticks he still owes. */
    @Test
    fun `Director · a man kept near now and then loses no step`() {
        val (points, cover) = beats.getValue("over an open square")
        // In SENSES he would think before he has paid, so a mission says it in NOISE.
        for (stage in listOf(Stage.NOISE, Stage.AI)) for (every in listOf(7L, 20L)) {
            val world = world(601, points, cover + wall)
            val twin = world.copy()
            val man = world.foes[0]
            val rules = Rules.BASE.withDirector().with(stage) { if (it.tick % every == 0L) Senses.of(it)[man].far = false }
            var far = 0
            repeat(1_800) { tick ->
                val before = man.pos
                rules.step(world, Input(holdFire = true))
                Rules.BASE.withMorale().step(twin, Input(holdFire = true))
                if (world.isFar(man)) far++
                assertTrue(distance(before, man.pos) <= 0.3, "$stage, every $every, tick $tick: he moved ${distance(before, man.pos)} m")
                assertTrue(distance(man.pos, twin.foes[0].pos) <= 0.6, "$stage, every $every, tick $tick: ${distance(man.pos, twin.foes[0].pos)} m from his twin")
            }
            assertTrue(far > 1_000, "He was far in only $far ticks")
        }
    }
}
