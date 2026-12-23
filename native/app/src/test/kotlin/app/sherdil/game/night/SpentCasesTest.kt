package app.sherdil.game.night

import app.sherdil.actors.rig.Frame
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.turnY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class SpentCasesTest {
    private val world = chowki7().start(7L)
    private val man = world.soldier
    private val guard = world.foes.first()
    private val shot = Event.Shot(man.id, Weapon.INSAS, man.pos, guard.pos, guard.id)
    private val grip = Frame(Vec3(80.0, snowHeight(137.0) + 1.25, 137.0))
    private val lens = ChaseCamera().apply { resize(960, 540); turn(-yawDegrees, .0); follow(world) }
    private val mesh = ShotMesh()
    private val bytes = ByteBuffer.allocateDirect(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)
    private val cases = SpentCases()

    private fun tick(vararg events: Event, pose: Frame? = grip) {
        Rules.EMPTY.step(world, Input())
        world.events.addAll(events)
        val before = world.fingerprint()
        cases.observe(world) { pose }
        assertEquals(before, world.fingerprint())
    }

    private fun draw(): ByteArray {
        val count = mesh.write(emptyList(), lens, bytes, cases = cases)
        assertEquals(count * 4 * ShotMesh.STRIDE, bytes.remaining())
        return ByteArray(bytes.remaining()).also { bytes.duplicate().get(it) }
    }

    private fun centre(): Vec3 {
        draw()
        assertTrue(bytes.remaining() > 0)
        fun axis(k: Int) = (0..3).sumOf { bytes.getFloat(it * ShotMesh.STRIDE + k).toDouble() } * .25
        return Vec3(axis(0), axis(4), axis(8))
    }

    @Test fun dischargeUsesReceiverOnceAndTheCaseDoesNotFollowTheCameraOrGun() {
        tick(shot)
        assertEquals(1, cases.size)
        val port = centre()
        assertTrue("INSAS port $port", (port - grip * Vec3(.03, .084, -.076)).length < .008)
        val first = draw()
        repeat(3) {
            cases.observe(world) { error("resampled a paused shot") }
            assertArrayEquals(first, draw())
        }
        lens.turn(8.0, 1.0)
        lens.follow(world)
        assertTrue((centre() - port).length < .00003)
        tick(pose = Frame(Vec3(10.0, 10.0, 10.0)))
        val next = centre()
        assertTrue(next.x > port.x + .035 && next.y > port.y && next.z > port.z)
        tick()
        val end = centre()
        assertEquals(-9.81, (end.y - 2 * next.y + port.y) * TICKS_PER_SECOND * TICKS_PER_SECOND, .03)
    }

    @Test fun caseBouncesOnceAboveTheSlopeThenClearsWithoutAnotherShot() {
        tick(shot, pose = Frame(grip.at, turnY(-90.0)))
        val origin = centre()
        var rising = true
        var bounces = 0
        var previous = origin.y
        repeat(55) {
            tick()
            if (cases.size > 0) {
                val p = centre()
                assertTrue("lost weapon rotation", p.z > origin.z)
                assertTrue("sank into terrain", p.y >= snowHeight(p.z) - .001)
                if (!rising && p.y > previous + .001) bounces++
                rising = p.y >= previous
                previous = p.y
            }
        }
        assertEquals(1, bounces)
        assertEquals(0, cases.size)
        assertTrue(draw().isEmpty())
    }

    @Test fun onlyVisibleSelfLoadingGunsEmitAndRetryClearsThePool() {
        val enemy = Event.Shot(guard.id, guard.kind.weapon, guard.pos, man.pos, man.id)
        world.visible.clear()
        Rules.EMPTY.step(world, Input())
        world.events += enemy
        cases.observe(world) { error("sampled a hidden soldier") }
        assertEquals(0, cases.size)
        tick(shot, pose = null)
        assertEquals(0, cases.size)
        world.visible += guard.id
        tick(enemy)
        assertEquals(1, cases.size)
        val fresh = chowki7().start(7L)
        repeat(world.tick.toInt()) { Rules.EMPTY.step(fresh, Input()) }
        cases.observe(fresh) { error("replayed stale event") }
        assertEquals(0, cases.size)
    }

    @Test fun eachSelfLoaderEjectsItsOwnSizeAndManualActionsWaitForCycling() {
        for (weapon in Weapon.entries) {
            cases.clear()
            man.hand = when (weapon) {
                Weapon.PISTOL -> Slot.SIDE
                Weapon.KHUKRI -> Slot.KHUKRI
                else -> Slot.LONG0
            }
            if (man.hand != Slot.KHUKRI) man[man.hand] = world.newGun(weapon)
            tick(shot.copy(weapon = weapon, flash = false))
            val length = when (weapon) {
                Weapon.PISTOL, Weapon.SMG -> .019
                Weapon.INSAS, Weapon.CARBINE -> .045
                Weapon.AK -> .039
                Weapon.DMR, Weapon.LMG -> .051
                else -> {
                    assertEquals(weapon.name, 0, cases.size)
                    continue
                }
            }
            assertEquals(weapon.name, 1, cases.size)
            draw()
            fun z(i: Int) = bytes.getFloat(i * ShotMesh.STRIDE + 8).toDouble()
            assertEquals(weapon.name, length, (z(2) + z(3) - z(0) - z(1)) * .5, .00003)
        }
    }

    @Test fun volleysReuseSlotsAndNeverDisplaceAFlareOrTheLastVisibleFlash() {
        val mission = chowki7()
        val view = Attempt(mission, Rules.BASE, 7L).view().copy(
            step = mission.steps.filterIsInstance<Step.Defend>().single(), flareTicks = 485)
        tick(*Array(48) { shot })
        assertEquals(16, cases.size)
        val crowd = List(ShotMesh.LIMIT) { NightBurst(BurstKind.FLASH, 1L, it, grip.at, grip.at + Vec3.FORWARD) }
        val old = mesh.write(crowd, lens, bytes, view)
        val prefix = ByteArray(bytes.remaining()).also { bytes.duplicate().get(it) }
        val packed = mesh.write(crowd, lens, bytes, view, cases)
        assertTrue(packed in old..ShotMesh.QUADS)
        assertArrayEquals(prefix, ByteArray(prefix.size).also { bytes.duplicate().get(it) })
        repeat(60) { cases.finishFrame() }
        assertEquals(0, cases.size)
        tick(shot)
        cases.clear()
        assertEquals(0, cases.size)
    }
}
