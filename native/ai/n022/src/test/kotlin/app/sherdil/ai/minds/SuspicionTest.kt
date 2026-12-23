package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SuspicionTest {
    private val home = Vec2(30.0, 30.0)

    private fun World.noise(at: Vec2) {
        sense().aware = 35.0
        sense().hear(this, at)
        play()
        assertEquals(at, (mind().state as State.Suspicious).spot)
        sense().aware = 0.0
    }

    @Test
    fun `States · he walks to the noise and comes back`() {
        // The first noise comes from straight ahead, and the second from behind him.
        for (spot in listOf(Vec2(30.0, 20.0), Vec2(30.0, 40.0))) {
            val world = field(home)
            val foe = world.foes[0]
            world.noise(spot)
            var arrived = -1
            var left = -1
            val looks = mutableListOf<Double>()
            world.watch(1500, speed = 1.4) { tick ->
                val near = distance(foe.pos, spot) <= 1.5
                if (arrived < 0 && near) arrived = tick
                if (left < 0 && world.mind().state == State.Routine) left = tick
                if (left < 0) {
                    assertEquals(Stance.STAND, foe.stance)
                    assertTrue(world.mind().pose == if (foe.velocity == AT_REST) Pose.STAND else Pose.WALK, "The weapon stays down")
                    if (near) looks += turn(headingOf(spot - foe.pos), foe.heading) * 180 / PI
                }
                if (left >= 0 && tick >= left + 270) assertTrue(distance(foe.pos, home) < 1.0, "He is not back after 9 s")
            }
            assertTrue(arrived in 1 until 270, "He came after $arrived ticks")
            assertTrue(left - arrived in 239..361)
            assertTrue(looks.max() in 40.0..45.5 && looks.min() in -45.5..-40.0, "He looked from ${looks.min()} to ${looks.max()}")
            assertEquals(home to 0.0, foe.pos to foe.heading)
        }
    }

    @Test
    fun `Suspicion · first he stops and turns, and then he goes`() {
        for (spot in listOf(Vec2(30.0, 20.0), Vec2(30.0, 40.0), Vec2(40.0, 30.0))) {
            val world = field(home)
            val foe = world.foes[0]
            world.noise(spot)
            var stood = 0
            world.watch(60) { if (foe.pos == home) stood++ }
            assertTrue(stood in 17..24, "He stood for $stood ticks")
            assertTrue(foe.pos != home)
        }
    }

    @Test
    fun `Suspicion · a noise close by makes him turn to it and look`() {
        val world = field(home)
        world.noise(Vec2(30.0, 31.0))
        world.watch(30)
        assertEquals(home, world.foes[0].pos)
        assertTrue(abs(turn(PI, world.foes[0].heading)) < PI / 3, "He looks away from it")
    }

    @Test
    fun `Suspicion · behind a wall he looks from where he stands and goes home`() {
        val world = field(home)
        val foe = world.foes[0]
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(27.0, 25.0, 6.0, 0.4))
        world.noise(Vec2(30.0, 20.0))
        var still = 0
        world.watch(1300) { if (world.mind().state is State.Suspicious && foe.velocity == AT_REST) still++ }
        assertTrue(still >= 240, "He pushed against the wall")
        assertEquals(State.Routine to home, world.mind().state to foe.pos)
    }

    @Test
    fun `Suspicion · once he has given up a place he looks on even when he drifts`() {
        val world = field(home)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(17.0, 25.0, 26.0, 0.4))
        world.noise(Vec2(30.0, 20.0))
        repeat(400) { if (!world.mind().there) world.watch(1) }
        assertTrue(world.mind().there)
        repeat(230) {
            world.foes[0].pos = Vec2(30.0 + it * 0.01, 26.0)
            world.play()
            assertTrue(world.mind().there)
        }
    }

    @Test
    fun `Suspicion · a second noise on his way home does not move his home`() {
        val world = field(home)
        world.noise(Vec2(30.0, 25.0))
        repeat(1000) { if (world.mind().state != State.Routine) world.watch(1) }
        world.watch(40)
        assertTrue(world.foes[0].pos != home)
        world.noise(Vec2(25.0, 25.0))
        world.watch(1500)
        assertEquals(State.Routine to home, world.mind().state to world.foes[0].pos)
    }

    @Test
    fun `Suspicion · after a time far away he goes on to the spot`() {
        val world = field(home)
        val spot = Vec2(30.0, 20.0)
        world.noise(spot)
        world.watch(60)
        world.sense().far = true
        world.play(900)
        world.foes[0].pos = Vec2(45.0, 30.0)
        world.sense().far = false
        assertEquals(emptyList(), world.play(200))
        world.watch(400)
        assertTrue(distance(world.foes[0].pos, spot) <= 1.6)
    }

    /** A man who hears someone run up and down behind a wall. */
    private fun steps(begin: World.() -> Unit = {}, look: World.() -> Unit = {}): World {
        val world = field(Vec2(30.0, 34.0), soldier = Vec2(26.0, 24.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(10.0, 25.5, 40.0, 0.4))
        val rules = Rules.BASE.withMinds()
        world.begin()
        repeat(600) { tick ->
            rules.step(world, Input(mx = if (tick / 60 % 2 == 0) 1.0 else -1.0, holdFire = true))
            world.look()
        }
        return world
    }

    @Test
    fun `Suspicion · footsteps that do not stop cannot hold him in place`() {
        val world = steps()
        assertTrue(distance(world.foes[0].pos, Vec2(30.0, 34.0)) > 2.0, "He stands at ${world.foes[0].pos} in ${world.mind().state}")
    }

    @Test
    fun `Search · footsteps that do not stop keep a searching man walking`() {
        val start = Vec2(30.0, 34.0)
        var lists = 0
        var before: List<Vec2>? = null
        var farthest = 0.0
        steps(begin = { mind().enter(State.Alert(Vec2(30.0, 25.0))) }) {
            val now = (mind().state as? State.Alert)?.points.orEmpty()
            if (now.isNotEmpty() && now !== before) lists++
            before = now
            farthest = maxOf(farthest, distance(start, foes[0].pos))
        }
        assertTrue(farthest > 2.0)
        assertTrue(lists <= 10, "He worked out $lists lists in 20 s")
    }

    /** How often he turns back the other way in so many ticks. */
    private fun World.turnsBack(ticks: Int, each: (Int) -> Unit): Int {
        var way = 0.0
        var count = 0
        repeat(ticks) { tick ->
            val before = foes[0].heading
            each(tick)
            val turned = turn(before, foes[0].heading)
            if (abs(turned) > 1e-9) {
                if (turned * way < 0) count++
                way = turned
            }
        }
        return count
    }

    @Test
    fun `Suspicion · a sound that goes on does not make his head twitch, and he still looks round`() {
        val spot = Vec2(30.0, 31.0)
        for (state in listOf(State.Suspicious(spot), State.Alert(spot))) for (crates in 0..2) {
            val world = field(home)
            repeat(crates) { world.addCover(CoverKind.CRATE, Shape.Box(33.0 - 7 * it, 32.0, 1.0, 1.0)) }
            world.play()
            world.mind().enter(state)
            world.play(60)
            val sides = mutableListOf<Double>()
            val back = world.turnsBack(300) { tick ->
                if (tick % 10 == 0) world.sense().hear(world, spot)
                world.play()
                sides += world.foes[0].heading
            }
            assertEquals(state::class, world.mind().state::class)
            // A calm look turns back twice in 4 s.
            assertTrue(back <= 6, "$state: he turns back $back times in 10 s")
            assertTrue(sides.max() - sides.min() > PI / 3, "$state: the sound freezes him")
        }
    }

    @Test
    fun `Suspicion · running steps behind a wall do not make his head twitch`() {
        val world = field(Vec2(30.0, 34.0), soldier = Vec2(26.0, 24.0))
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(10.0, 25.5, 40.0, 0.4))
        val rules = Rules.BASE.withMinds()
        val back = world.turnsBack(600) { tick -> rules.step(world, Input(mx = if (tick / 60 % 2 == 0) 1.0 else -1.0, holdFire = true)) }
        assertTrue(back <= 16, "He turns back $back times in 20 s, and the steps turn round 10 times")
    }

    @Test
    fun `Suspicion · a sound that goes on where he cannot get to does not send him at the wall again`() {
        val spot = Vec2(30.0, 34.0)
        val world = field(home)
        world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 31.0, 50.0, 0.4))
        world.play()
        world.mind().enter(State.Suspicious(spot))
        repeat(600) { if (!world.mind().there) world.play() }
        assertTrue(world.mind().there && distance(world.foes[0].pos, spot) > 2.0)
        val back = world.turnsBack(300) { tick ->
            if (tick % 10 == 0) world.sense().hear(world, spot)
            world.play()
            assertTrue(world.mind().there, "He walks at the wall again at $tick")
        }
        assertTrue(back <= 6, "He turns back $back times in 10 s")
    }

    @Test
    fun `Suspicion · a sound farther off startles a man who looks round already`() {
        val world = field(home)
        world.noise(Vec2(30.0, 31.0))
        world.watch(60)
        world.noise(Vec2(40.0, 30.0))
        var stood = 0
        world.watch(60) { if (world.foes[0].pos == home) stood++ }
        assertTrue(stood in 16..24, "He stood for $stood ticks")
    }

    @Test
    fun `Suspicion · a sound that moves on across open ground leads him after it`() {
        val world = field(Vec2(30.0, 26.0))
        world.play()
        world.mind().enter(State.Suspicious(Vec2(30.0, 30.0)))
        world.play(150)
        assertTrue(world.mind().there)
        val steps = world.foes[0].pos + Vec2(0.0, 2.7)
        repeat(30) {
            world.sense().hear(world, steps)
            world.play(20)
        }
        assertTrue(distance(world.foes[0].pos, steps) <= 1.6, "He stays ${distance(world.foes[0].pos, steps)} m away")
    }

    @Test
    fun `Suspicion · steps that creep away never shake him off or make him flicker`() {
        for (seed in 1L..30L) for (every in listOf(3, 10, 40)) for (alert in listOf(false, true)) {
            val case = "Seed $seed, a sound every $every ticks, alert $alert"
            val world = field(Vec2(30.0, 26.0))
            world.addCover(CoverKind.CRATE, Shape.Box(32.0, 31.0, 1.0, 1.0))
            world.play()
            var spot = Vec2(30.0, 31.0)
            world.mind().enter(if (alert) State.Alert(spot) else State.Suspicious(spot))
            val step = forward(seed * 2.4) * (1.0 / 30)
            var way = 0.0
            var back = 0
            var nearest = 99.0
            repeat(600) { tick ->
                spot += step
                if (tick % every == 0) world.sense().hear(world, spot)
                val before = world.foes[0].heading
                world.watch(1)
                val turn = turn(before, world.foes[0].heading)
                if (abs(turn) > 1e-9) {
                    if (turn * way < 0) back++
                    way = turn
                }
                if (tick > 300) nearest = min(nearest, distance(world.foes[0].pos, spot))
            }
            assertTrue(nearest <= 6.0, "$case: never nearer than $nearest m")
            assertTrue(every == 3 || back <= 28, "$case: he turns back $back times")
        }
    }

    @Test
    fun `Suspicion · once the sound ends he goes home in time, with a wall in between or not`() {
        for (alert in listOf(false, true)) for (wall in listOf(false, true)) for (every in listOf(5, 50)) {
            val world = field(Vec2(30.0, 26.0))
            if (wall) world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 29.0, 50.0, 0.4))
            val spot = Vec2(30.0, 32.0)
            world.play()
            world.mind().enter(if (alert) State.Alert(spot) else State.Suspicious(spot))
            repeat(900) {
                if (it % every == 0) world.sense().hear(world, spot)
                world.play()
                assertTrue(world.mind().state != State.Routine, "He gives up while it is loud")
            }
            val ticks = (1..3000).first { world.play(); world.mind().state == State.Routine }
            assertTrue(ticks in (if (alert) 840..1351 else 185..700), "Alert $alert, wall $wall, every $every: $ticks ticks")
        }
    }

    @Test
    fun `Search · soon after the sound ends he looks behind the cover`() {
        val spot = Vec2(30.0, 31.0)
        val world = field(Vec2(30.0, 26.0))
        world.addCover(CoverKind.CRATE, Shape.Box(35.0, 34.0, 1.0, 1.0))
        world.play()
        world.mind().enter(State.Alert(spot))
        val middles = mutableSetOf<Double>()
        repeat(700) {
            if (it % 10 == 0) world.sense().hear(world, spot)
            world.play()
            if (world.mind().there) middles += world.mind().look
        }
        assertEquals(0, world.mind().point)
        // While it is loud he looks at one quarter after the other.
        assertTrue(middles.size >= 3 && middles.zipWithNext().all { (one, next) -> abs(turn(one, next) - PI / 2) < 1e-9 }, "$middles")
        val ticks = (1..900).first { world.play(); world.mind().point > 0 }
        assertTrue(ticks in 30..165, "$ticks ticks")
    }

    @Test
    fun `Search · stopped by a wall he keeps facing the sound behind it`() {
        for (behind in listOf(0.6, 1.5, 3.0)) {
            val spot = Vec2(30.0, 29.9 + behind)
            val world = field(Vec2(30.0, 26.0))
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(5.0, 29.5, 50.0, 0.4))
            world.play()
            world.mind().enter(State.Alert(spot))
            var away = 0
            repeat(1500) {
                if (it % 15 == 0) world.sense().hear(world, spot)
                world.play()
                if (it >= 300 && abs(turn(headingOf(spot - world.foes[0].pos), world.foes[0].heading)) > PI / 2 + 0.01) away++
            }
            assertEquals(0, away, "So many ticks he faces away from a sound $behind m behind the wall")
            // More sound gives him more time.
            assertTrue(world.mind().state is State.Alert)
        }
    }

    @Test
    fun `Suspicion · he turns to a sound that moves round him`() {
        val world = field(Vec2(30.0, 30.0))
        world.play()
        world.mind().enter(State.Suspicious(Vec2(30.0, 29.0)))
        world.play(60)
        val steps = Vec2(30.0, 31.3)
        repeat(12) {
            world.sense().hear(world, steps)
            world.play(10)
        }
        repeat(100) {
            world.play()
            assertTrue(abs(turn(headingOf(steps - world.foes[0].pos), world.foes[0].heading)) < 0.9, "He looks away after $it ticks")
        }
    }

    @Test
    fun `Suspicion · a second sound from the middle of a crate leads him to the free ground on his side of it`() {
        val world = field(home)
        world.addCover(CoverKind.CRATE, Shape.Box(29.0, 19.0, 2.0, 2.0))
        world.play()
        world.noise(Vec2(30.0, 40.0))
        world.sense().hear(world, Vec2(30.0, 20.0))
        world.play()
        val spot = (world.mind().state as State.Suspicious).spot
        assertTrue(distance(spot, Vec2(30.0, 21.5)) < 0.01, "$spot")
    }
}
