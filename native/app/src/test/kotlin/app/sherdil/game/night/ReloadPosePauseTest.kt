package app.sherdil.game.night

import app.sherdil.actors.hold.*
import app.sherdil.actors.rig.*
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import org.junit.Assert.*
import org.junit.Test

/** Compare real rule ticks and palettes across a pause during an actual transfer. */
class ReloadPosePauseTest {
    private val rest = solve(BIND)

    private fun FloatArray.applyTo(joint: Int, pt: Vec3): Vec3 {
        val offset = joint * 16
        fun axis(i: Int) = this[offset+i]*pt.x + this[offset+i+4]*pt.y +
            this[offset+i+8]*pt.z + this[offset+i+12]
        return Vec3(axis(0), axis(1), axis(2))
    }

    private fun FloatArray.inGunSpace(point: Vec3): Vec3 {
        val d = point - applyTo(JOINTS, Vec3.ZERO)
        fun axis(i: Int) = this[PALETTE_FLOATS+i]*d.x + this[PALETTE_FLOATS+i+1]*d.y +
            this[PALETTE_FLOATS+i+2]*d.z
        return Vec3(axis(0), axis(4), axis(8))
    }

    private class Run(weapon: Weapon) {
        val game = NightSession(Attempt(chowki7(), Rules.BASE, 7L))
        val man = game.world.soldier
        val gun = Gun(709L, weapon, rounds = 1)
        val calibre = requireNotNull(weapon.calibre)
        val solver = Recent(man.id)
        val patrol: PatrolStart
        private var time = 0L

        init {
            man.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            man[man.hand] = gun
            man.ammo.take(calibre, man.ammo[calibre])
            man.ammo.add(calibre, if (weapon.feed == Feed.PER_ROUND) 1 else weapon.magazine)
            patrol = PatrolStart(game)
            game.toggleAutoFire()
            game.frame(time)
            step()
            game.reload()
        }

        fun step() {
            time += 33_333_334L
            assertEquals(1, game.frame(time))
            solver.observe(game.world)
        }

        fun palette(): FloatArray {
            val matrix = patrol.pose(man.id).matrices(game.world)
            return FloatArray(matrix.remaining()).also { matrix.get(it) }
        }

        fun tip() = checkNotNull(patrol.pose(man.id).muzzle(game.world))

        fun magazine(): FloatArray? = patrol.pose(man.id).magazineDelta?.copyOf()
        fun mechanism(): FloatArray? = patrol.pose(man.id).mechanism?.copyOf()

        fun pauseAtTransfer() {
            val before = palette()
            val box = magazine()
            val moving = mechanism()
            val tick = game.world.tick
            val action = man.action
            val fingerprint = game.world.fingerprint()
            game.pause()
            time += 61_000_000_000L
            assertEquals(0, game.frame(time))
            assertEquals(tick, game.world.tick)
            assertEquals(action, man.action)
            repeat(3) {
                assertArrayEquals(before, palette(), .0f)
                if (box != null) assertArrayEquals(box, magazine(), .0f)
                if (moving != null) assertArrayEquals(moving, mechanism(), .0f)
            }
            assertEquals(fingerprint, game.world.fingerprint())
        }
    }

    @Test fun reloadRaisesAndLowersALongGunWithoutSnappingAtEitherBoundary() {
        for (weapon in listOf(Weapon.INSAS, Weapon.AK, Weapon.SHOTGUN, Weapon.SNIPER, Weapon.LMG)) {
            val run = Run(weapon)
            val first = run.tip()
            var last = first
            var high = first.y
            for (tick in 1..reloadTicks(weapon) + 18) {
                run.step()
                val tip = run.tip()
                val d = (tip - last).length
                assertTrue("$weapon jumped $d metres at tick $tick", d < .16)
                assertEquals(tip, run.tip())
                high = maxOf(high, tip.y)
                last = tip
            }
            assertTrue("never lifted $weapon", high - first.y > .18)
            assertTrue("never lowered $weapon", (last - first).length < .05)
        }
    }

