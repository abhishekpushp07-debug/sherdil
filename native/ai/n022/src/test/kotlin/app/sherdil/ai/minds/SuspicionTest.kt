package app.sherdil.ai.minds

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Shape
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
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
}
