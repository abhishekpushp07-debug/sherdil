package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.ai.senses.Notice
import app.sherdil.ai.senses.raise
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import java.lang.management.ManagementFactory
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.round
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SearchTest {
    private val last = Vec2(30.0, 30.0)

    /** He comes from the north. */
    private val searcher = Vec2(30.0, 10.0)

    private fun ground(vararg cover: Shape): World = field(searcher).also { world -> cover.forEach { world.addCover(CoverKind.CRATE, it) } }

    private fun crate(x: Double, y: Double) = Shape.Box(x - 0.5, y - 0.5, 1.0, 1.0)

    @Test
    fun `States · search points spread from the last place`() {
        val crates = listOf(Vec2(42.0, 30.0), Vec2(34.0, 30.0), Vec2(30.0, 38.0), Vec2(20.0, 30.0), Vec2(24.0, 22.0))
        val world = ground(*crates.map { crate(it.x, it.y) }.toTypedArray())
        val points = searchPoints(world, last, searcher)
        assertEquals(last, points.first())
        assertEquals(6, points.size)
        val ways = points.map { distance(last, it) }
        assertEquals(ways.sorted(), ways, "The nearest comes first")
        for (point in points) assertTrue(fits(point, world.size, world.cover.asSequence().map { it.shape }), "No body fits at $point")
        for (crate in crates) {
            val behind = points.drop(1).single { distance(it, crate) < 1.6 }
            assertTrue(distance(searcher, behind) > distance(searcher, crate) + 0.8, "$behind is not behind $crate")
        }
    }

    @Test
    fun `Search · from the other side he looks behind the other side`() {
        val world = ground(crate(33.0, 30.0))
        val north = searchPoints(world, last, searcher)[1]
        val south = searchPoints(world, last, Vec2(30.0, 50.0))[1]
        assertTrue(north.y > 30.5 && south.y < 29.5, "$north and $south")
    }

    @Test
    fun `Search · only cover within twenty metres counts, and never more than six points`() {
        // A crate begins half a metre before its middle.
        assertEquals(2, searchPoints(ground(crate(50.4, 30.0)), last, searcher).size)
        assertEquals(1, searchPoints(ground(crate(50.6, 30.0)), last, searcher).size)
        assertEquals(listOf(last), searchPoints(ground(), last, searcher))
        val many = ground(*Array(12) { crate(20.0 + 3 * (it % 4), 26.0 + 4 * (it / 4)) })
        assertEquals(6, searchPoints(many, last, searcher).size)
    }

    @Test
    fun `Search · nobody is sent where no body fits`() {
        // Behind this crate stands a wall, behind the next is the edge of the map, and the third is gone.
        assertEquals(listOf(last), searchPoints(ground(crate(30.0, 34.0), Shape.Box(28.0, 34.6, 4.0, 1.0)), last, searcher).filter { it.y < 35.0 })
        val edge = Vec2(30.0, 55.0)
        assertEquals(listOf(edge), searchPoints(ground(crate(30.0, 59.4)), edge, searcher))
        val world = ground(crate(33.0, 30.0))
        damageCover(world, world.cover.single().id, 1000.0)
        assertEquals(listOf(last), searchPoints(world, last, searcher))
    }

    @Test
    fun `Search · he does not go back to a place he walks past`() {
        // He walks round this boulder on his way, so he has seen what is behind it.
        val boulder = Shape.Circle(30.0, 20.0, 0.8)
        assertEquals(listOf(last), searchPoints(ground(boulder), last, searcher))
        assertEquals(listOf(last), searchPoints(ground(crate(31.2, 20.0)), last, searcher), "A crate beside his way")
        assertEquals(2, searchPoints(ground(crate(33.0, 20.0)), last, searcher).size, "A crate farther off")
        // He comes as close to this one, but a wall along his way hides it from him.
        assertEquals(2, searchPoints(ground(crate(31.2, 20.0), Shape.Box(30.5, 14.0, 0.2, 12.0)), last, searcher).size)
        assertEquals(2, searchPoints(ground(crate(33.0, 30.0)), last, last).size, "He stands there already")
    }

    @Test
    fun `Search · stopping early leaves out no better place`() {
        for (seed in 1L..50L) {
            val chance = Random(seed)
            fun somewhere() = Vec2(5 + 50 * chance.nextDouble(), 5 + 50 * chance.nextDouble())
            val world = ground(*Array(60) { somewhere().let { crate(it.x, it.y) } })
            val from = somewhere()
            // Every place behind a single crate that a body fits, looked for one crate at a time.
            val all = world.cover.flatMap { piece -> searchPoints(ground(piece.shape), last, from).drop(1) }
                .filter { fits(it, world.size, world.cover.asSequence().map { piece -> piece.shape }) }.sortedBy { distance(last, it) }
            val best = mutableListOf(last)
            for (point in all) if (best.size < 6 && best.all { distance(it, point) >= 1.5 }) best += point
            assertEquals(best, searchPoints(world, last, from), "Seed $seed")
        }
    }

    @Test
    fun `Search · a long wall is searched where he was seen, not in its middle`() {
        val world = ground(Shape.Box(26.0, 33.0, 33.0, 0.5))
        val behind = searchPoints(world, last, searcher)[1]
        assertTrue(distance(behind, last) < 5.0, "$behind")
        assertTrue(behind.y > 33.5)
        val across = searchPoints(ground(Shape.Box(33.0, 26.0, 0.5, 33.0)), last, Vec2(10.0, 30.0))[1]
        assertTrue(distance(across, last) < 5.0 && across.x > 33.5, "$across")
    }

    @Test
    fun `Search · pieces that stand side by side are one place to look`() {
        val world = ground(crate(30.0, 34.0), crate(31.0, 34.0))
        assertEquals(2, searchPoints(world, last, searcher).size)
    }

    private val crates = arrayOf(crate(33.0, 30.0), crate(30.0, 34.0), crate(25.5, 31.0))

    /** A man on alert, and where he stood for how many ticks, in order. */
    private fun World.checks(ticks: Int, look: (Int) -> Unit = {}): List<Pair<Vec2, Int>> {
        val foe = foes[0]
        val checks = mutableListOf<Pair<Vec2, Int>>()
        var stood = 0
        watch(ticks) { tick ->
            if (mind().there) stood++ else if (stood > 0) {
                checks += foe.pos to stood
                stood = 0
            }
            look(tick)
        }
        return checks
    }

    private fun World.alarm(at: Vec2 = last) = also { it.mind().enter(State.Alert(at)) }

    @Test
    fun `States · an alert foe checks each point`() {
        val world = ground(*crates)
        val foe = world.foes[0]
        foe.pos = Vec2(30.0, 22.0)
        world.alarm()
        val points = searchPoints(world, last, foe.pos)
        assertEquals(4, points.size)
        val looks = mutableMapOf<Vec2, MutableList<Double>>()
        val checks = world.checks(890) {
            assertEquals(Pose.AIM, world.mind().pose)
            assertTrue(world.mind().state is State.Alert)
            assertTrue(foe.velocity.length < 1.8 + 0.6, "He runs: ${foe.velocity.length}")
            if (world.mind().there) looks.getOrPut(foe.pos) { mutableListOf() } += foe.heading
        }
        assertEquals(points, checks.map { it.first }.take(4))
        for ((at, stood) in checks) assertTrue(stood in 45..68, "He stood $stood ticks at $at")
        for (point in points.drop(1)) {
            val crate = crates.minBy { metres(point, it) }
            val back = headingOf(middle(crate, point) - point)
            val sides = looks.getValue(point).map { turn(back, it) * 180 / PI }
            assertTrue(sides.max() > 35.0 && sides.min() < -35.0, "Behind $crate he looks from ${sides.min()} to ${sides.max()}")
            assertTrue(sides.any { abs(it) < 5.0 })
        }
    }

    @Test
    fun `Search · every kind of man faces the cover before his time to look begins`() {
        for (kind in listOf(FoeKind.PEHREDAR, FoeKind.MACHINEGUN)) {
            val world = World(7, Size(60.0, 60.0), Soldier(0, Vec2(59.0, 59.0), Player.HP), nextId = 1)
            world.addFoe(kind, Vec2(30.0, 27.0))
            val foe = world.foes[0]
            val crate = crate(33.0, 30.0)
            world.addCover(CoverKind.CRATE, crate)
            world.alarm()
            var faced = 0
            val sides = mutableListOf<Double>()
            var left = false
            world.watch(700) {
                left = left || sides.isNotEmpty() && !world.mind().there
                if (!left && world.mind().point == 1 && world.mind().there) {
                    val side = turn(headingOf(middle(crate, foe.pos) - foe.pos), foe.heading) * 180 / PI
                    if (abs(side) < 1.0) faced++
                    if (faced > 0) sides += side
                }
            }
            val aside = if (kind == FoeKind.MACHINEGUN) 13.0 else 40.0
            assertTrue(faced >= 1 && sides.max() > aside && sides.min() < -aside, "$kind looks from ${sides.minOrNull()} to ${sides.maxOrNull()}")
            assertTrue(sides.size in 44..47, "$kind looks for ${sides.size} ticks")
        }
    }

    @Test
    fun `Search · on his second round he looks behind the other sides`() {
        val world = ground(crate(33.0, 30.0), crate(30.0, 34.0))
        world.foes[0].pos = Vec2(30.0, 24.0)
        world.alarm()
        val checks = world.checks(895).map { it.first }
        assertTrue(distance(last, checks[0]) < 0.01)
        val again = checks.drop(1).indexOfFirst { distance(it, last) < 0.01 } + 1
        assertTrue(again >= 2 && checks.size > again + 1, "There is no second round: $checks")
        val first = checks.subList(1, again)
        for (point in checks.drop(again + 1)) assertTrue(first.none { distance(it, point) < 1.0 }, "$point comes twice: $checks")
    }

    @Test
    fun `Search · with one place left he stays there and looks all round`() {
        val world = ground(crate(33.0, 30.0))
        world.foes[0].pos = Vec2(30.0, 25.0)
        world.alarm()
        repeat(890) { if (world.mind().point < 1 || !world.mind().there) world.watch(1) }
        assertTrue(world.mind().there)
        // The crate is shot to pieces while he looks behind it.
        damageCover(world, world.cover.single().id, 1000.0)
        world.watch(200)
        assertTrue(distance(last, world.foes[0].pos) < 0.01)
        assertTrue(world.mind().there)
        val sides = mutableSetOf<Int>()
        world.watch(300) { sides += floor(turn(0.0, world.foes[0].heading) / (PI / 4)).toInt() }
        assertTrue(world.mind().state is State.Alert)
        assertTrue(sides.size >= 5, "He looks one way only: $sides")
    }

    @Test
    fun `Search · he walks with the weapon up at a searching pace`() {
        val world = ground().alarm()
        world.watch(90)
        val from = world.foes[0].pos
        world.watch(60)
        assertEquals(3.6, distance(from, world.foes[0].pos), 1e-6)
    }

    @Test
    fun `Search · a point he cannot reach does not end the search`() {
        val world = ground(Shape.Box(2.0, 32.0, 56.0, 0.5), crate(39.0, 28.0))
        world.foes[0].pos = Vec2(28.0, 25.0)
        world.alarm()
        val points = searchPoints(world, last, world.foes[0].pos)
        assertTrue(points.size == 3 && points[1].y > 32.5, "$points")
        val checks = world.checks(890)
        assertTrue(checks[1].first.y < 32.0 && checks[1].second in 45..68, "He looks from where he stands: $checks")
        assertTrue(distance(checks[2].first, points[2]) < 0.01, "$checks")
    }

    @Test
    fun `Search · on open ground he looks all round`() {
        val world = ground()
        world.foes[0].pos = Vec2(30.0, 25.0)
        world.alarm()
        val sides = mutableSetOf<Int>()
        world.watch(890) { if (world.mind().there) sides += floor(turn(0.0, world.foes[0].heading) / (PI / 4)).toInt() }
        assertEquals((-4..3).toSet(), sides - 4)
        assertEquals(last, world.foes[0].pos)
    }

    @Test
    fun `Search · a new contact begins the search again round the new place`() {
        val world = ground(*crates)
        world.foes[0].pos = Vec2(30.0, 22.0)
        world.alarm()
        // It comes in the middle of a look at the second place.
        repeat(600) { if (world.mind().point < 1 || !world.mind().there) world.watch(1) }
        world.watch(20)
        val new = Vec2(22.0, 20.0)
        world.sense().hear(world, new)
        val checks = world.checks(500)
        assertEquals(new, checks[0].first, "$checks")
        assertTrue(checks[0].second in 45..68, "$checks")
        assertEquals(new, (world.mind().state as State.Alert).points.first())
    }

    @Test
    fun `Search · after a new contact the other side of the cover counts from where he stands now`() {
        val world = ground(crate(40.0, 30.0))
        val foe = world.foes[0]
        foe.pos = Vec2(40.0, 20.0)
        world.alarm(Vec2(40.0, 27.0))
        world.watch(20)
        foe.pos = Vec2(40.0, 44.0)
        val new = Vec2(40.0, 33.0)
        world.sense().hear(world, new)
        world.watch(300)
        val points = (world.mind().state as State.Alert).points
        assertEquals(searchPoints(world, new, Vec2(40.0, 44.0)), points)
        assertEquals(2, points.size)
    }

    @Test
    fun `Search · a noise on open ground ends the list of places he was at`() {
        val world = ground(crate(33.0, 30.0), crate(30.0, 34.0))
        world.foes[0].pos = Vec2(30.0, 24.0)
        world.alarm()
        repeat(600) { if (world.mind().point < 1) world.watch(1) }
        assertEquals(1, world.mind().point)
        val far = Vec2(10.0, 50.0)
        world.sense().hear(world, far)
        world.watch(700)
        assertTrue(distance(far, world.foes[0].pos) < 0.01)
    }

    @Test
    fun `Search · one sound from the last place calls him back in the middle of a look elsewhere`() {
        val world = ground(*crates)
        world.foes[0].pos = Vec2(30.0, 25.0)
        world.alarm()
        repeat(600) { if (world.mind().point < 1 || !world.mind().there) world.watch(1) }
        world.watch(10)
        world.sense().hear(world, last)
        assertTrue(distance(world.checks(300).first().first, last) < 0.01)
    }

    @Test
    fun `Search · he goes back to a place where he hears someone again, and stays while the sound goes on`() {
        val world = ground(*crates)
        world.foes[0].pos = Vec2(30.0, 25.0)
        world.alarm()
        repeat(600) { if (world.mind().point < 1 || !world.mind().there) world.watch(1) }
        repeat(30) {
            world.sense().hear(world, last)
            world.watch(10)
            if (it > 12) assertTrue(distance(world.foes[0].pos, last) < 0.01, "He walks off while it goes on")
        }
        repeat(200) { if (world.mind().point < 1) world.watch(1) }
        assertEquals(1, world.mind().point, "It is quiet, and he looks behind the cover")
    }

    @Test
    fun `Search · sounds from behind a wall do not keep him pushing against it`() {
        val world = ground(Shape.Box(10.0, 26.0, 40.0, 0.4))
        world.foes[0].pos = Vec2(30.0, 25.0)
        world.alarm()
        var looks = false
        repeat(40) {
            world.sense().hear(world, last)
            world.watch(10) { looks = looks || world.mind().there }
        }
        assertTrue(looks)
    }

    @Test
    fun `Search · after a time far away he goes on with the same point`() {
        val world = ground(*crates)
        val foe = world.foes[0]
        foe.pos = Vec2(30.0, 22.0)
        world.alarm()
        repeat(600) { if (world.mind().point < 2) world.watch(1) }
        assertEquals(2, world.mind().point)
        world.watch(10)
        val points = (world.mind().state as State.Alert).points
        world.sense().far = true
        world.play(900)
        foe.pos = Vec2(40.0, 40.0)
        world.sense().far = false
        val left = world.checks(700).map { it.first }
        points.drop(2).forEachIndexed { index, point -> assertTrue(distance(point, left[index]) < 0.01, "$left") }
    }

    @Test
    fun `Search · a man who is told of a place behind a long wall sets off for it`() {
        val world = World(7, Size(200.0, 100.0), Soldier(0, Vec2(190.0, 5.0), Player.HP), nextId = 1)
        world.addFoe(FoeKind.BANDOOKCHI, Vec2(74.0, 60.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(56.0, 50.0, 140.0, 1.0))
        val place = Vec2(50.0, 40.0)
        val rules = Rules.BASE.withMinds()
        world.play(5, rules)
        world.sense().heard = Heard(place, world.tick, radius = 0.0, blur = 0.0)
        raise(world, world.foes[0], Notice.ALERT, place)
        val before = distance(world.foes[0].pos, place)
        world.watch(300, rules = rules)
        assertTrue(before - distance(world.foes[0].pos, place) >= 5.0, "He is still at ${world.foes[0].pos}")
    }

    @Test
    fun `Search · a new noise at any tick leads to the new place`() {
        val new = Vec2(24.0, 24.0)
        for (tick in 1..880 step 13) {
            val world = ground(*crates).alarm()
            world.play(tick)
            world.sense().hear(world, new)
            world.checks(500).first().let { assertTrue(distance(new, it.first) < 0.01, "At $tick: $it, ${world.mind().state}") }
        }
    }

    @Test
    fun `Search · told of a place in a wall or off the map he looks and gives up on time`() {
        for (at in listOf(Vec2(33.0, 30.0), Vec2(33.4, 30.4), Vec2(-5.0, -5.0), Vec2(30.0, 70.0), Vec2(0.0, 0.0), searcher)) {
            val world = ground(*crates).alarm(at)
            world.foes[0].pos = Vec2(30.0, 22.0)
            var looks = 0
            world.watch(899) {
                if (world.mind().there) looks++
                assertEquals(null, world.problem())
            }
            assertTrue(world.mind().state is State.Alert)
            assertTrue(looks > 60, "$at: he looked for only $looks ticks")
            world.play(452)
            assertEquals(State.Routine, world.mind().state)
        }
    }

    @Test
    fun `Search · where he is stopped he looks towards the place he cannot reach`() {
        val far = Vec2(36.0, 30.0)
        val world = ground(Shape.Box(5.0, 24.75, 50.0, 0.5), Shape.Box(19.5, 20.5, 1.0, 1.0)).alarm(far)
        world.foes[0].pos = Vec2(24.0, 24.35)
        repeat(600) { if (!world.mind().there) world.watch(1) }
        assertEquals(0.0, turn(world.mind().look, headingOf(far - world.foes[0].pos)), 0.01)
    }

    @Test
    fun `Search · at the last known place he looks to both sides before he goes on`() {
        val world = ground(*crates).alarm(Vec2(29.0, 27.0))
        val sides = mutableListOf<Double>()
        repeat(600) {
            if (world.mind().point == 0) world.watch(1)
            if (world.mind().there) sides += turn(world.mind().look, world.foes[0].heading)
        }
        assertTrue(sides.max() > 0.6 && sides.min() < -0.6, "${sides.min()} to ${sides.max()}")
    }

    @Test
    fun `Search · interrupted in the middle of a look he goes on with the same look`() {
        val world = ground(*crates).alarm(Vec2(29.0, 27.0))
        repeat(600) { if (world.mind().looked < 11) world.watch(1) }
        val look = world.mind().look
        world.mind().taken = true
        world.watch(5)
        assertEquals(look, world.mind().look)
        assertTrue(world.mind().there && world.mind().looked > 11)

        // A new sound while someone else moves him is another matter: there he begins a whole look.
        world.mind().taken = true
        world.sense().hear(world, Vec2(24.0, 24.0))
        world.watch(1)
        assertEquals(0, world.mind().looked)
    }

    @Test
    fun `Search · two crates two metres apart are two places`() {
        assertEquals(3, searchPoints(ground(crate(29.0, 34.0), crate(31.4, 34.0)), last, searcher).size)
    }

    @Test
    fun `Search · a place inside a crate becomes the free ground on his side of it`() {
        val inside = Vec2(30.0, 30.0)
        // He heard it on alert already, or he lost the soldier there, who may have climbed onto it.
        for (state in listOf(State.Alert(Vec2(30.0, 20.0)), State.Lost(inside))) {
            val world = field(Vec2(30.0, 45.0))
            world.addCover(CoverKind.CRATE, Shape.Box(29.0, 29.0, 2.0, 2.0))
            world.play()
            world.mind().enter(state)
            if (state is State.Alert) world.sense().hear(world, inside)
            world.play(182)
            val place = (world.mind().state as State.Alert).lastKnown
            assertEquals(Vec2(30.0, 31.5), Vec2(round(place.x * 100) / 100, round(place.y * 100) / 100), "$state")
        }
        // In a piece too large to look beyond he keeps the place, and then he looks from where the wall stops him.
        val world = field(Vec2(30.0, 5.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 20.0, 30.0, 30.0))
        world.play()
        world.mind().enter(State.Alert(Vec2(30.0, 10.0)))
        world.sense().hear(world, Vec2(30.0, 35.0))
        world.play()
        assertEquals(Vec2(30.0, 35.0), (world.mind().state as State.Alert).lastKnown)
    }

    @Test
    fun `Search · without news nobody looks for free ground again`() {
        // No spot near the place is free, so a look for one is as long as it can be. It leaves a lot of memory behind.
        val memory = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        fun used(aware: Double): Long {
            val world = field(Vec2(30.0, 5.0))
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(15.0, 20.0, 30.0, 30.0))
            world.play()
            world.mind().enter(State.Alert(Vec2(30.0, 35.0)))
            world.sense().hear(world, Vec2(30.0, 35.0))
            world.play(30)
            return (1..20).minOf {
                world.sense().aware = aware
                val before = memory.currentThreadAllocatedBytes
                world.play()
                memory.currentThreadAllocatedBytes - before
            }
        }
        used(0.0)
        val (calm, wary) = used(0.0) to used(90.0)
        assertTrue(wary < calm + 2000, "A tick takes $wary bytes instead of $calm")
    }

    @Test
    fun `Search · the free ground beside a large piece is not in the next piece`() {
        val world = field(Vec2(31.0, 45.0))
        world.addCover(CoverKind.CRATE, Shape.Box(25.0, 25.0, 10.0, 10.0))
        world.addCover(CoverKind.CRATE, Shape.Box(29.0, 35.4, 2.0, 1.6))
        val place = ground(world, world.foes[0], Vec2(30.0, 30.0))
        assertTrue(distance(place, Vec2(35.5, 30.0)) < 0.01, "$place")
    }
}