    @Test fun optionalWeaponStreamKeepsLegacyTraceBytesAndCapturesTheBeltAndLidTogether() {
        val run = Run(Weapon.LMG)
        val lens = ChaseCamera().apply { resize(960, 540) }
        val old = NightRouteRecorder(run.patrol)
        val stream = ByteArrayOutputStream()
        val recorder = NightRouteRecorder(run.patrol, DataOutputStream(stream))
        val original = ByteArrayOutputStream()
        val updated = ByteArrayOutputStream()
        var moving = 0
        repeat(reloadTicks(Weapon.LMG) + 1) { index ->
            run.step()
            lens.follow(run.game.world, run.game.view)
            old.write(DataOutputStream(original), lens, index + 1)
            recorder.write(DataOutputStream(updated), lens, index + 1)
            assertArrayEquals(original.toByteArray(), updated.toByteArray())
            assertEquals(80, stream.size())
            val data = DataInputStream(stream.toByteArray().inputStream())
            val box = run.magazine()
            val action = run.mechanism()
            repeat(16) { assertEquals(box?.get(it) ?: 0f, data.readFloat(), .0f) }
            repeat(4) { assertEquals(action?.get(it) ?: 0f, data.readFloat(), .0f) }
            if (action != null && box != null && box[13] != 0f) moving++
            original.reset()
            updated.reset()
            stream.reset()
        }
        assertTrue(moving > 0)
    }

    @Test fun cancellingAfterAnInterruptedAkSwingReturnsTheBoxOnceWithoutAddingRounds() {
        val run = Run(Weapon.AK)
        val reserve = run.man.ammo[run.calibre]
        val well = requireNotNull(SOCKETS.getValue(Weapon.AK).feed)
        val base = well + Vec3(.0, -.1655, -.048)
        for (tick in 1..reloadTicks(Weapon.AK)) {
            run.step()
            run.palette()
            val delta = run.magazine() ?: continue
            if (delta.applyTo(0, well).z - delta.applyTo(0, base).z <= .055) continue
            run.pauseAtTransfer()
            assertTrue(cancelReload(run.game.world))
            var returned = false
            repeat(10) {
                run.step()
                run.palette()
                if (run.magazine() == null) returned = true
                else assertFalse("box reappeared", returned)
                assertNull(run.man.action)
                assertEquals(reserve, run.man.ammo[run.calibre])
                assertEquals(1, run.gun.rounds)
            }
            assertTrue("box never returned", returned)
            return
        }
        fail("AK never swung clear of the well")
    }

