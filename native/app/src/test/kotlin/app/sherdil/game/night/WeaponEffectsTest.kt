package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import org.junit.Assert.*
import org.junit.Test

class WeaponEffectsTest {
    private val world = chowki7().start(7L)
    private val player = world.soldier
    private val guard = world.foes.first()
    private val mesh = ShotMesh()
    private val buffer = ByteBuffer.allocate(ShotMesh.QUADS * 4 * ShotMesh.STRIDE).order(ByteOrder.LITTLE_ENDIAN)
    private val lens = ChaseCamera().apply { resize(1280, 720); follow(world) }
    private val start = Vec3(player.pos.x, 1.6, player.pos.y)
    private fun vertex(i: Int): Vec3 {
        val p = i * ShotMesh.STRIDE
        return Vec3(buffer.getFloat(p).toDouble(), buffer.getFloat(p+4).toDouble(), buffer.getFloat(p+8).toDouble())
    }

    private fun record(gun: Gun, real: Boolean = false): List<NightBurst> {
        val observer = NightBursts { start }
        guard.pos = Vec2(player.pos.x, player.pos.y - if (real) 5.0 else 15.0)
        world.visible += guard.id
        Rules.EMPTY.step(world, Input())
        if (real) shootAt(world, player, gun.weapon, guard, .0, gun)
        else world.events += Event.Shot(player.id, gun.weapon, player.pos, guard.pos, guard.id)
        val before = world.fingerprint()
        observer.observe(world)
        assertEquals(before, world.fingerprint())
        return observer.effects
    }

    private fun flashWidth(events: List<NightBurst>): Double {
        val flash = events.single { it.kind == BurstKind.FLASH }
        assertTrue(mesh.write(listOf(flash), lens, buffer) in 2..4)
        // Remove the prescribed per-shot jitter to compare two different shot ticks.
        val seed = ((flash.tick.toInt() * 137 + flash.ordinal * 83) and 255) / 255.0
        return (vertex(0) - vertex(1)).length / (.83 + .34 * seed)
    }

    @Test fun nineGunsProduceDistinctFlashWidthsAndTraceLengthsInMetres() {
        val widths = mutableSetOf<Int>()
        val lengths = mutableSetOf<Int>()
        val guns = Weapon.entries.filter { it.type != WeaponClass.MELEE && it.type != WeaponClass.LAUNCHER }
        assertEquals(9, guns.size)
        for (gun in guns) {
            val events = record(Gun(11, gun))
            val width = flashWidth(events)
            assertTrue(width in .035.. .8)
            widths += (width * 1000).toInt()
            val tracer = events.single { it.kind == BurstKind.TRACER }
            assertEquals(2, mesh.write(listOf(tracer), lens, buffer))
            val tail = (vertex(0) + vertex(1)) * .5
            val tip = (vertex(2) + vertex(3)) * .5
            assertTrue((tip - tracer.to).length < .00003)
            val length = (tip - tail).length
            assertTrue("long continuous beam for $gun: $length", length in .35..10.0)
            lengths += (length * 1000).toInt()
        }
        assertEquals("shared flash widths", 9, widths.size)
        assertEquals("shared tracer lengths", 9, lengths.size)
    }

    @Test fun suppressionLeavesAOneFifthFlashAndTheImpactButNoVisibleTrace() {
        val choices = Weapon.entries.filter { it.firstMode != null && Gun(1, it).takes(SUPPRESSOR) }
        assertEquals(4, choices.size)
        for (weapon in choices) {
            val standard = record(Gun(1, weapon), real = true)
            val quiet = record(Gun(2, weapon).apply { attachments = listOf(SUPPRESSOR) }, real = true)
            assertEquals(listOf(BurstKind.FLASH, BurstKind.MISS), quiet.map { it.kind })
            assertEquals(start, quiet.last().incoming)
            assertEquals(.2, flashWidth(quiet) / flashWidth(standard), .0002)
        }
    }

    @Test fun hotCoreSitsBeyondTheBoreAndCannotCrossANearObstruction() {
        val flash = record(Gun(3, Weapon.AK)).single { it.kind == BurstKind.FLASH }
        val ray = (flash.to - flash.from).unit()
        fun offset(): Double {
            assertEquals(4, mesh.write(listOf(flash), lens, buffer))
            val glow = (vertex(0) + vertex(3)) * .5
            val core = (vertex(12) + vertex(15)) * .5
            assertTrue((glow - start).length < .00003)
            val along = (core - start) dot ray
            assertTrue((core - start - ray * along).length < .00003)
            return along
        }
        val first = offset()
        assertTrue("light centred inside muzzle: $first", first in .025.. .085)
        flash.age = 1
        assertTrue(offset() in .01..first)
        flash.to = start + ray * .015
        assertTrue(offset() in .0001.. .014)
    }

    @Test fun anInterceptImmediatelyInFrontOfTheMuzzleBoundsThePlumeToo() {
        val pool = NightBursts { start }
        guard.pos = Vec2(player.pos.x, player.pos.y - 15.0)
        world.visible += guard.id
        Rules.EMPTY.step(world, Input())
        val intercept = Vec2(player.pos.x, player.pos.y - .040)
        val shot = Event.Shot(player.id, Weapon.AK, player.pos, guard.pos, guard.id)
        world.events += shot
        world.events += Event.Miss(player.id, shot.weapon, guard.id, intercept)
        world.events += Event.Impact(intercept, CoverMaterial.STONE)
        pool.observe(world)
        val light = pool.effects.single { it.kind == BurstKind.FLASH }
        val end = pool.effects.single { it.kind == BurstKind.MISS }.from
        assertEquals(end, light.to)
        assertEquals(4, mesh.write(listOf(light), lens, buffer))
        assertTrue(((vertex(6) + vertex(7)) * .5).z > end.z)
    }
}
