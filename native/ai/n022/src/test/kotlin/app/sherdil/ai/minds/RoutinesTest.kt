package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import com.google.gson.JsonParser
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoutinesTest {
    private val a = Place("a", Vec2(10.0, 10.0))
    private val b = Place("b", Vec2(15.0, 10.0))
    private val c = Place("c", Vec2(12.0, 14.0))

    /** One man for each duty, who starts where the test says. */
    private fun camp(vararg men: Pair<Vec2, Duty>, kind: FoeKind = FoeKind.PEHREDAR, cover: List<Shape> = emptyList()): World {
        val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        for (shape in cover) world.addCover(CoverKind.BRICK_WALL, shape)
        val ids = men.map { (at, _) -> world.addFoe(kind, at) }
        world.assign(Roster(listOf(a, b, c), ids.zip(men.map { it.second }).toMap()))
        return world
    }

    /** The ends of his legs in the order he left them, and how long he stood at each. */
    private fun World.stops(ticks: Int): List<Pair<Vec2, Int>> {
        val foe = foes[0]
        val stops = mutableListOf<Pair<Vec2, Int>>()
        var stood = 0
        watch(ticks, speed = 1.4) {
            if (foe.velocity != AT_REST) stood = 0 else if (mind().there) stood++
            else if (stood > 0) {
                stops += foe.pos to stood
                stood = 0
            }
        }
        return stops
    }

    @Test
    fun `States · a patrol walks its places in order`() {
        val world = camp(Vec2(10.0, 12.0) to Duty.Patrol(listOf("a", "b", "c"), pause = 3.0))
        val stops = world.stops(1200)
        assertEquals(listOf(a, b, c, a, b).map { it.pos }, stops.take(5).map { it.first })
        for ((at, stood) in stops) assertTrue(stood in 89..91, "He stood $stood ticks at $at")
    }

    @Test
    fun `Routines · at each point he looks to both sides without a jump`() {
        val world = camp(Vec2(10.0, 12.0) to Duty.Patrol(listOf("a", "b"), pause = 3.0))
        val foe = world.foes[0]
        val looks = mutableListOf<Double>()
        world.watch(600) { if (world.mind().leg == 1 && world.mind().there) looks += turn(PI / 2, foe.heading) * 180 / PI }
        assertTrue(looks.max() in 44.0..45.5 && looks.min() in -45.5..-44.0, "He looked from ${looks.min()} to ${looks.max()}")
        assertTrue(looks.zipWithNext().all { (one, next) -> abs(next - one) < 4.0 }, "He jerks his head")
        assertTrue(abs(looks.last()) < 5.0)
    }

    @Test
    fun `Routines · he walks at a calm pace and shows it`() {
        val world = camp(a.pos to Duty.Patrol(listOf("b"), pause = 3.0))
        val foe = world.foes[0]
        world.watch(60)
        assertEquals(Pose.WALK, world.mind().pose)
        assertEquals(1.4, foe.velocity.x, 1e-6)
        world.watch(120)
        assertEquals(Pose.STAND to AT_REST, world.mind().pose to foe.velocity)
    }

    @Test
    fun `Routines · the pause is his own, or the one that suits his kind`() {
        fun pause(kind: FoeKind, own: Double?) = camp(a.pos to Duty.Patrol(listOf("a", "b"), own), kind = kind).stops(400).first().second
        assertEquals(120, pause(FoeKind.PEHREDAR, null))
        assertEquals(60, pause(FoeKind.DHAAVA, null))
        assertEquals(90, pause(FoeKind.PEHREDAR, 3.0))
        assertEquals(90, pause(FoeKind.DHAAVA, 3.0))
        val design = JsonParser.parseString(File(System.getProperty("repo"), "design2/enemies.json").readText()).asJsonArray
            .associate { it.asJsonObject["id"].asString to it.asJsonObject["unaware"].asJsonObject["does"].asString }
        assertTrue("pausing 4 s" in design.getValue("pehredar"))
        assertTrue("pausing 2 s" in design.getValue("dhaava"))
    }

    @Test
    fun `Routines · a patrol without a pause and one with a single point go on for ever`() {
        val restless = camp(a.pos to Duty.Patrol(listOf("a", "b", "c"), pause = 0.0))
        val legs = mutableListOf<Int>()
        restless.watch(900, speed = 1.4) { if (legs.lastOrNull() != restless.mind().leg) legs += restless.mind().leg }
        assertEquals(listOf(0, 1, 2, 0, 1, 2, 0), legs.take(7))
        for (points in listOf(listOf("b"), listOf("b", "b"))) for (pause in listOf(0.0, 3.0)) {
            val world = camp(a.pos to Duty.Patrol(points, pause))
            world.watch(900)
            assertEquals(b.pos, world.foes[0].pos)
        }
    }

    @Test
    fun `Routines · a point he cannot reach costs him a few seconds and not his beat`() {
        val world = camp(Vec2(10.0, 12.0) to Duty.Patrol(listOf("a", "b", "c"), pause = 1.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(12.5, 5.0, 0.4, 6.5))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(12.5, 11.0, 5.0, 0.4))
        assertEquals(listOf(a, c, a, c).map { it.pos }, world.stops(1800).take(4).map { it.first })
    }

    @Test
    fun `Routines · a man who can reach none of his points stands and looks round`() {
        val world = camp(Vec2(20.0, 20.0) to Duty.Patrol(listOf("a", "b"), pause = 4.0))
        for (box in listOf(Shape.Box(17.0, 17.0, 6.0, 0.4), Shape.Box(17.0, 22.6, 6.0, 0.4), Shape.Box(17.0, 17.0, 0.4, 6.0), Shape.Box(22.6, 17.0, 0.4, 6.0))) {
            world.addCover(CoverKind.BRICK_WALL, box)
        }
        var rests = 0
        world.watch(1800) { if (world.mind().there) rests++ }
        assertTrue(rests >= 600, "He pushed against the walls nearly all the time")
    }

    @Test
    fun `Routines · a man without a duty follows the routine of his scenario`() {
        val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        world.addFoe(FoeKind.PEHREDAR, Vec2(10.0, 12.0), Routine.Patrol(listOf(a.pos, b.pos)))
        assertEquals(listOf(a, b, a).map { it.pos }, world.stops(1000).take(3).map { it.first })
    }

    @Test
    fun `Routines · a man who stands keeps his first place and his first look`() {
        val home = Vec2(20.0, 20.0)
        for (duty in listOf(null, Duty.Stand)) {
            val world = if (duty == null) field(home) else camp(home to duty)
            val foe = world.foes[0]
            foe.heading = 1.0
            if (duty != null) world.assign(Roster(emptyList(), mapOf(1L to duty)))
            // Even when the very first tick already brings him news, his home is where he began.
            world.sense().aware = 35.0
            world.sense().hear(world, Vec2(25.0, 20.0))
            world.play()
            assertTrue(world.mind().state is State.Suspicious)
            foe.pos = Vec2(25.0, 20.0)
            foe.heading = -2.0
            world.sense().aware = 0.0
            world.watch(900)
            assertEquals(State.Routine, world.mind().state)
            assertEquals(home to 1.0, foe.pos to foe.heading)
        }
    }

    @Test
    fun `Routines · after a time far away he goes on with the same leg from where he stands`() {
        val duty = Duty.Patrol(listOf("a", "b", "c"), pause = 3.0)
        val world = camp(a.pos to duty)
        world.watch(90 + 60)
        assertEquals(1, world.mind().leg)
        world.sense().far = true
        world.play(900)
        world.foes[0].pos = Vec2(20.0, 20.0)
        world.sense().far = false
        val stops = world.stops(900)
        assertEquals(listOf(b, c).map { it.pos }, stops.take(2).map { it.first })

        // In the middle of a pause, the rest of the pause is still to come.
        val paused = camp(a.pos to duty)
        paused.watch(50)
        paused.sense().far = true
        paused.play(3600)
        paused.sense().far = false
        paused.watch(41)
        assertEquals(0, paused.mind().leg)
        paused.watch(3)
        assertEquals(1, paused.mind().leg)
    }

    @Test
    fun `Routines · a false alarm does not send him back to the start of his beat`() {
        val world = camp(a.pos to Duty.Patrol(listOf("a", "b", "c"), pause = 1.0))
        world.watch(60)
        assertEquals(1, world.mind().leg)
        world.sense().aware = 35.0
        world.sense().hear(world, world.foes[0].pos)
        world.watch(2)
        assertTrue(world.mind().state is State.Suspicious)
        world.sense().aware = 0.0
        val stops = world.stops(900)
        assertEquals(listOf(b, c).map { it.pos }, stops.filter { it.first == b.pos || it.first == c.pos }.take(2).map { it.first })
    }

    /** Degrees from one heading to another, to the right or to the left. */
    private fun degrees(from: Double, to: Double) = turn(from, to) * 180 / PI

    @Test
    fun `States · post looks around and fire sits facing`() {
        // The last one looks across the line where headings jump from half a circle to minus half a circle.
        for (facing in listOf(PI / 2, 0.0, PI, -3 * PI / 4)) {
            val world = camp(Vec2(6.0, 10.0) to Duty.Post("a", facing))
            val foe = world.foes[0]
            val looks = mutableListOf<Double>()
            world.watch(600) { if (it >= 200) looks += degrees(facing, foe.heading) }
            assertEquals(a.pos to Pose.STAND, foe.pos to world.mind().pose)
            assertTrue(looks.max() in 44.0..45.5 && looks.min() in -45.5..-44.0, "He looked from ${looks.min()} to ${looks.max()}")
            for (tick in 0 until looks.size - 180) assertEquals(looks[tick], looks[tick + 180], 1e-6, "A sweep takes 6 s")
        }

        val world = camp(Vec2(14.0, 10.0) to Duty.Fire("a"))
        val foe = world.foes[0]
        world.watch(300) { if (foe.velocity != AT_REST) assertEquals(Pose.WALK to Stance.STAND, world.mind().pose to foe.stance) }
        assertEquals(Pose.WARM to Stance.CROUCH, world.mind().pose to foe.stance)
        assertTrue(distance(foe.pos, a.pos) in 1.0..1.5)
        assertTrue(abs(turn(foe.heading, headingOf(a.pos - foe.pos))) < PI / 18)
        assertTrue(foe.pos.x > a.pos.x, "He walked round to the far side")
    }

    @Test
    fun `Routines · each pose brings his body to the height that is drawn`() {
        val low = mapOf(Pose.LIE to Stance.PRONE, Pose.SIT to Stance.CROUCH, Pose.WARM to Stance.CROUCH, Pose.KNEEL to Stance.CROUCH)
        val world = field(a.pos)
        for (pose in Pose.entries) {
            hold(world.foes[0], world.mind(), pose)
            assertEquals(low[pose] ?: Stance.STAND, world.foes[0].stance, "$pose")
        }
    }

    @Test
    fun `Routines · men round one fire leave each other room and nobody sits in it`() {
        // The fire burns in a ring of stones, and a wall stands close by on the side they come from.
        val stones = Shape.Circle(10.0, 10.0, 0.5)
        val wall = Shape.Box(10.6, 7.0, 0.1, 6.0)
        val men = Array(5) { Vec2(14.0, 8.0 + it) to Duty.Fire("a") }
        val world = camp(*men, cover = listOf(stones, wall))
        val spots = world.foes.map { world.mind(it).route.single() }
        for (spot in spots) {
            assertTrue(distance(spot, a.pos) <= 1.5 + 1e-9)
            assertTrue(spot.x < 10.6, "He would warm himself through the wall")
            assertTrue(fits(spot, world.size, world.cover.asSequence().map { it.shape }))
            for (other in spots) assertTrue(other === spot || distance(spot, other) >= 0.8)
        }
    }

    @Test
    fun `Routines · a man turns to the fire before he sits down at it`() {
        val men = Array(4) { Vec2(16.0, 8.5 + it) to Duty.Fire("a") }
        val world = camp(*men, cover = listOf(Shape.Circle(10.0, 10.0, 0.4)))
        repeat(450) {
            world.play()
            for (foe in world.foes) if (world.mind(foe).pose == Pose.WARM) {
                assertTrue(abs(turn(foe.heading, headingOf(a.pos - foe.pos))) < PI / 18, "Foe ${foe.id} spins on his heels")
            }
        }
        assertEquals(List(4) { Pose.WARM }, world.foes.map { world.mind(it).pose })
    }

    @Test
    fun `Routines · a man who cannot get to the fire does not warm himself at the wall`() {
        val room = listOf(Shape.Box(5.0, 5.0, 10.0, 0.4), Shape.Box(5.0, 15.0, 10.4, 0.4), Shape.Box(5.0, 5.0, 0.4, 10.0), Shape.Box(15.0, 5.0, 0.4, 10.0))
        val world = camp(Vec2(20.0, 10.0) to Duty.Fire("a"), cover = room)
        world.watch(600)
        assertEquals(Pose.STAND to Stance.STAND, world.mind().pose to world.foes[0].stance)
        assertTrue(world.mind().there)
    }

    @Test
    fun `Routines · back from far away he sits at his fire at once and looks on where he left off`() {
        val fire = camp(Vec2(14.0, 10.0) to Duty.Fire("a"))
        fire.watch(300)
        fire.sense().far = true
        fire.play(60)
        fire.sense().far = false
        fire.watch(10) { assertEquals(Pose.WARM, fire.mind().pose) }

        val post = camp(a.pos to Duty.Post("a", 0.0))
        post.watch(46)
        val look = post.foes[0].heading
        assertTrue(abs(look) > 0.7)
        post.sense().far = true
        post.play(600)
        post.sense().far = false
        post.watch(3)
        assertEquals(look, post.foes[0].heading, 0.03)
    }

    @Test
    fun `Routines · a new duty starts with its first place`() {
        // On his way to the second place, and while he stands at the first.
        for ((ticks, leg) in listOf(60 to 1, 15 to 0)) {
            val world = camp(a.pos to Duty.Patrol(listOf("a", "b", "c"), pause = 1.0))
            world.watch(ticks)
            assertEquals(leg, world.mind().leg)
            world.assign(Roster(listOf(a, b, c), mapOf(world.foes[0].id to Duty.Patrol(listOf("c", "b"), pause = 1.0))))
            assertEquals(listOf(c, b).map { it.pos }, world.stops(600).take(2).map { it.first })
        }
    }

    @Test
    fun `Routines · a man who is held in the middle of a look finishes that look`() {
        val world = camp(a.pos to Duty.Patrol(listOf("a", "b"), pause = 3.0))
        val foe = world.foes[0]
        world.foes[0].heading = 1.0
        world.watch(24)
        assertTrue(abs(turn(1.0, foe.heading)) > PI / 6)
        world.mind().taken = true
        world.watch(60)
        assertEquals(1.0, world.mind().facing, 1e-9)
    }

    @Test
    fun `Routines · a man who was never near walks his beat too`() {
        val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
        world.addFoe(FoeKind.PEHREDAR, Vec2(10.0, 12.0), Routine.Patrol(listOf(a.pos, b.pos)))
        world.sense().far = true
        world.play()
        walkRoutine(world, world.foes[0], 90)
        assertEquals(a.pos, world.foes[0].pos)
    }

    @Test
    fun `Routines · far away he keeps the same beat in fewer calls and without a word`() {
        val duty = Duty.Patrol(listOf("a", "b", "c"), pause = 3.0)
        val near = camp(Vec2(10.0, 12.0) to duty)
        val far = near.copy()
        far.play()
        near.play()
        far.sense().far = true
        repeat(200) { round ->
            val draw = far.rng.copy().next()
            assertEquals(emptyList<Event>(), far.play(5))
            walkRoutine(far, far.foes[0], 5)
            near.play(5)
            assertEquals(near.foes[0].pos to near.foes[0].heading, far.foes[0].pos to far.foes[0].heading, "After ${round * 5} ticks")
            assertEquals(near.mind().leg to near.mind().pose, far.mind().leg to far.mind().pose)
            assertEquals(draw, far.rng.copy().next())
        }
        far.mind().enter(State.Alert(a.pos))
        val before = far.fingerprint()
        walkRoutine(far, far.foes[0], 30)
        assertEquals(before, far.fingerprint(), "Only a calm man goes about his job")
        assertTrue(distance(near.foes[0].pos, a.pos) < 10.0)
    }

    @Test
    fun `Routines · a man who is pinned in the tick he goes far away does his job at full speed`() {
        val ends = listOf(false, true).map { pinned ->
            val world = field(Vec2(20.0, 20.0))
            world.play()
            world.mind().pinned = pinned
            world.sense().far = true
            world.play()
            world.assign(Roster(listOf(Place("post", Vec2(20.0, 30.0))), mapOf(1L to Duty.Post("post", 0.0))))
            walkRoutine(world, world.foes[0], 60)
            world.foes[0].pos
        }
        assertEquals(ends[0], ends[1])
    }
}
