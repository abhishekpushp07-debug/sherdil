package app.sherdil.game.night

import app.sherdil.rules.Status
import app.sherdil.rules.fingerprint
import org.junit.Assert.*
import org.junit.Test
import java.io.DataOutputStream
import java.io.File

/** Drive the actual patrol from the boot position. No teleports or injected damage. */
class NightApproachTest {
    @Test fun theFirstFightReplaysAcrossTwoRefreshRates() {
        val report = File("build/reports/approach.bin")
        requireNotNull(report.parentFile).mkdirs()
        val night = NightSession()
        val twin = NightSession()
        val world = night.world
        val soldier = world.soldier
        val hero = PatrolPose(soldier.id, true)
        val shade = PatrolShadow()
        val camera = ChaseCamera().apply { resize(960, 540) }
        val guards = world.foes.associate { it.id to PatrolPose(it.id, false) }
        val rounds = requireNotNull(soldier.gun).rounds
        var nearest = Double.MAX_VALUE
        var cover = false
        var warned = false
        hero.observe(world)
        night.afterTick = {
            hero.observe(it)
            for (id in it.visible) guards[id]?.observe(it)
            warned = warned || night.warnings.isNotEmpty()
            cover = cover || soldier.shelter != null
        }
        fun time(index: Int, hz: Long) = (1_000_000_000L * index + hz - 1) / hz
        night.frame(0)
        twin.frame(0)
        DataOutputStream(report.outputStream().buffered()).use { out ->
            for (tick in 1..450) {
                if (world.status != Status.PLAYING) break
                val approaching = soldier.pos.y > 116.42
                for (session in listOf(night, twin)) {
                    if (!approaching) session.cover(tick < 182)
                    if (approaching) session.move(.185, 1.0, 0.0) else session.move(0.0, 0.0, 0.0)
                }
                night.frame(time(tick, 30))
                twin.frame(time(tick * 2 - 1, 60))
                twin.frame(time(tick * 2, 60))
                assertEquals(tick.toLong(), world.tick)
                assertEquals(world.tick, twin.world.tick)
                nearest = minOf(nearest, soldier.pos.y)
                if (tick % 30 == 0) assertEquals(world.fingerprint(), twin.world.fingerprint())
                if (tick > 210) continue
                val phase = (tick / 156.0).coerceAtMost(1.0)
                val heading = 335.0 + 26.0 * phase * phase * (3 - 2 * phase)
                camera.turn(heading - camera.yawDegrees, 0.0)
                camera.follow(world)
                val before = world.fingerprint()
                val visible = world.foes.filter { it.id in world.visible && it.hp > 0 }
                out.writeInt(tick)
                for (value in doubleArrayOf(camera.eyeX,camera.eyeY,camera.eyeZ,camera.yawDegrees,
                    Math.toDegrees(kotlin.math.asin(camera.forwardY)),soldier.pos.x,soldier.pos.y)) out.writeFloat(value.toFloat())
                out.writeInt(visible.size + 1)
                out.write(shade.draw(world, hero))
                fun write(actor: PatrolPose, gun: String) {
                    out.writeUTF(gun)
                    val bones = actor.matrices(world)
                    while (bones.hasRemaining()) out.writeFloat(bones.get())
                }
                write(hero, requireNotNull(soldier.gun).weapon.id)
                for (foe in visible) write(guards.getValue(foe.id), foe.kind.weapon.id)
                assertEquals(before, world.fingerprint())
            }
        }
        assertEquals(world.fingerprint(), twin.world.fingerprint())
        val actual = "tick=${world.tick} z=$nearest cover=$cover warning=$warned player=${night.playerShots} guards=${night.enemyShots}"
        println(actual)
        assertTrue(actual, nearest in 116.1..116.5)
        assertTrue(actual, cover)
        assertTrue(actual, night.playerShots > 0)
        assertTrue(actual, requireNotNull(soldier.gun).rounds < rounds)
        assertTrue(actual, warned)
    }

    @Test fun walkingIntoTheYardWithFireHeldLetsGuardsShootAndWoundThePlayer() {
        val night = NightSession()
        val world = night.world
        val startHp = world.soldier.hp
        night.toggleAutoFire()
        night.frame(0)
        var warned = false
        for (tick in 1..1050) {
            if (world.status != Status.PLAYING) break
            // Pass between sandbags. The guards can close while the player holds fire.
            when {
                world.soldier.pos.y > 99.0 -> night.move(-.046, 1.0, 0.0)
                world.soldier.pos.x > 72.0 -> night.move(-1.0, 0.0, 0.0)
                else -> night.move(0.0, 0.0, 0.0)
            }
            night.frame(tick * 33_333_334L)
            warned = warned || night.warnings.isNotEmpty()
        }
        val actual = "tick=${world.tick} pos=${world.soldier.pos} hp=${world.soldier.hp} guards=${night.enemyShots}"
        println(actual)
        assertTrue(actual, world.soldier.pos.y < 100)
        assertEquals(0, night.playerShots)
        assertTrue(actual, warned && night.enemyShots > 0)
        assertTrue(actual, world.soldier.hp < startHp)
    }
}
