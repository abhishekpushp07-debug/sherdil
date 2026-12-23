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
import app.sherdil.rules.Civilian
import app.sherdil.rules.Event
import app.sherdil.rules.FireMode
import app.sherdil.rules.Foe
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.SUPPRESSOR
import app.sherdil.rules.Stage
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weapon.*
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.aimChance
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.tan
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RecoilTest {
    private val guns = Weapon.entries.filter { it.calibre != null }

    /** The kick after every tick of a real exchange, and the ticks on which he fired. */
    private class Exchange(
        weapon: Weapon, ticks: Int = 150, rounds: Int = weapon.magazine, distance: Double = 8.0, mode: FireMode? = null,
        input: (Int) -> Input = { Input(mode = mode) }, before: (World) -> Unit = {},
        rules: Rules = Rules.BASE, weather: Weather = Weather.CLEAR,
    ) {
        val shots = mutableListOf<Int>()
        val aims = mutableListOf<Aimed>()
        val kicks: List<Kick>
        val halfway = mutableListOf<Kick>()

        init {
            val world = duel(Options(autoReload = false), weather).also { it.arm(weapon, rounds) }
            world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - distance)
            val recent = Recent(world.soldier.id)
            kicks = List(ticks) { tick ->
                before(world)
                rules.step(world, input(tick))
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

    /** The rounds of one run: every shot that comes within four ticks of the one before it. The pauses are longer. */
    private fun runs(shots: List<Int>) = shots.fold(listOf<List<Int>>()) { runs, shot ->
        if (runs.isNotEmpty() && shot - runs.last().last() <= 4) runs.dropLast(1) + listOf(runs.last() + shot) else runs + listOf(listOf(shot))
    }

    @Test
    fun `Recoil · an automatic gun does not shake in any mode, and climbs when its last round has left`() {
        for (weapon in guns) for (mode in weapon.modes - FireMode.SINGLE) {
            val fight = Exchange(weapon, ticks = 400, mode = mode)
            val rises = rises(weapon, fight)
            for (run in runs(fight.shots)) {
                val said = "$weapon, $mode, rounds on ${run.first()} to ${run.last()}"
                val between = (run.first()..run.last()).maxOf { rises[it] }
                assertTrue(between < 3.0, "$said: the muzzle jumps $between pixels up and down")
                if (weapon in listOf(INSAS, AK, LMG) && run.size > 2) assertTrue(rises[run.last() + 1] >= 4.0, "$said: it climbs only ${rises[run.last() + 1]} pixels")
            }
            assertTrue(runs(fight.shots).any { it.size > 2 }, "$weapon, $mode: ${fight.shots}")
        }
    }

    /** What ends a run in AUTO, each on the tick after a round. That tick shows the whole climb. */
    @Test
    fun `Recoil · the muzzle climbs at once, whatever ends the run`() {
        for (weapon in listOf(SMG, AK, CARBINE, LMG)) for (last in 1..6) {
            val first = Exchange(weapon, mode = FireMode.AUTO).shots
            val stop = first[last]
            val ends = mapOf(
                "he lets go" to Exchange(weapon, input = { Input(mode = FireMode.AUTO, holdFire = it > stop) }),
                "the man falls" to Exchange(weapon, mode = FireMode.AUTO, before = { if (it.tick > stop) it.foes[0].hp = 0.0 }),
                "the man gives up" to Exchange(weapon, mode = FireMode.AUTO, before = { if (it.tick > stop) it.foes[0].surrendered = true }),
                "a civilian steps in" to Exchange(weapon, mode = FireMode.AUTO, before = {
                    if (it.tick > stop && it.civilians.isEmpty()) it.civilians += Civilian(90, it.soldier.pos.copy(y = it.soldier.pos.y - 4))
                }),
                "he reaches for his khukri" to Exchange(weapon, input = { Input(mode = FireMode.AUTO, swap = if (it > stop) Slot.KHUKRI else null) }),
                "another man is next" to Exchange(weapon, mode = FireMode.AUTO, before = {
                    if (it.tick > stop && it.foes.size == 1) {
                        it.foes[0].hp = 0.0
                        it.foes += Foe(91, it.foes[0].kind, it.foes[0].pos, 1e6, Routine.Stand)
                    }
                }),
                "the tapped man is out of sight" to Exchange(weapon, input = { Input(mode = FireMode.AUTO, tap = duel().foes[0].id) }, rules = Rules.BASE.with(Stage.SENSES) { if (it.tick > stop) it.visible.clear() }),
                "the man falls after the aim" to Exchange(weapon, mode = FireMode.AUTO, rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick > stop) it.foes[0].hp = 0.0 }),
                "the man gives up after the aim" to Exchange(weapon, mode = FireMode.AUTO, rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick > stop) it.foes[0].surrendered = true }),
                "the gun is empty" to Exchange(weapon, rounds = last + 1, mode = FireMode.AUTO),
            )
            for ((why, fight) in ends) {
                assertEquals(last + 1, fight.shots.count { it <= stop + 4 }, "$weapon: $why")
                assertTrue(fight.kicks[stop + 1].up >= kick(weapon).up, "$weapon, $why after ${last + 1} rounds: ${fight.kicks[stop + 1]}")
            }
        }
        // Far away the aim is soon too wild for the next round, and he waits until the gun is steady again.
        val far = Exchange(AK, ticks = 300, distance = 45.0, mode = FireMode.AUTO)
        val runs = runs(far.shots)
        assertTrue(runs.size > 3 && runs.any { it.size > 1 }, "${far.shots}")
        for (run in runs) assertTrue(far.kicks[run.last() + 1].up >= kick(AK).up, "The run that ends on ${run.last()} shows ${far.kicks[run.last() + 1]}")
    }

    /** A tapped man stays his target when he walks out of the reach of the sight, which is shorter in the dark. The soldier still sees him there. */
    @Test
    fun `Recoil · the muzzle climbs when the man goes too far for the sight, by day and in the dark`() {
        val tap = { _: Int -> Input(mode = FireMode.AUTO, tap = duel().foes[0].id) }
        for (weather in listOf(Weather.CLEAR, Weather.DUSK, Weather.NIGHT)) {
            val stop = Exchange(LMG, input = tap, weather = weather).shots[2]
            var seen = false
            val fight = Exchange(LMG, input = tap, weather = weather, before = {
                val soldier = it.soldier
                if (it.tick > stop) it.foes[0].pos = soldier.pos.copy(y = soldier.pos.y - LMG.sight.limit * weather.sight - 0.5)
                if (it.tick == stop + 2L) seen = soldier.aim.target in it.visible && aimChance(it, soldier, it.foes[0], LMG, soldier.gun!!.bloom) >= LMG.fireAt
            })
            assertTrue(seen, "$weather: something other than the distance stops him too")
            assertEquals(3, fight.shots.size, "$weather: ${fight.shots}")
            assertTrue(fight.kicks[stop + 1].up >= kick(LMG).up, "$weather: ${fight.kicks[stop + 1]}")
        }
    }

    /** A suppressor takes a tenth of the range, so he stops at another moment than with the same gun without one. */
    @Test
    fun `Recoil · the muzzle climbs after the last round of a suppressed gun too`() {
        var others = 0
        for (metres in 10..40) {
            fun fight(quiet: Boolean) = Exchange(SMG, distance = metres.toDouble(), mode = FireMode.AUTO, before = { if (quiet) it.soldier.gun!!.attachments += SUPPRESSOR })
            val quiet = fight(true)
            if (quiet.shots != fight(false).shots) others++
            for (run in runs(quiet.shots)) if (run.last() < 149) {
                assertTrue(quiet.kicks[run.last() + 1].up >= kick(SMG).up, "At $metres m the run that ends on ${run.last()} shows ${quiet.kicks[run.last() + 1]}")
            }
        }
        assertTrue(others > 5, "The suppressor changes the runs at only $others distances")
    }

    @Test
    fun `Recoil · the next gun knows nothing of the shots of the last one`() {
        for ((weapon, next) in listOf(SHOTGUN to PISTOL, SNIPER to PISTOL, PISTOL to INSAS)) {
            val world = duel(Options(autoReload = false)).also { it.arm(weapon) }
            val other = if (next == PISTOL) Slot.SIDE else Slot.LONG0
            world.soldier[other] = world.newGun(next, 5)
            world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - 8)
            val recent = Recent(world.soldier.id)
            world.stepUntil {
                recent.observe(this)
                recent.sinceShot == 0L
            }
            assertTrue(recent.kick().back > 0)
            Rules.BASE.step(world, Input(drop = true, holdFire = true))
            recent.observe(world)
            assertEquals(next, world.soldier.gun!!.weapon)
            for (fraction in listOf(0.0, 0.5, 1.0)) assertEquals(Kick.NONE, recent.kick(fraction), "$next after $weapon")
            Rules.BASE.step(world, Input(holdFire = true))
            recent.observe(world)
            assertEquals(Kick.NONE, recent.kick(), "$next after $weapon, a tick later")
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

    /** Half of it bends his arms and half his back, so the gun comes nearer to his eye. */
    @Test
    fun `Recoil · the pistol comes back in his hands and not only with his back`() {
        for (crouch in listOf(0.0, 1.0)) for (pitch in listOf(-30.0, 0.0, 30.0)) {
            val kick = kick(PISTOL)
            val ahead = listOf(Kick.NONE, kick).map { hold(PISTOL, stand(crouch), crouch, pitch, AHEAD, kick = it) }.map { held ->
                (held.gun.at - solve(held.pose)[Bone.HEAD] * AIMING_EYE).length
            }
            assertEquals(kick.back / 2, ahead[0] - ahead[1], 0.002, "Crouch $crouch, $pitch up: ${ahead[0]} m from his eye, then ${ahead[1]} m")
        }
    }

    @Test
    fun `Recoil · lying down the whole man slides back with the gun`() {
        val (still, kicked) = listOf(Kick.NONE, kick(SNIPER)).map { prone(SNIPER, lying(), 0.0, kick = it) }
        assertTrue(kicked.palmGap < 0.001)
        assertEquals(kick(SNIPER).back, kicked.gun.at.z - still.gun.at.z, 0.005)
    }
}
