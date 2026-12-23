package app.sherdil.game.night

import app.sherdil.actors.hold.SOCKETS
import app.sherdil.actors.rig.*
import app.sherdil.rules.TICKS_PER_SECOND
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import org.junit.Assert.*
import org.junit.Test

class HealingMotionTest {
    private val bind = solve(BIND)

    private fun FloatArray.at(joint: Int, p: Vec3): Vec3 {
        val b = joint * 16
        fun axis(i: Int) = this[b+i]*p.x + this[b+i+4]*p.y + this[b+i+8]*p.z + this[b+i+12]
        return Vec3(axis(0), axis(1), axis(2))
    }

    private class Run {
        val game = NightSession().apply {
            world.soldier.hp = 42.0
            toggleAutoFire()
            frame(0L)
        }
        val patrol = PatrolStart(game)
        var time = 0L
        fun pose(): FloatArray {
            val m = patrol.pose(game.world.soldier.id).matrices(game.world)
            return FloatArray(m.remaining()).also { m.get(it) }
        }
        fun step(): FloatArray {
            time += 33_333_334L
            assertEquals(1, game.frame(time))
            return pose()
        }
    }

    private fun FloatArray.left() = at(Bone.HAND_L.ordinal, bind[Socket.PALM_L].at)
    private fun FloatArray.forearmGap(): Double {
        val elbow = at(Bone.FOREARM_R.ordinal, bind[Bone.FOREARM_R].at)
        val wrist = at(Bone.HAND_R.ordinal, bind[Bone.HAND_R].at)
        val axis = wrist - elbow
        val along = ((left() - elbow) dot axis) / (axis dot axis)
        return (left() - mix(elbow, wrist, along.coerceIn(.0, 1.0))).length
    }

    @Test fun palmTravelsAlongTheClothWithoutCrossingTheBone() {
        val run = Run()
        run.step()
        run.game.heal()
        var first = .0
        var last = .0
        for (tick in 1..95) {
            val frame = run.step()
            if (tick < 40) continue
            val wrist = frame.at(Bone.HAND_R.ordinal, bind[Bone.HAND_R].at)
            val elbow = frame.at(Bone.FOREARM_R.ordinal, bind[Bone.FOREARM_R].at)
            val along = (frame.left() - wrist) dot (elbow - wrist).unit()
            val gap = frame.forearmGap()
            assertTrue("palm off the cloth at $tick ($along m from wrist)", along in .076.. .146)
            assertTrue("palm at $gap m from bone on tick $tick", gap in .028.. .073)
            if (tick == 40) first = along
            last = along
        }
        assertTrue("cloth stalled", last - first > .042)
    }

    @Test fun optionalDressingStreamCapturesOnlyThePlayerAndKeepsExistingFramesIntact() {
        val run = Run()
        val lens = ChaseCamera().apply { resize(960, 540) }
        val before = NightRouteRecorder(run.patrol)
        val stream = ByteArrayOutputStream()
        val after = NightRouteRecorder(run.patrol, dressing = DataOutputStream(stream))
        run.game.heal()
        for (tick in 1..180) {
            run.step()
            if (tick != 1 && tick != 60 && tick != 100 && tick != 180) continue
            lens.follow(run.game.world, run.game.view)
            val old = ByteArrayOutputStream()
            val new = ByteArrayOutputStream()
            before.write(DataOutputStream(old), lens, tick)
            after.write(DataOutputStream(new), lens, tick)
            assertArrayEquals(old.toByteArray(), new.toByteArray())
            assertEquals(8, stream.size())
            val data = DataInputStream(stream.toByteArray().inputStream())
            assertEquals(if (tick == 60 || tick == 100) 1f else 0f, data.readFloat(), .0f)
            val length = data.readFloat()
            when (tick) {
                60 -> assertTrue(length > 0f && length < 1f)
                100 -> assertEquals(1f, length, .0f)
                else -> assertEquals(0f, length, .0f)
            }
            stream.reset()
        }
    }

    @Test fun bandageReachesTheSleeveAndReturnsToTheWeaponAcrossAPause() {
        val control = Run()
        val run = Run()
        val game = run.game
        val gun = checkNotNull(game.world.soldier.gun)
        val muzzle = SOCKETS.getValue(gun.weapon).muzzle
        val duration = 4 * TICKS_PER_SECOND
        var previous = run.step()
        assertArrayEquals(control.step(), previous, .0f)
        game.heal()
        var first: Vec3? = null
        var firstTick = 0
        var lastTick = 0
        var stroke = .0
        for (tick in 1..duration + 18) {
            val idle = control.step()
            val frame = run.step()
            val left = frame.left()
            val grip = frame.at(JOINTS, Vec3.ZERO)
            val right = frame.at(Bone.HAND_R.ordinal, bind[Socket.PALM_R].at)
            assertTrue("released the grip at $tick", (grip - right).length < .015)
            assertTrue("palm jumped at $tick", (left - previous.left()).length < .13)
            assertTrue("muzzle jumped at $tick", (frame.at(JOINTS, muzzle) - previous.at(JOINTS, muzzle)).length < .16)
            if (tick < duration && frame.forearmGap() < .10) {
                assertTrue(idle.forearmGap() > .25)
                assertTrue("aiming during treatment", frame.at(JOINTS, muzzle).y < grip.y)
                if (first == null) {
                    first = left
                    firstTick = tick
                    val progress = game.healProgress
                    assertTrue(progress > 0f)
                    game.pause()
                    run.time += 61_000_000_000L
                    assertEquals(0, game.frame(run.time))
                    assertEquals(progress, game.healProgress, .0f)
                    assertArrayEquals(frame, run.pose(), .0f)
                }
                lastTick = tick
                stroke = maxOf(stroke, (left - first).length)
            }
            if (tick == duration) assertEquals(57.0, game.world.soldier.hp, .0001)
            if (tick == duration + 18) {
                assertTrue("support hand not returned", (left - idle.left()).length < .015)
                assertTrue("barrel not returned", (frame.at(JOINTS, muzzle) - idle.at(JOINTS, muzzle)).length < .015)
            }
            previous = frame
        }
        assertTrue("no separated contacts at the sleeve", lastTick - firstTick >= 12)
        assertTrue("frozen dressing hand, stroke $stroke m", stroke > .025)
        assertEquals(0, game.playerShots)
    }
}
