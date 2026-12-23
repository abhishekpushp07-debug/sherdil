package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.walk.Joint.*
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.PRONE_TICKS
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.guard
import app.sherdil.rules.headingOf
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ProneTest {
    /** A field where he already is in that stance. */
    private fun from(stance: Stance) = field().also { it.soldier.stance = stance }

    /** Where he comes from when he lies: found so, or down by the button from his feet or from a crouch. */
    private val waysDown = listOf(null, Stance.STAND, Stance.CROUCH)

    /** A man who lies in [world], and who is drawn from the start. */
    private fun lies(world: World, from: Stance?): Walker {
        world.soldier.stance = from ?: Stance.PRONE
        val walker = Walker(world.soldier.id, seed = 7).also { it.observe(world) }
        if (from != null) repeat(25) { Rules.BASE.step(world, Input(stance = Stance.PRONE)); walker.observe(world) }
        return walker
    }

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
        // Both knees, then one hand after the other, then the elbows.
        val turns = listOf(RIGHT_KNEE, LEFT_KNEE, RIGHT_WRIST, LEFT_WRIST, RIGHT_ELBOW, LEFT_ELBOW).map { take.firstLoaded(it) }
        assertTrue(turns.first() > 1 && turns.zipWithNext().all { (a, b) -> a < b }, "Knees, hands and elbows come down at $turns")
        val end = take.atTick(PRONE_TICKS)
        assertTrue(end[HEAD].y < 0.5, "His head is at ${end[HEAD].y} m")
        assertTrue(end.loaded.containsAll(listOf(LEFT_ELBOW, RIGHT_ELBOW, LEFT_KNEE, RIGHT_KNEE)), "He lies on ${end.loaded}")
        assertTrue(take.atTick(PRONE_TICKS - 1)[PELVIS].y - end[PELVIS].y > 0.002, "He is down on the tick of the change and not before")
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
        // Behind the cover his boots may miss their places by a centimetre.
        check("to the cover", take.ticks(1, 59), slide = 0.01)
        check("down again", take.ticks(62, 110), hop = 0.09)
    }

    @Test fun `Rise · behind his cover he comes up no higher than he sits there`() {
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, 49.4, 20.0, 0.6))
        for (from in waysDown) {
            val world = Scenario("wall", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOf(wall)).world(seed = 7)
            val walker = lies(world, from)
            val moments = mutableListOf(walker.sample(1.0))
            repeat(40) {
                Rules.BASE.step(world, Input(aad = true))
                walker.observe(world)
                assertEquals(Guard.DUCKED, world.soldier.guard, "The rules protect him from the first tick")
                for (i in 1..8) moments += walker.sample(i / 8.0)
            }
            val take = Take(moments.map(::figure), emptyList(), emptyList(), perTick = 8)
            val helmet = StillMeasure(moments, DT / 8, List(moments.size) { (it + 7L) / 8 }).helmetHeights()
            for (f in helmet.indices) {
                assertTrue(helmet[f] < 1.0, "Down from $from: his helmet is at ${helmet[f]} m in tick ${f / 8.0}")
                assertTrue(helmet.take(f + 1).max() - helmet[f] < 0.02, "Down from $from: his helmet sinks again to ${helmet[f]} m in tick ${f / 8.0}")
            }
            check("down from $from, behind the wall", take)
            val end = take.atTick(19)
            for (boot in listOf(LEFT_TOE, RIGHT_TOE)) for (tick in 20..40) assertTrue((take.atTick(tick)[boot] - end[boot]).length < 0.004, "Down from $from: he steps again: $boot at tick $tick")
        }
    }

    @Test fun `Prone · before a wall he lies further back and no part of him enters it`() {
        val edge = 50.0
        val wall = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, edge - 0.6, 20.0, 0.6))
        for (away in listOf(0.35, 0.5, 0.8, 1.1)) for ((name, up) in listOf("stand" to Input(stance = Stance.STAND), "crouch" to Input(stance = Stance.CROUCH), "duck" to Input(aad = true))) {
            val world = Scenario("wall", Size(100.0, 100.0), Vec2(50.0, edge + away), cover = listOf(wall)).world(seed = 7)
            val walker = Walker(world.soldier.id, seed = 7).also { it.observe(world) }
            val moments = mutableListOf(walker.sample(1.0))
            for (tick in 1..55) {
                Rules.BASE.step(world, if (tick <= 25) Input(stance = Stance.PRONE) else up)
                walker.observe(world)
                for (i in 1..8) moments += walker.sample(i / 8.0)
            }
            fun into(man: List<Moment>) = StillMeasure(man, DT / 8, List(man.size) { (it + 7L) / 8 }).into { at -> if (at.y > 1.0) -1.0 else edge - at.z }
            // How he sits behind his cover in the end is not the matter here.
            val sits = into(moments.takeLast(8)).value
            into(moments).let { assertTrue(it.value < sits + 5, "$name, $away m away, into the wall: $it, and $sits when he is up") }
            check("$name, $away m away", Take(moments.map(::figure), emptyList(), emptyList(), perTick = 8), hop = 0.09)
        }
    }

    @Test fun `Prone · his helmet only sinks, his arms give, and he lies low with his head up`() {
        // From a crouch, standing, and at every part of a running stride.
        for ((name, stance, run) in listOf(Triple("crouched", Stance.CROUCH, 0), Triple("standing", Stance.STAND, 0)) + (30..41).map { Triple("running at $it", Stance.STAND, it) }) {
            val world = from(stance)
            val walker = Walker(world.soldier.id, seed = 7).also { it.observe(world) }
            repeat(run) { Rules.BASE.step(world, stick(Gait.RUN)); walker.observe(world) }
            val frames = mutableListOf(walker.sample(1.0))
            repeat(PRONE_TICKS) {
                Rules.BASE.step(world, stick(if (run > 0) Gait.RUN else Gait.STILL).copy(stance = Stance.PRONE))
                walker.observe(world)
                for (i in 1..4) frames += walker.sample(i / 4.0)
            }
            val measure = StillMeasure(frames, DT / 4, List(frames.size) { (it + 3L) / 4 })
            val helmet = measure.helmetHeights()
            for (f in 1..helmet.lastIndex) assertTrue(helmet[f] - helmet.take(f).min() < 0.025, "$name: his helmet rises to ${helmet[f]} m in frame $f")
            for (f in 4..helmet.lastIndex) assertTrue(helmet[f - 4] - helmet[f] < 0.2, "$name: his helmet falls ${helmet[f - 4] - helmet[f]} m in the tick to frame $f")
            for (side in Side.entries) {
                val man = figure(frames.first { Load(Prop.PALM, side) in it.props })
                fun joint(part: String) = man[Joint.valueOf("${side}_$part")]
                val bent = 180 - Math.toDegrees(Math.acos((joint("SHOULDER") - joint("ELBOW")).unit() dot (joint("WRIST") - joint("ELBOW")).unit()))
                assertTrue(bent in 20.0..45.0, "$name: the $side elbow is bent $bent degrees when its palm comes down")
                val ahead = (joint("WRIST") - joint("SHOULDER")).let { Math.hypot(it.x, it.z) }
                assertTrue(ahead in 0.15..0.25, "$name: the $side hand comes down $ahead m before its shoulder")
            }
            val eyes = solve(frames.last().pose, frames.last().placement)[Socket.EYES].at.y
            assertTrue(eyes < 0.38, "$name: lying, his eyes are at $eyes m")
            for (side in Side.entries) {
                val heels = frames.map { figure(it)[Joint.valueOf("${side}_HEEL")].y }
                // The hip turns out by 50 degrees and no more, so a boot that lies on the ground has its heel this high.
                assertTrue(heels.last() < 0.12, "$name: lying, his $side heel is ${heels.last()} m up")
                val falls = frames.indexOfLast { Load(Prop.ELBOW, side) !in it.props }
                for (f in falls + 1..heels.lastIndex) assertTrue(heels[f] < heels[falls] + 0.003, "$name: his $side heel flicks up to ${heels[f]} m in frame $f")
                assertTrue(abs(measure.lowestBoot(side)) < 0.01, "$name: lying, his $side boot ends ${measure.lowestBoot(side)} m above the ground")
            }
            fun atMost(limit: Double, what: String, fault: Fault) = assertTrue(fault.value <= limit, "$name, $what: $fault")
            atMost(2.0, "slide", measure.slide())
            atMost(25.0, "sunk", measure.sunk())
            atMost(15.0, "hover", measure.hover())
            atMost(1.0, "limits", measure.beyondLimits())
            // A runner may be in the air when he decides.
            atMost(if (run > 0) 75.0 else 0.0, "aloft", measure.aloft())
            // He falls onto his hands.
            atMost(170.0, "tipping", measure.tipping())
        }
    }

    @Test fun `Prone · a man who moves on his belly stays down and goes with his body`() {
        for (from in waysDown) for (way in listOf(Vec2(0.0, -1.0), Vec2(1.0, 0.0), Vec2(0.0, 1.0))) {
            val world = from(from ?: Stance.PRONE)
            val start = if (from == null) 0 else 25
            val take = film(world, start + 120) { lying(if (it <= start) Vec2(0.0, 0.0) else way)(it) }.ticks(start + 1, start + 120)
            check("down from $from, to $way", take)
            assertTrue(take.figures.all { it[HEAD].y < 0.5 }, "down from $from, to $way: he stays down")
            val hips = take.figures.last()[PELVIS]
            assertTrue(Math.hypot(hips.x - world.soldier.pos.x, hips.z - world.soldier.pos.y) < 0.12, "to $way: his hips are at $hips and his body is at ${world.soldier.pos}")
        }
    }

    @Test fun `Prone · a foe who changes his mind at any moment never jumps`() {
        for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (every in listOf(1, 2, 5, 7, 11, 16)) {
            val world = field(foes = listOf(ScenarioFoe(5, FoeKind.PEHREDAR, Vec2(80.0, 20.0))))
            val foe = world.foes.single()
            check("$stance, every $every", film(world, 90, who = 5) {
                foe.stance = if (it < 50 && it / every % 2 == 1) Stance.PRONE else stance
                Input()
            }, hop = 0.08)
        }
    }

    @Test fun `Rise · however he turns while he gets up, he is never seen to turn at once`() {
        val sides = (0..7).map { forward(it * Math.PI / 4) }
        for (stance in listOf(Stance.STAND, Stance.CROUCH)) for ((i, side) in sides.withIndex()) for (from in waysDown) for (every in listOf(100, 9, 4)) {
            val world = field()
            val walker = lies(world, from)
            fun heading() = walker.sample(1.0).let { m -> (solve(m.pose, m.placement)[Bone.PELVIS].turn * Vec3.RIGHT).let { headingOf(Vec2(it.x, it.z)) } }
            var before = heading()
            for (tick in 1..25) {
                val way = if (tick / every % 2 == 0) side else side * -1.0
                Rules.BASE.step(world, Input(mx = way.x, my = way.y, stance = stance))
                walker.observe(world)
                val now = heading()
                val turned = abs(Math.toDegrees(turn(before, now)))
                // On his feet again he turns as fast as any man who stands.
                assertTrue(turned < if (tick <= PRONE_TICKS) 8 else 32, "$stance, down from $from, side $i, back every $every: he turns $turned degrees in tick $tick")
                before = now
            }
        }
    }

    @Test fun `Rise · both palms leave the ground before his helmet is at full height on the last tick`() {
        for (from in waysDown) for (stance in listOf(Stance.STAND, Stance.CROUCH)) {
            val world = field()
            val walker = lies(world, from)
            val frames = mutableListOf(walker.sample(1.0))
            var last = 0
            while (last < 60 && (last == 0 || world.soldier.change != null)) {
                Rules.BASE.step(world, Input(stance = stance))
                walker.observe(world)
                for (i in 1..4) frames += walker.sample(i / 4.0)
                last++
            }
            assertEquals(stance, world.soldier.stance)
            val helmet = StillMeasure(frames, DT / 4, List(frames.size) { (it + 3L) / 4 }).helmetHeights()
            val upright = from(stance).let { there -> Walker(there.soldier.id, seed = 7).also { it.observe(there) }.sample(1.0) }
            val full = StillMeasure(List(3) { upright }, DT, listOf(0, 1, 2)).helmetHeights().last()
            assertEquals(full, helmet.last(), 0.03, "$stance: his helmet on the last tick")
            assertTrue(helmet[helmet.lastIndex - 4] < full - 0.02, "$stance: he is not up a tick before: ${helmet[helmet.lastIndex - 4]} m of $full m")
            for (f in 1..helmet.lastIndex) assertTrue(helmet.take(f).max() - helmet[f] < 0.03, "$stance: his helmet drops to ${helmet[f]} m in frame $f")
            Rules.BASE.step(world, Input(stance = stance))
            walker.observe(world)
            for (joint in Joint.entries) (figure(walker.sample(1.0))[joint] - figure(frames.last())[joint]).length.let { assertTrue(it < 0.03, "$stance: up again, $joint moves $it m in the next tick") }
            for (side in Side.entries) {
                val lets = frames.indexOfLast { Load(Prop.PALM, side) in it.props }
                val palm = frames.drop(frames.size - 5).minOf { figure(it)[Joint.valueOf("${side}_WRIST")].y }
                assertTrue(lets in 0..frames.size - 9 && palm > 0.3, "$stance: the $side palm lets go in frame $lets of ${frames.size} and ends $palm m up")
            }
        }
    }
}
