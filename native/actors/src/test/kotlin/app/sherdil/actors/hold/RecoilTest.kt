package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.lying
import app.sherdil.actors.hold.tools.playerEye
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.tools.Camera
import app.sherdil.actors.rig.turnX
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.*
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecoilTest {
    private val guns = Weapon.entries.filter { it.calibre != null }

    /** The kick after every tick of a real exchange, and the ticks on which he fired. */
    private class Exchange(weapon: Weapon, ticks: Int = 150, rounds: Int = weapon.magazine, distance: Double = 8.0) {
        val shots = mutableListOf<Int>()
        val aims = mutableListOf<Aimed>()
        val kicks: List<Kick>
        val halfway = mutableListOf<Kick>()

        init {
            val world = duel(Options(autoReload = false)).also { it.arm(weapon, rounds) }
            world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - distance)
            val recent = Recent(world.soldier.id)
            kicks = List(ticks) { tick ->
                Rules.BASE.step(world, Input())
                recent.observe(world)
                if (world.events.any { it is Event.Shot && it.who == world.soldier.id }) shots += tick
                aims += recent.aim()!!
                halfway += recent.kick(0.5)
                recent.kick()
            }
        }
    }

    @Test
    fun `Recoil · the gun goes back on the tick of every shot, and its muzzle rises on the next`() {
        for (weapon in guns.filter { it.rpm > 0 }) {
            val fight = Exchange(weapon, distance = if (weapon == ROCKET) 25.0 else 8.0)
            assertTrue(fight.shots.isNotEmpty(), "$weapon never fired")
            for (shot in fight.shots) {
                assertEquals(0.0, fight.kicks[shot].up, "$weapon on tick $shot")
                val before = fight.kicks[shot - 1].back
                assertTrue(fight.kicks[shot].back > before + 0.0005, "$weapon does not push on the shot on $shot")
                assertTrue(fight.halfway[shot].back > before, "$weapon: nothing shows between two ticks")
                assertTrue(shot + 1 in fight.shots || fight.kicks[shot + 1].up > 0.3, "$weapon stays level after the shot on $shot")
            }
        }
    }

    @Test
    fun `Recoil · a burst adds up, and he is steady again within a second`() {
        for (weapon in listOf(SMG, INSAS, AK, LMG)) {
            val fight = Exchange(weapon, ticks = 200, rounds = weapon.burstRounds)
            assertEquals(weapon.burstRounds, fight.shots.size)
            assertTrue(fight.shots.zipWithNext().all { (a, b) -> b - a in 1..4 }, "$weapon: ${fight.shots}")
            val first = fight.kicks[fight.shots.first()].back
            val peak = fight.kicks.maxOf { it.back }
            assertTrue(peak > first * 1.4, "$weapon: $first m after one shot and only $peak m after ${weapon.burstRounds}")
            assertTrue(peak < 0.05, "$weapon goes $peak m back")
            val after = fight.kicks[fight.shots.last() + 30]
            assertTrue(after.back < 0.0002 && after.up < 0.01, "$weapon still shows $after a second later")
        }
    }

    /** How far the muzzle is above its line after every tick, in the player's camera of N029.01 on a phone 720 pixels high. */
    private fun rises(weapon: Weapon, fight: Exchange): List<Double> {
        val eye = playerEye(0.0)
        val camera = Camera(eye, eye + turnX(-180.0 / 19) * Vec3.FORWARD * 10.0, height = 20 * tan(Math.toRadians(23.0)))
        fun muzzle(kick: Kick) = camera.pixel(hold(weapon, stand(), 0.0, 0.0, AHEAD, kick = kick).gun * SOCKETS.getValue(weapon).muzzle, 1280, 720).second
        return fight.kicks.map { muzzle(Kick.NONE) - muzzle(it) }
    }

    @Test
    fun `Recoil · the player sees the muzzle climb after every burst, and it does not shake meanwhile`() {
        val heavy = listOf(SHOTGUN, SNIPER).minOf { rises(it, Exchange(it, ticks = 80, rounds = 1)).max() }
        for (weapon in listOf(INSAS, AK, LMG)) {
            val fight = Exchange(weapon, ticks = 80, rounds = weapon.burstRounds)
            val rises = rises(weapon, fight)
            assertTrue(rises.max() >= 4.0, "$weapon rises only ${rises.max()} pixels")
            assertTrue(heavy > 1.5 * rises.max(), "$weapon rises ${rises.max()} pixels and a heavy round only $heavy")
            // Every round brings it back on the line, so what shows between two rounds is there and gone in a tenth of a second.
            val between = rises.take(fight.shots.last() + 1).max()
            assertTrue(between < 3.0, "$weapon jumps $between pixels up and down in a burst")
        }
    }

    @Test
    fun `Recoil · every gun kicks in its own way`() {
        val back = guns.associateWith { kick(it).back }
        val order = listOf(SMG, LMG, INSAS, AK, SHOTGUN)
        for ((light, hard) in order.zipWithNext()) assertTrue(back.getValue(hard) > back.getValue(light) * 1.2, "$hard ${back[hard]} against $light ${back[light]}")
        assertTrue(back.getValue(SNIPER) > 2 * back.getValue(AK))
        assertTrue(guns.all { it == PISTOL || kick(PISTOL).up > 1.5 * kick(it).up }, "The pistol snaps up the most")
    }

    @Test
    fun `Recoil · the gun goes back with his shoulder and head, and both hands stay on it`() {
        for (weapon in guns) for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-30.0, 0.0, 30.0)) for (times in listOf(0.5, 1.0, 2.0)) {
            val kick = kick(weapon).let { Kick(it.back * times, it.up * times) }
            val (still, kicked) = listOf(Kick.NONE, kick).map { hold(weapon, stand(crouch), crouch, pitch, AHEAD, kick = it) }
            val said = "$weapon, crouch $crouch, $pitch up, $kick"
            assertTrue(kicked.palmGap < 0.001, "$said: right ${kicked.right}, left ${kicked.left}")
            assertTrue(max(kicked.right.degrees - still.right.degrees, kicked.left.degrees - still.left.degrees) < 12, "$said: right ${kicked.right}, left ${kicked.left}")
            val ahead = still.gun.turn * Vec3.FORWARD
            assertEquals(kick.up, kicked.gun.turn.degreesTo(still.gun.turn), 0.01, said)
            fun back(point: (Hold) -> Vec3) = (point(still) - point(kicked)) dot ahead
            // The end that turns least: the butt in the shoulder, or the grip in the fist.
            val pressed = SOCKETS.getValue(weapon).butt ?: Vec3.ZERO
            val gun = back { it.gun * pressed }
            assertTrue(abs(gun - kick.back) < 0.003 + kick.back * 0.25, "$said: the gun goes $gun m back")
            val shoulder = back { solve(it.pose)[Bone.CHEST] * BUTT_REST }
            val head = back { solve(it.pose)[Bone.HEAD].at }
            val share = if (weapon == PISTOL) 0.25 else 0.4
            assertTrue(shoulder > share * kick.back && head > share * kick.back, "$said: shoulder $shoulder m, head $head m")
        }
    }

    @Test
    fun `Recoil · lying down the whole man slides back with the gun`() {
        val (still, kicked) = listOf(Kick.NONE, kick(SNIPER)).map { prone(SNIPER, lying(), 0.0, kick = it) }
        assertTrue(kicked.palmGap < 0.001)
        assertEquals(kick(SNIPER).back, kicked.gun.at.z - still.gun.at.z, 0.005)
    }
}