    @Test fun handAndRoundsFollowTheUnpausedRunAcrossTheMagazineTransfer() {
        for (weapon in listOf(Weapon.PISTOL, Weapon.INSAS, Weapon.AK, Weapon.SHOTGUN, Weapon.SNIPER, Weapon.LMG)) {
            val original = Run(weapon)
            val interrupted = Run(weapon)
            val duration = reloadTicks(weapon)
            val initial = interrupted.man.ammo[interrupted.calibre]
            val expected = minOf(initial, weapon.magazine - 1 +
                if (weapon.feed == Feed.CLOSED_BOLT) 1 else 0)
            val pouch = rest[Bone.CHEST] * POUCH_ON_CHEST
            var paused = false
            var swing = .0
            var starts = 0
            var finishes = 0
            for (i in 1..duration + 2) {
                original.step()
                interrupted.step()
                val world = interrupted.game.world
                val action = interrupted.man.action as? Action.Reload
                starts += world.events.count { it is Event.ReloadStarted }
                finishes += world.events.count { it is Event.ReloadDone }
                if (i < duration) {
                    assertEquals("$weapon tick $i", duration - i, requireNotNull(action).ticksLeft)
                    assertEquals(reloadStage(duration, duration - i), action.stage)
                } else assertNull(action)
                val frame = interrupted.palette()
                val drawnPouch = frame.applyTo(Bone.CHEST.ordinal, pouch)
                val handling = requireNotNull(interrupted.solver.hands(frame.inGunSpace(drawnPouch)))
                val part = handling.box
                if (weapon == Weapon.INSAS || weapon == Weapon.AK || weapon == Weapon.PISTOL) {
                    val well = requireNotNull(SOCKETS.getValue(weapon).feed)
                    val box = requireNotNull(part)
                    val delta = interrupted.magazine()
                    if ((box.at - well).length < 1e-8) {
                        assertNull("$weapon retained a loose magazine at $i", delta)
                    } else {
                        val d = requireNotNull(delta) { "$weapon magazine stayed seated at $i" }
                        assertEquals(16, d.size)
                        // The exported magazine moves in gun space before the final rigid joint.
                        val top = well + d.applyTo(0, well)
                        val base = well + when (weapon) {
                            Weapon.AK -> Vec3(.0, -.1655, -.048)
                            Weapon.PISTOL -> Vec3(.0, -.015, .0)
                            else -> Vec3(.0, -.157, -.029)
                        }
                        val foot = base + d.applyTo(0, base)
                        assertEquals(.0, (top - box.at).length, .0001)
                        assertEquals(.0, (foot - box.place * (base - well)).length, .0001)
                        swing = maxOf(swing, base.z - well.z - (foot.z - top.z))
                    }
                }
                if (weapon == Weapon.SHOTGUN || weapon == Weapon.SNIPER || weapon == Weapon.LMG) {
                    val feed = requireNotNull(SOCKETS.getValue(weapon).feed)
                    val delta = interrupted.magazine()
                    if (part == null) assertNull("phantom round for $weapon on $i", delta)
                    else {
                        val visible = requireNotNull(delta) { "missing $weapon round at tick $i" }
                        assertEquals(1f, visible[15], .0f)
                        assertEquals(.0, (feed + visible.applyTo(0, feed) - part.at).length, .0001)
                    }
                    val moving = interrupted.mechanism()
                    fun posed(p: Vec3): Vec3 {
                        val m = moving ?: return p
                        return p + Vec3(.0, p.y * m[0] - p.z * m[1] + m[2], p.y * m[1] + p.z * m[0] + m[3])
                    }
                    if (weapon == Weapon.LMG) {
                        val (hinge, tail) = lidEnds(feed, .0)
                        assertEquals(.0, (posed(hinge) - hinge).length, .00001)
                        assertEquals(.0, (posed(tail) - lidEnds(feed, handling.lid).second).length, .00001)
                    } else if (weapon == Weapon.SNIPER) {
                        val handle = requireNotNull(SOCKETS.getValue(weapon).bolt)
                        assertEquals(handle.z + BOLT_TRAVEL * handling.bolt, posed(handle).z, .00001)
                    }
                    if (handling.bolt == .0 && handling.lid == .0) assertNull(moving)
                }
                if (!paused && action?.stage == ReloadStage.MID && part?.fresh == true &&
                    (part.at - requireNotNull(SOCKETS.getValue(weapon).feed)).length > .04) {
                    val actual = frame.applyTo(Bone.HAND_L.ordinal, rest[Socket.PALM_L].at)
                    val intended = frame.applyTo(JOINTS, handling.left.at)
                    val error = (actual - intended).length
                    assertTrue("$weapon hand missed transfer by $error m", error < .005)
                    interrupted.pauseAtTransfer()
                    paused = true
                }
                assertArrayEquals("$weapon at tick $i", original.palette(), frame, .0f)
                assertArrayEquals(original.mechanism(), interrupted.mechanism(), .0f)
                val expectedPart = original.magazine()
                if (expectedPart == null) assertNull(interrupted.magazine())
                else assertArrayEquals(expectedPart, interrupted.magazine(), .0f)
                assertEquals(original.game.world.fingerprint(), world.fingerprint())
                assertEquals(initial + 1, interrupted.gun.rounds + interrupted.man.ammo[interrupted.calibre])
                assertEquals(if (i < duration) 1 else expected + 1, interrupted.gun.rounds)
            }
            if (weapon == Weapon.AK) assertTrue("rocking foot moved only $swing m", swing > .055)
            if (weapon == Weapon.INSAS) assertEquals(.0, swing, .0001)
            assertTrue("missing $weapon transfer", paused)
            assertEquals(1, starts)
            assertEquals(1, finishes)
        }
    }
}
