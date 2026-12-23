package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import org.junit.Assert.*
import org.junit.Test

class DressingInterruptionTest {
    private val palm = solve(BIND)[Socket.PALM_L].at
    private val half = 2 * TICKS_PER_SECOND

    private data class Sample(val opacity: Float, val length: Float, val left: Vec3, val support: Vec3)

    private inner class Run {
        val game = NightSession().apply {
            world.soldier.hp = 42.0
            toggleAutoFire()
            frame(0L)
        }
        private val patrol = PatrolStart(game)
        private var now = 0L
        val stock get() = game.world.soldier.bag.filter { it.itemId == "bandage" }.sumOf { it.count }

        fun sample(): Sample {
            val man = game.world.soldier
            val rig = patrol.pose(man.id)
            val matrix = rig.matrices(game.world)
            fun at(joint: Int, p: Vec3): Vec3 {
                val b = joint * 16
                fun axis(i: Int) = matrix[b+i]*p.x + matrix[b+i+4]*p.y + matrix[b+i+8]*p.z + matrix[b+i+12]
                return Vec3(axis(0), axis(1), axis(2))
            }
            val support = SOCKETS.getValue(checkNotNull(man.gun).weapon).support!!.at
            assertTrue(rig.dressingOpacity in 0f..1f && rig.dressingLength in 0f..1f)
            return Sample(rig.dressingOpacity, rig.dressingLength,
                at(Bone.HAND_L.ordinal, palm), at(JOINTS, support))
        }

        fun step(): Sample {
            now += 33_333_334L
            assertEquals(1, game.frame(now))
            return sample()
        }

        fun halfway(): Sample {
            game.heal()
            repeat(half) { step() }
            assertEquals(1, stock)
            assertEquals(.5f, game.healProgress, .0001f)
            return sample().also {
                assertTrue("no visible half-dressing", it.opacity > .0f && it.length > .0f && it.length < 1f)
            }
        }

        fun resume() {
            game.pause()
            now += 61_000_000_000L
            assertEquals(0, game.frame(now))
        }
    }

    @Test fun pausingMidWrapNeitherRestartsTheDressingNorUsesAnotherItem() {
        val uninterrupted = Run()
        val paused = Run()
        uninterrupted.halfway()
        val before = paused.halfway()
        paused.resume()
        assertEquals(before, paused.sample())
        repeat(half + 12) { assertEquals(uninterrupted.step(), paused.step()) }
        assertEquals(57.0, paused.game.world.soldier.hp, .0001)
        assertEquals(1, paused.stock)
        assertEquals(0f, paused.game.healProgress, .0f)
    }

    @Test fun sprintInterruptsTheWrapAndRestoresTheSupportingHandWithinTwelveTicks() {
        val run = Run()
        var previous = run.halfway()
        val hp = run.game.world.soldier.hp
        assertTrue((previous.left - previous.support).length > .10)
        run.game.toggleSprint()
        run.game.move(.0, 1.0, .0)
        repeat(18) { i ->
            val pose = run.step()
            // Measure relative to the moving rifle so sprint displacement is not a wrist jump.
            val delta = (pose.left - pose.support) - (previous.left - previous.support)
            assertTrue("hand jumped by ${delta.length} m on tick ${i + 1}", delta.length < .14)
            if (i >= 11) {
                assertEquals(.0f, pose.opacity, .0f)
                assertTrue((pose.left - pose.support).length < .02)
            }
            assertEquals(hp, run.game.world.soldier.hp, .0)
            assertEquals(0f, run.game.healProgress, .0f)
            assertEquals(1, run.stock)
            previous = pose
        }
    }

    @Test fun retryDuringTheWrapDoesNotLeaveClothOnTheFreshSoldier() {
        val run = Run()
        run.halfway()
        run.game.world.status = Status.LOST
        run.game.retry()
        assertEquals(Run().sample(), run.sample())
        assertEquals(2, run.stock)
        assertEquals(.0f, run.game.healProgress, .0f)
    }
}
