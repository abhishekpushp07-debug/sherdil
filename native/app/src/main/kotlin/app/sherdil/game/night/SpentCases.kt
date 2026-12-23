package app.sherdil.game.night

import app.sherdil.actors.rig.Frame
import app.sherdil.rules.Event
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import kotlin.math.cos
import kotlin.math.sin

/** Case centres at the right receiver recess in grip coordinates, then brass length in metres. */
private enum class Port(val x: Double, val y: Double, val z: Double, val length: Double) {
    INSAS(.030, .084, -.076, .045),
    AK(.031, .091, -.084, .039),
    CARBINE(.028, .085, -.071, .045),
    DMR(.030, .094, -.089, .051),
    LMG(.041, .091, -.109, .051),
    PISTOL(.019, .078, -.048, .019),
    SMG(.030, .088, -.065, .019),
}

private const val DT = 1.0 / TICKS_PER_SECOND
private const val GRAVITY = 9.81

/** Recycled by SpentCases. Once out of the port the shell is independent of both gun and lens. */
internal class Brass {
    var x = .0
    var y = .0
    var z = .0
    var dx = .0
    var dy = .0
    var dz = .0
    var shine = 0
    private var vx = .0
    private var vy = .0
    private var vz = .0
    private var floor = .0
    private var spin = .0
    private var angle = .0
    private var half = .0
    private var bounced = false
    private var life = 0
    private var upX = .0
    private var upY = .0
    private var upZ = .0
    private var aftX = .0
    private var aftY = .0
    private var aftZ = .0

    fun launch(gun: Frame, weapon: Weapon, raised: Double, runX: Double, runZ: Double, seed: Int) {
        val port = when (weapon) {
            Weapon.INSAS -> Port.INSAS
            Weapon.AK -> Port.AK
            Weapon.CARBINE -> Port.CARBINE
            Weapon.DMR -> Port.DMR
            Weapon.LMG -> Port.LMG
            Weapon.PISTOL -> Port.PISTOL
            Weapon.SMG -> Port.SMG
            else -> error("No self-loading port for $weapon")
        }
        // The three columns of the gun rotation. Keep the tumble plane at discharge.
        val q = gun.turn
        val sideX = 1 - 2 * (q.y*q.y + q.z*q.z)
        val sideY = 2 * (q.x*q.y + q.z*q.w)
        val sideZ = 2 * (q.x*q.z - q.y*q.w)
        upX = 2 * (q.x*q.y - q.z*q.w)
        upY = 1 - 2 * (q.x*q.x + q.z*q.z)
        upZ = 2 * (q.y*q.z + q.x*q.w)
        aftX = 2 * (q.x*q.z + q.y*q.w)
        aftY = 2 * (q.y*q.z - q.x*q.w)
        aftZ = 1 - 2 * (q.x*q.x + q.y*q.y)
        x = gun.at.x + sideX * port.x + upX * port.y + aftX * port.z
        y = gun.at.y + sideY * port.x + upY * port.y + aftY * port.z
        z = gun.at.z + sideZ * port.x + upZ * port.y + aftZ * port.z
        val eject = 1.94 + .042 * (seed and 15)
        val lift = 1.21 + .054 * ((seed ushr 4) and 15)
        val back = .38 + .040 * ((seed ushr 8) and 15)
        vx = runX + sideX * eject + upX * lift + aftX * back
        vy = sideY * eject + upY * lift + aftY * back
        vz = runZ + sideZ * eject + upZ * lift + aftZ * back
        floor = raised + .010
        half = port.length * .5
        angle = .0
        spin = 19.0 + ((seed ushr 10) and 15)
        bounced = false
        life = 44
        orient()
    }

    private fun orient() {
        val s = sin(angle)
        val c = cos(angle)
        dx = half * (upX*s + aftX*c)
        dy = half * (upY*s + aftY*c)
        dz = half * (upZ*s + aftZ*c)
        shine = if (s > .55) 0xffe599 else 0xd9a24d
    }

    fun step(): Boolean {
        if (--life <= 0) return false
        val oldGap = y - snowHeight(z) - floor
        x += vx * DT
        z += vz * DT
        y += (vy - .5 * GRAVITY * DT) * DT
        vy -= GRAVITY * DT
        val gap = y - snowHeight(z) - floor
        if (gap < .0) {
            if (bounced || oldGap <= .0) return false
            // Split the tick at the strike. Dampen the horizontal slide and
            // rebound from the local slope without losing the remaining time.
            val left = DT * -gap / (oldGap - gap)
            x -= .67 * vx * left
            z -= .67 * vz * left
            val impact = (oldGap - gap) / DT
            vx *= .33
            vz *= .33
            vy = impact * .24
            y = snowHeight(z) + floor + left * (vy - .5 * GRAVITY * left)
            vy -= GRAVITY * left
            spin *= -.45
            bounced = true
        }
        angle += spin * DT
        orient()
        return true
    }
}

internal class SpentCases {
    private val slots = Array(16) { Brass() }
    var size = 0
        private set
    private var previous: World? = null
    private var completed = -1L

    operator fun get(i: Int) = slots[i]

    fun clear() {
        size = 0
        previous = null
        completed = -1L
    }

    // Preserve chronological order when a case from a low stance lands first.
    private fun retire(index: Int) {
        val spare = slots[index]
        size--
        for (i in index until size) slots[i] = slots[i + 1]
        slots[size] = spare
    }

    fun finishFrame() {
        for (i in size - 1 downTo 0) if (!slots[i].step()) retire(i)
    }

    fun observe(world: World, weaponFrame: (Long) -> Frame?) {
        if (world !== previous || world.tick < completed) clear()
        if (world.tick == completed) return
        var gap = world.tick - completed
        while (size > 0 && gap-- > 0) finishFrame()
        previous = world
        completed = world.tick
        if (completed == 0L) return
        for (i in world.events.indices) {
            val shot = world.events[i] as? Event.Shot ?: continue
            // A bolt or pump ejects on cycling, not on the shot.
            when (shot.weapon) {
                Weapon.SNIPER, Weapon.SHOTGUN, Weapon.UBGL, Weapon.ROCKET, Weapon.KHUKRI -> continue
                else -> Unit
            }
            val man = world.soldier
            val body = if (shot.who == man.id) {
                if (man.gun?.weapon != shot.weapon) continue
                man
            } else {
                val foe = world.foe(shot.who) ?: continue
                if (foe.id !in world.visible || foe.surrendered || foe.kind.weapon != shot.weapon) continue
                foe
            }
            if (body.hp <= .0) continue
            val frame = weaponFrame(shot.who) ?: continue
            if (size == slots.size) retire(0)
            val seed = completed.toInt() * 0x1f123bb5 + i * 173 + shot.who.toInt() * 97
            slots[size++].launch(frame, shot.weapon, body.raised, body.velocity.x, body.velocity.y, seed)
        }
    }
}
