package app.sherdil.ai.minds

import app.sherdil.ai.senses.Heard
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.headingOf
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PairTest {
    private val last = Vec2(50.0, 60.0)
    private val crates = listOf(Vec2(54.0, 60.0), Vec2(50.0, 65.0), Vec2(45.0, 58.0), Vec2(50.0, 48.0), Vec2(56.0, 50.0))

    /** Men who have all been told of the same place. */
    private fun alarmed(vararg men: Vec2, cover: List<Vec2> = emptyList(), at: Vec2 = last): World {
        val world = World(7, Size(100.0, 100.0), Soldier(0, Vec2(99.0, 1.0), Player.HP), nextId = 1)
        for (man in men) world.mind(world.foe(world.addFoe(FoeKind.PEHREDAR, man))!!).enter(State.Alert(at))
        for (crate in cover) world.addCover(CoverKind.CRATE, Shape.Box(crate.x - 0.5, crate.y - 0.5, 1.0, 1.0))
        return world
    }

    private val World.minds get() = foes.map { mind(it) }
    private val World.partners get() = minds.map { it.partner }
    private val World.leader get() = foes.first { mind(it).partner != null && !mind(it).covers }
    private val World.second get() = foes.first { mind(it).covers }
    private fun World.gap() = distance(foes[0].pos, foes[1].pos)

    @Test
    fun `States · two searchers move as a pair`() {
        // One behind the other, side by side, and with the other one first in the list.
        val starts = listOf(Vec2(50.0, 25.0) to Vec2(50.0, 17.0), Vec2(46.0, 25.0) to Vec2(54.0, 25.0), Vec2(50.0, 17.0) to Vec2(50.0, 25.0))
        for ((one, other) in starts) {
            val world = alarmed(one, other)
            world.play(120)
            val (leader, second) = world.leader to world.second
            repeat(300) {
                val before = leader.pos
                world.play()
                assertTrue(distance(leader.pos, second.pos) in 2.0..5.0, "After ${4 + it / 30} s: ${world.gap()} m")
                val way = headingOf(leader.pos - before)
                assertTrue(abs(turn(way, headingOf(second.pos - leader.pos))) > PI / 2, "He is not behind")
                assertTrue(abs(turn(way, second.heading)) >= PI / 2, "He looks the same way as the leader")
                assertEquals(Pose.AIM, world.mind(second).pose)
            }
            assertEquals(leader to second, world.leader to world.second)
        }
    }

    @Test
    fun `Pair · the nearest free man within 20 m, and a third searches alone`() {
        fun at(vararg x: Double) = alarmed(*x.map { Vec2(it, 20.0) }.toTypedArray()).also { it.play(2) }.partners
        assertEquals(listOf<Long?>(2, 1), at(20.0, 39.9))
        assertEquals(listOf<Long?>(null, null), at(20.0, 40.1))
        assertEquals(listOf<Long?>(3, null, 1), at(20.0, 35.0, 26.0))
        assertEquals(listOf<Long?>(2, 1, null), at(30.0, 40.0, 20.0), "The lower number at the same distance")
        assertEquals(listOf<Long?>(2, 1, 4, 3), at(20.0, 25.0, 30.0, 35.0))

        // Calm men, far men and men who run are nobody's partner.
        val others = listOf<(World) -> Unit>(
            { it.minds[1].enter(State.Routine) }, { it.sense(it.foes[1]).far = true }, { it.minds[1].out = true },
            { it.foes[1].surrendered = true }, { it.foes[1].hp = 0.0 },
        )
        for ((index, change) in others.withIndex()) {
            val world = alarmed(Vec2(20.0, 20.0), Vec2(25.0, 20.0)).also(change)
            world.play(60)
            assertEquals(listOf<Long?>(null, null), world.partners, "Case $index")
        }
    }

    @Test
    fun `Pair · one search with one end, and news for either is news for both`() {
        for (told in listOf(null, 0, 1)) for (men in listOf(Vec2(50.0, 40.0) to Vec2(50.0, 34.0), Vec2(50.0, 34.0) to Vec2(50.0, 40.0))) {
            val world = alarmed(men.first, men.second, cover = crates)
            world.play(700)
            val roles = world.partners to world.minds.map { it.covers }
            val new = Vec2(40.0, 40.0)
            if (told != null) world.sense(world.foes[told]).hear(world, new)
            var ended = -1
            repeat(1500) { tick ->
                val ends = world.play().filterIsInstance<Changed>()
                if (told != null && tick == 1) assertTrue(world.minds.all { (it.state as State.Alert).lastKnown == new }, "Only one of them knows")
                if (ended < 0 && ends.isEmpty()) assertEquals(roles, world.partners to world.minds.map { it.covers })
                if (ends.isNotEmpty()) {
                    assertEquals(setOf(1L, 2L), ends.map { it.who }.toSet(), "They do not end together")
                    assertTrue(ends.all { it.why == Why.GAVE_UP })
                    ended = tick
                }
            }
            assertTrue(ended in (if (told == null) 199..650 else 899..1352), "It ended after $ended ticks")
            assertEquals(listOf<Long?>(null, null), world.partners)
        }
    }

    @Test
    fun `Pair · whoever loses his leader searches everything himself`() {
        val ends = listOf<(World, Foe) -> Unit>(
            { _, foe -> foe.hp = 0.0 }, { _, foe -> foe.surrendered = true }, { world, foe -> world.mind(foe).out = true },
            { world, foe -> world.sense(foe).aware = 100.0; world.sense(foe).see(world, Vec2(60.0, 60.0), now = true) }, { world, foe -> world.foes.remove(foe) },
        )
        for ((index, end) in ends.withIndex()) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), cover = crates)
            world.play(700)
            val second = world.second
            end(world, world.leader)
            world.play(3)
            assertTrue(world.mind(second).let { it.partner == null && !it.covers }, "Case $index")
            val places = mutableSetOf<Vec2>()
            repeat(890) {
                world.play()
                if (world.mind(second).there) places += second.pos
            }
            assertTrue(world.mind(second).state is State.Alert, "Case $index: he gives up early")
            assertTrue(places.size >= 4 && places.any { distance(it, last) < 0.01 }, "Case $index: he looked at $places")
        }
    }

    @Test
    fun `Pair · a man who goes far leaves the other with the time that is left`() {
        for (gone in 0..1) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), cover = crates)
            world.play(600)
            val left = world.minds.mapNotNull { it.ticksLeft }.min()
            world.sense(world.foes[gone]).far = true
            val stays = world.foes[1 - gone]
            world.play(2)
            assertEquals(null, world.mind(stays).partner)
            var ended = 0
            repeat(1400) { if (world.mind(stays).state is State.Alert) { world.play(); ended++ } }
            assertTrue(abs(ended + 2 - left) <= 1, "It ended after ${ended + 2} ticks, and $left were left")
            // When he is back he does not follow a man who has gone home, and he still has his own time.
            world.sense(world.foes[gone]).far = false
            world.play(60)
            assertTrue(world.minds[gone].let { it.state is State.Alert && it.partner == null && !it.covers })
        }
    }

    @Test
    fun `Pair · the second man goes for the soldier the moment he sees him`() {
        val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), cover = crates)
        world.play(300)
        val (leader, second) = world.leader to world.second
        world.sense(second).aware = 100.0
        world.sense(second).see(world, Vec2(60.0, 40.0), now = true)
        assertEquals(listOf(second.id), world.play().filterIsInstance<Changed>().map { it.who })
        world.play(2)
        assertEquals(null, world.mind(leader).partner)
        assertTrue(world.mind(leader).state is State.Alert)
    }

    @Test
    fun `Pair · men who are told of one place never stand inside each other`() {
        for (men in 2..7) for (seed in 0..2) {
            val starts = Array(men) { Vec2(38.0 + 3.0 * it + seed, 40.0 + (it * 5 + seed * 3) % 7) }
            val world = alarmed(*starts, cover = if (seed == 2) emptyList() else crates)
            val touching = mutableMapOf<Pair<Long, Long>, Int>()
            repeat(890) { tick ->
                val before = world.foes.map { it.pos }
                world.play()
                for ((i, a) in world.foes.withIndex()) for ((j, b) in world.foes.withIndex()) if (i < j) {
                    val near = distance(a.pos, b.pos) < 0.7
                    assertTrue(!near || a.pos != before[i] || b.pos != before[j], "$men men, case $seed: ${a.id} and ${b.id} stand in each other at $tick")
                    // Men who walk may brush past each other.
                    touching[a.id to b.id] = if (near) (touching[a.id to b.id] ?: 0) + 1 else 0
                    assertTrue(touching.values.max() <= 30, "$men men, case $seed: ${a.id} and ${b.id} walk in each other at $tick")
                }
            }
            assertTrue(world.minds.all { it.state is State.Alert })
        }
    }

    @Test
    fun `Pair · men who search alone look at different places`() {
        // All 21 m apart from each other, so nobody has a partner.
        val world = alarmed(Vec2(39.5, 50.0), Vec2(60.6, 50.0), Vec2(50.0, 78.0), cover = crates)
        world.play(2)
        assertEquals(listOf<Long?>(null, null, null), world.partners)
        val shared = (1..890).count {
            world.play()
            val places = world.foes.filter { world.mind(it).there && world.mind(it).point > 0 }.map { it.pos }
            places.any { a -> places.count { distance(a, it) < 1.5 } > 1 }
        }
        assertEquals(0, shared, "Two of them look behind the same crate")
    }

    @Test
    fun `Pair · a leader who turns back walks past the second man, who then follows again`() {
        val world = alarmed(Vec2(50.0, 45.0), Vec2(50.0, 41.0), cover = listOf(Vec2(50.0, 43.0)))
        world.foes[1].pos = Vec2(50.0, 48.9)
        world.foes[0].pos = Vec2(50.0, 52.0)
        world.play(60)
        val (leader, second) = world.leader to world.second
        var least = 9.0
        var passed = false
        repeat(1200) {
            if (world.mind(leader).point == 0 || !world.mind(leader).there) {
                world.play()
                if (world.mind(leader).point > 0) least = minOf(least, world.gap())
                passed = passed || leader.pos.y < second.pos.y - 2.0
            }
        }
        assertTrue(passed && world.mind(leader).there, "He did not come back past him")
        assertTrue(leader.pos.y < 43.0, "He does not look behind the crate but stands at ${leader.pos}")
        assertTrue(least in 0.9..2.0, "$least m apart")
        world.play(20)
        assertTrue(world.gap() in 1.9..4.5, "${world.gap()} m apart in the end")
    }

    @Test
    fun `Pair · the second man makes room when both begin at the place itself`() {
        val world = alarmed(last, last - Vec2(0.0, 0.5))
        world.play(90)
        assertTrue(world.gap() in 1.9..3.1, "${world.gap()} m apart")
    }

    @Test
    fun `Pair · a man with little time left gets the time of the man who joins him`() {
        for (old in 0..1) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), cover = crates)
            world.minds[old].ticksLeft = 50
            world.play(800)
            assertTrue(world.minds.all { it.state is State.Alert }, "He gave up early, together with his partner")
        }
    }

    @Test
    fun `Pair · the second man stays close round corners`() {
        val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), at = Vec2(44.0, 60.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(44.0, 50.0, 6.2, 0.4))
        world.play(120)
        var farthest = 0.0
        repeat(700) {
            world.play()
            farthest = maxOf(farthest, world.gap())
        }
        assertTrue(farthest < 5.5, "$farthest m apart")
    }

    @Test
    fun `Pair · a copy in the middle of a search plays on alike`() {
        for (tick in 1..1300 step 97) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), Vec2(56.0, 38.0), cover = crates)
            world.play(tick)
            val twin = world.copy()
            repeat(150) { assertEquals(world.play(), twin.play()) }
            assertEquals(world.fingerprint(), twin.fingerprint())
        }
    }

    @Test
    fun `Pair · a second man who is left far behind runs and looks ahead`() {
        val world = alarmed(Vec2(50.0, 30.0), Vec2(50.0, 16.0))
        world.play(60)
        val (leader, second) = world.leader to world.second
        assertTrue(distance(leader.pos, second.pos) > 6.0)
        assertTrue(abs(turn(second.heading, headingOf(leader.pos - second.pos))) < 0.01, "He runs backwards")
        assertEquals(3.2, second.velocity.length, 1e-6)
        while (world.gap() > 4.0) {
            world.play()
            assertTrue(abs(turn(second.heading, headingOf(leader.pos - second.pos))) < 0.2, "He turns round at ${world.gap()} m")
        }
        world.play(60)
        assertTrue(world.gap() < 3.5 && abs(turn(second.heading, headingOf(second.pos - leader.pos))) < 0.01, "He does not cover him again")
    }

    @Test
    fun `Pair · both get the longer of their two times`() {
        for (old in 0..1) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), cover = crates)
            world.minds[old].ticksLeft = 700
            world.minds[1 - old].ticksLeft = 300
            world.play(2)
            assertTrue(world.minds.all { it.ticksLeft in 697..700 }, "${world.minds.map { it.ticksLeft }}")
        }
    }

    @Test
    fun `Pair · a partner who has another partner is none`() {
        val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), Vec2(56.0, 38.0), cover = crates)
        world.minds[0].partner = 2
        world.minds[1].partner = 3
        world.minds[2].partner = 2
        world.minds[2].covers = true
        world.play(1)
        assertEquals(null, world.minds[0].partner)
        assertEquals(listOf<Long?>(3, 2), world.partners.drop(1))
    }

    @Test
    fun `Pair · two second men who meet do not wait for each other`() {
        val world = alarmed(Vec2(50.0, 50.0), Vec2(50.0, 56.0), Vec2(50.0, 61.0), Vec2(50.0, 55.0))
        for ((leader, second) in listOf(0 to 1, 2 to 3)) {
            world.minds[leader].partner = world.foes[second].id
            world.minds[second].partner = world.foes[leader].id
            world.minds[second].covers = true
            world.minds[leader].lookRound(0.0)
            world.minds[leader].state = State.Alert(last, listOf(last))
        }
        world.foes.forEach { it.velocity = Vec2(0.0, 0.0) }
        val passed = (1..90).any {
            world.play()
            world.foes[1].pos.y < world.foes[3].pos.y - 0.7
        }
        assertTrue(passed, "They stand at ${world.foes.map { it.pos }}")
    }

    @Test
    fun `Pair · on a way round a wall, away from the place at first, the man behind waits`() {
        // Like a path finder: along the wall, round its end and only then to the place.
        val rules = Rules.BASE.withMinds { world, foe, to, speed ->
            walkTo(world, foe, if (foe.pos.x < 69.0 && foe.pos.y < 39.0) Vec2(70.0, 38.0) else if (foe.pos.y < 42.0) Vec2(70.0, 43.0) else to, speed)
        }
        // Two leaders side by side, and their second men behind them.
        val world = alarmed(Vec2(50.0, 38.0), Vec2(50.6, 38.0), Vec2(47.0, 38.0), Vec2(47.0, 36.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 40.0, 48.0, 0.4))
        for ((leader, second) in listOf(0 to 2, 1 to 3)) {
            world.minds[leader].partner = world.foes[second].id
            world.minds[second].partner = world.foes[leader].id
            world.minds[second].covers = true
        }
        val touching = (1..600).count {
            world.play(rules = rules)
            distance(world.foes[0].pos, world.foes[1].pos) < 0.7
        }
        assertTrue(touching <= 45, "They walk in each other for $touching ticks")
        assertTrue(world.foes.take(2).all { it.pos.y > 41.0 }, "They do not get round the wall")
    }

    @Test
    fun `Pair · the second man searches as soon as the leader does`() {
        // N025 repeats his orders to a man who has no places yet, so without them his search would never end.
        val world = alarmed(Vec2(50.0, 38.0), Vec2(50.0, 34.0))
        world.play(1)
        val second = world.mind(world.second)
        var ticks = 0
        while ((second.state as State.Alert).points.isEmpty()) {
            assertTrue(ticks++ < 900, "He never begins")
            world.play(1)
        }
        assertTrue(second.covers)
        val leader = world.mind(world.foes.first { it.id == second.partner })
        assertEquals((leader.state as State.Alert).points, (second.state as State.Alert).points)
    }

    @Test
    fun `Pair · the second man runs only when he is more than 6 m behind`() {
        for ((metres, runs) in listOf(5.9 to false, 6.3 to true)) {
            val world = alarmed(Vec2(50.0, 30.0), Vec2(50.0, 30.0 - metres))
            world.play(40)
            assertEquals(runs, world.mind(world.second).runs, "$metres m")
        }
    }

    @Test
    fun `Search · with a new place behind him nobody counts his old way`() {
        val world = field(Vec2(30.0, 30.0))
        world.play()
        world.mind().enter(State.Alert(Vec2(45.0, 30.0)))
        world.play(60)
        // Whether he begins a new search or only hears something new in this one.
        for (change in listOf<Mind.() -> Unit>({ enter(State.Alert(Vec2(15.0, 30.0))) }, { follow(State.Alert(Vec2(15.0, 30.0))) })) {
            val twin = world.copy()
            assertTrue(twin.mind().way!!.x > 0.0)
            change(twin.mind())
            assertNull(twin.mind().way)
        }
    }

    @Test
    fun `Pair · a slow man gets to the place too, in front or behind`() {
        for (kind in listOf(FoeKind.MACHINEGUN, FoeKind.BHAARI)) for (first in listOf(true, false)) for (gap in listOf(3.0, 10.0, 19.0)) {
            val world = World(7, Size(100.0, 100.0), Soldier(0, Vec2(99.0, 1.0), Player.HP), nextId = 1)
            val slow = world.foe(world.addFoe(kind, Vec2(50.0, if (first) 35.0 else 35.0 - gap)))!!
            val other = world.foe(world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, if (first) 35.0 - gap else 35.0)))!!
            for (foe in world.foes) world.mind(foe).enter(State.Alert(last))
            for (crate in crates) world.addCover(CoverKind.CRATE, Shape.Box(crate.x - 0.5, crate.y - 0.5, 1.0, 1.0))
            var near = 99.0
            var covers = false
            // From here on the two search together.
            repeat(1100) {
                world.play()
                near = min(near, distance(slow.pos, last))
                covers = covers || world.mind(slow).covers
            }
            val case = "$kind, first $first, $gap m"
            assertEquals(!first, covers, case)
            assertTrue(near <= 5.0, "$case: never nearer than $near m")
            assertTrue(distance(slow.pos, other.pos) <= 8.0, "$case: ${distance(slow.pos, other.pos)} m apart")
        }
    }

    @Test
    fun `Pair · under fire every man looks to himself, and ten seconds later they pair up`() {
        // A round he felt, a blast at the edge of an alarm and a shot, for either man, with a pair already formed or not.
        for (radius in listOf(0.0, 40.0, 60.0)) for (hit in 0..1) for (paired in listOf(true, false)) for (steps in listOf(true, false)) {
            val case = "Radius $radius for man $hit, paired $paired, steps $steps"
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), at = Vec2(50.0, 80.0))
            if (paired) world.play(60)
            assertEquals(paired, world.partners.any { it != null }, case)
            world.sense(world.foes[hit]).heard = Heard(Vec2(50.0, 80.0), world.tick, radius, blur = 0.0)
            world.play()
            repeat(298) {
                // The sound of steps right after the shot does not make him forget it.
                if (steps && it % 10 == 0) world.sense(world.foes[hit]).hear(world, Vec2(50.0, 80.0))
                assertEquals(listOf<Long?>(null, null), world.partners, "$case, $it ticks later")
                assertTrue(world.minds.none { mind -> mind.covers }, case)
                world.play()
            }
            world.play(3)
            assertEquals(listOf<Long?>(2, 1), world.partners, case)
        }
        // A quieter sound is no reason to part.
        val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), at = Vec2(50.0, 80.0))
        world.play(60)
        world.sense().heard = Heard(Vec2(50.0, 80.0), world.tick, 39.0, blur = 0.0)
        world.play(60)
        assertEquals(listOf<Long?>(2, 1), world.partners)
    }

    @Test
    fun `Pair · a man whom a later phase moves is in no pair until it lets him go`() {
        for (index in 0..1) for (paired in listOf(true, false)) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 34.0), at = Vec2(50.0, 80.0))
            if (paired) world.play(60)
            // Not so long that the free one walks out of reach.
            repeat(150) {
                world.minds[index].taken = true
                world.play()
                assertEquals(listOf<Long?>(null, null), world.partners, "Man $index is taken, paired $paired, tick $it")
            }
            world.play(3)
            assertEquals(listOf<Long?>(2, 1), world.partners)
        }
    }

    @Test
    fun `Lost · how long he still presses the soldier can be read, and then he begins to search`() {
        val world = field(Vec2(30.0, 30.0))
        world.play()
        world.mind().enter(State.Lost(Vec2(40.0, 30.0)))
        for (left in 180 downTo 1) {
            assertEquals(left, world.mind().pressTicks)
            assertTrue(world.mind().state is State.Lost)
            world.play()
        }
        assertTrue(world.mind().state is State.Alert)
    }

    private val here = Vec2(50.0, 80.0)
    private val there = Vec2(50.0, 10.0)
    private fun World.known(foe: Foe) = (mind(foe).state as State.Alert).lastKnown

    /** A pair 5 m or so apart, or as far as asked, and one of the two hears something new. */
    private fun told(metres: Double, hears: Int, wall: CoverKind? = null, change: (World, Foe) -> Unit = { world, foe -> world.sense(foe).hear(world, there) }): World {
        val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 40.0 - metres), at = here)
        world.play()
        assertEquals(listOf<Long?>(2, 1), world.partners)
        if (wall != null) world.addCover(wall, Shape.Box(40.0, 40.0 - metres / 2 - 0.2, 20.0, 0.4))
        change(world, world.foes[hears])
        world.play(2)
        return world
    }

    @Test
    fun `Pair · one man tells the other only what he can say to him`() {
        for (hears in 0..1) {
            for (wall in listOf(null, CoverKind.CRATE)) {
                val near = told(5.5, hears, wall)
                assertEquals(listOf(there, there), near.foes.map { near.known(it) }, "Man $hears, $wall")
                assertEquals(listOf<Long?>(2, 1), near.partners)
                // Against a third man the place counts as new as it is, whoever tells it.
                assertEquals(near.minds[hears].newsTick, near.minds[1 - hears].newsTick)
            }
            for ((metres, wall) in listOf(6.6 to null, 15.0 to null, 5.5 to CoverKind.BRICK_WALL)) {
                val world = told(metres, hears, wall)
                val case = "Man $hears, $metres m, $wall"
                assertEquals(there to here, world.known(world.foes[hears]) to world.known(world.foes[1 - hears]), case)
                // They look in different places now, so each goes his own way.
                assertEquals(listOf<Long?>(null, null), world.partners, case)
                assertTrue(world.minds.none { it.covers }, case)
            }
            // While he sees the soldier he tells nothing. As soon as he does not, the other learns where he believes him.
            val world = told(5.0, hears) { world, foe -> world.sense(foe).see(world, there, now = true) }
            assertEquals(there to here, world.known(world.foes[hears]) to world.known(world.foes[1 - hears]))
            world.sense(world.foes[hears]).see(world, there)
            world.play(2)
            assertEquals(listOf(there, there), world.foes.map { world.known(it) })
        }
    }

    @Test
    fun `Pair · the newer place counts and not that of the nearer man`() {
        for (first in 0..1) for (metres in listOf(4.0, 12.0)) {
            val world = field(Vec2(50.0, 30.0), Vec2(50.0, 30.0 + metres))
            // One hears a step in the north. Later the other one, who is nearer to that place, hears one in the south.
            val (north, south) = Vec2(50.0, 5.0) to Vec2(50.0, 55.0)
            fun hears(index: Int, at: Vec2) = world.sense(world.foes[index]).let {
                it.aware = 75.0
                it.hear(world, at)
            }
            hears(first, north)
            world.sense(world.foes[1 - first]).far = true
            world.play(20)
            world.sense(world.foes[1 - first]).far = false
            hears(1 - first, south)
            world.play(3)
            if (metres < 6.0) {
                assertEquals(listOf(south, south), world.foes.map { world.known(it) }, "Man $first heard it first")
                assertEquals(listOf<Long?>(2, 1), world.partners)
            } else {
                assertEquals(north to south, world.known(world.foes[first]) to world.known(world.foes[1 - first]))
                assertEquals(listOf<Long?>(null, null), world.partners)
            }
        }
    }

    @Test
    fun `Pair · a step at the same place gives both more time, whoever hears it`() {
        for (hears in 0..1) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 37.0), cover = crates)
            world.play(560)
            val left = world.minds.maxOf { it.ticksLeft!! }
            world.sense(world.foes[hears]).hear(world, last + Vec2(0.2, 0.0))
            world.play(3)
            assertTrue(world.minds.all { it.ticksLeft!! >= left + 300 }, "Man $hears: from $left to ${world.minds.map { it.ticksLeft }}")
        }
    }

    @Test
    fun `Pair · whoever becomes the second man leaves his own search behind`() {
        val world = alarmed(Vec2(50.0, 50.0), Vec2(50.0, 15.0), cover = crates)
        world.sense(world.foes[1]).far = true
        world.play(400)
        assertTrue(world.minds[0].way != null && (world.minds[0].state as State.Alert).points.isNotEmpty())
        // The other one starts right at the place, so he leads.
        world.foes[1].pos = last
        world.sense(world.foes[1]).far = false
        world.play(2)
        assertTrue(world.minds[0].covers)
        // The places are the leader's now.
        assertEquals(world.minds[1].state, world.minds[0].state)
        assertTrue(!world.minds[0].there && world.minds[0].way == null)
    }

    @Test
    fun `Pair · two men who hear the same new sound both go there, and together`() {
        for (metres in listOf(4.0, 9.0)) for (every in listOf(0, 10)) {
            val world = alarmed(Vec2(50.0, 40.0), Vec2(50.0, 40.0 - metres), at = here)
            world.play()
            assertEquals(listOf<Long?>(2, 1), world.partners)
            var sound = there
            repeat(60) { tick ->
                // One sound, or steps that go on and move away from both.
                if (tick == 0 || every > 0 && tick % every == 0) {
                    sound = there + Vec2(0.0, 0.2 * tick)
                    for (foe in world.foes) world.sense(foe).hear(world, sound)
                }
                world.play()
                val case = "$metres m, every $every ticks, tick $tick"
                assertEquals(listOf(sound, sound), world.foes.map { world.known(it) }, case)
                assertEquals(listOf<Long?>(2, 1), world.partners, case)
            }
        }
    }

    @Test
    fun `Pair · in the tick of his own news nobody is sent off by the news of his partner`() {
        val world = alarmed(Vec2(50.0, 56.0), last)
        world.play(30)
        val looked = world.minds[1].looked
        assertTrue(world.minds[1].there && !world.minds[1].covers && looked > 5)
        // He hears it again where he stands, and the other one hears something else.
        world.sense(world.foes[0]).hear(world, last + Vec2(6.0, 0.0))
        world.sense(world.foes[1]).hear(world, last)
        world.play()
        assertEquals(looked + 1, world.minds[1].looked, "He begins his look again")
        assertEquals(last, world.known(world.foes[1]))
    }
}
