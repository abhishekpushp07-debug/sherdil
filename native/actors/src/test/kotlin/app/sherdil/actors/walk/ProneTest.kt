package app.sherdil.actors.walk

import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.PRONE_TICKS
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProneTest {
    /** A field where he already is in that stance. */
    private fun from(stance: Stance) = field().also { it.soldier.stance = stance }

    private fun lying(way: Vec2 = Vec2(0.0, 0.0)): (Int) -> Input = { Input(mx = way.x, my = way.y, stance = Stance.PRONE) }

    /** Eight frames to a tick: no joint jumps or enters the ground, and one that carries stays where it came down. A sole that carries is on the ground. */
    private fun check(name: String, take: Take, hop: Double = 0.07, slide: Double = 0.002) {
        val down = mutableMapOf<Joint, Vec3>()
        for (f in 1..take.figures.lastIndex) {
            val before = take.figures[f - 1]
            val now = take.figures[f]
            for (joint in Joint.entries) (now[joint] - before[joint]).length.let { assertTrue(it < hop, "$name: $joint jumps $it m in frame $f, tick ${1 + f / 8.0}") }
            for (joint in now.loaded intersect before.loaded) (now[joint] - before[joint]).length.let { assertTrue(it < slide, "$name: the loaded $joint slides $it m in frame $f, tick ${1 + f / 8.0}") }
            down.keys.retainAll(now.loaded)
            for (joint in now.loaded) (now[joint] - down.getOrPut(joint) { now[joint] }).length.let { assertTrue(it < 2 * slide, "$name: the loaded $joint is $it m from where it came down, tick ${1 + f / 8.0}") }
            for (joint in now.loaded) if (joint.name.takeLast(4) in listOf("HEEL", "BALL", "_TOE")) assertTrue(now[joint].y < 0.005, "$name: the loaded $joint is ${now[joint].y} m up, tick ${1 + f / 8.0}")
            for (joint in Joint.entries) now[joint].y.let { assertTrue(it > -0.012, "$name: $joint is at $it m in frame $f, tick ${1 + f / 8.0}") }
        }
        take.measure.boneError().let { assertTrue(it.value < 0.5, "$name: $it") }
    }

    private fun Take.firstLoaded(joint: Joint) = figures.indexOfFirst { joint in it.loaded } / 8.0 + 1

    @Test fun `Prone · knees and forearms take his weight in turn and his head ends below half a metre`() {
        val world = from(Stance.CROUCH)
        val take = film(world, PRONE_TICKS, input = lying())
        assertEquals(Stance.PRONE, world.soldier.stance)
        val turns = listOf(minOf(take.firstLoaded(LEFT_KNEE), take.firstLoaded(RIGHT_KNEE)), take.firstLoaded(LEFT_WRIST), maxOf(take.firstLoaded(LEFT_KNEE), take.firstLoaded(RIGHT_KNEE)), take.firstLoaded(LEFT_ELBOW))
        assertTrue(turns.all { it > 1 } && turns.zipWithNext().all { (a, b) -> a < b }, "Knee, hands, knee and elbows come down at $turns")
        val end = take.atTick(PRONE_TICKS)
        assertTrue(end[HEAD].y < 0.5, "His head is at ${end[HEAD].y} m")
        assertTrue(end.loaded.containsAll(listOf(LEFT_ELBOW, RIGHT_ELBOW, LEFT_KNEE, RIGHT_KNEE)), "He lies on ${end.loaded}")
        assertTrue(take.atTick(PRONE_TICKS - 1)[PELVIS].y - end[PELVIS].y > 0.01, "He is down on the tick of the change and not before")
        check("crouched", take)
    }

    @Test fun `Prone · from his feet nothing jumps and nothing enters the ground`() {
        for (gait in Gait.entries) for (start in 30..41) {
            val way = stick(gait)
            check("$gait at $start", film(field(), start + 24) { if (it < start) way else lying(Vec2(way.mx, way.my))(it) }.ticks(start, start + 24), hop = 0.09)
        }
    }

    @Test fun `Prone · a man who thinks better of it gets back on both boots without a jump`() {
        for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (turn in 2..PRONE_TICKS) {
            val take = film(from(stance), 60) { if (it < turn) Input(stance = Stance.PRONE) else if (it == turn) Input(stance = stance) else Input() }
            check("$stance, back at $turn", take)
            val end = take.figures.last()
            assertTrue(Side.entries.all { side -> Joint.valueOf("${side}_HEEL") in end.loaded }, "$stance, back at $turn: he ends on ${end.loaded}")
        }
    }

    @Test fun `Prone · nothing jumps when he turns on the way down`() {
        for (way in listOf(Vec2(0.0, 1.0), Vec2(-1.0, 0.0), Vec2(-0.7, -0.7))) for (start in 30..41) {
            check("to $way at $start", film(field(), start + 24) { if (it < start) stick(Gait.RUN) else lying(way)(it) }.ticks(start, start + 24), hop = 0.09)
        }
    }

    @Test fun `Prone · a foe whose stance changes at once goes down and up like anybody`() {
        val world = field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(80.0, 20.0))))
        val foe = world.foes.single()
        val take = film(world, 70, who = 5) {
            if (it == 10) foe.stance = Stance.PRONE
            if (it == 40) foe.stance = Stance.STAND
            Input()
        }
        check("the foe", take)
        assertTrue(take.atTick(29)[HEAD].y < 0.5, "Lying, his head is at ${take.atTick(29)[HEAD].y} m")
        assertTrue(take.atTick(62)[HEAD].y > 1.5, "Up again, his head is at ${take.atTick(62)[HEAD].y} m")
    }

    @Test fun `Prone · a man who is first seen on his belly lies there`() {
        val take = film(from(Stance.PRONE), 5, input = lying())
        check("found lying", take)
        assertTrue(take.figures.all { it[HEAD].y < 0.5 && LEFT_ELBOW in it.loaded })
    }

    @Test fun `Prone · from his belly he goes behind cover and back without a jump`() {
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, 49.4, 20.0, 0.6))
        val world = Scenario("wall", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOf(wall)).world(seed = 7)
        val take = film(world, 110) {
            when {
                it < 25 -> Input(stance = Stance.PRONE)
                it < 60 -> Input(aad = true)
                else -> Input(my = 0.5, stance = Stance.PRONE)
            }
        }
        assertTrue(take.atTick(24)[HEAD].y < 0.5, "He lies first")
        assertTrue(take.atTick(59)[HEAD].y in 0.6..1.0, "Behind the sandbags his head is at ${take.atTick(59)[HEAD].y} m")
        assertTrue(take.atTick(100)[HEAD].y < 0.5, "He lies again")
        // Behind the cover his boots may miss their places by a centimetre. How he walks out of it is not measured here.
        check("to the cover", take.ticks(1, 59), slide = 0.01)
        check("down again", take.ticks(68, 110), hop = 0.09)
    }
}
