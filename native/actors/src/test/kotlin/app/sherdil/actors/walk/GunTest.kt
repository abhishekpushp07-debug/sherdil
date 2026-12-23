package app.sherdil.actors.walk

import app.sherdil.actors.hold.AIM_RANGES
import app.sherdil.actors.hold.Recent
import app.sherdil.actors.hold.arm
import app.sherdil.actors.hold.hold
import app.sherdil.actors.hold.hips
import app.sherdil.actors.rig.Side
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.forward
import app.sherdil.rules.plus
import app.sherdil.rules.times
import kotlin.test.Test
import kotlin.test.assertTrue

/** He aims with a gun in his hands while his legs go any way: the hips stay where both arms reach it. */
class GunTest {
    private val guns = Weapon.entries.filter { it != Weapon.KHUKRI }
    private fun way(degrees: Int) = forward(Math.toRadians(degrees.toDouble()))

    /** What one tick shows: how far the gun is out of reach of the hips in degrees, how far a palm is off the gun in metres, and whether he fired. */
    private class Shown(val tick: Int, val aims: Boolean, val fired: Boolean, val outside: Double, val palms: Double, val figure: Figure)

    private fun play(world: World, weapon: Weapon, ticks: Int, before: (Int) -> Unit = {}, knows: Boolean = true, input: (Int) -> Input): List<Shown> {
        world.arm(weapon)
        val recent = Recent(world.soldier.id)
        val walker = Walker(world.soldier.id, 7)
        recent.observe(world)
        walker.observe(world, recent.takeIf { knows })
        return (1..ticks).flatMap { tick ->
            before(tick)
            val aimed = world.soldier.aim.settledOn != null
            world.soldier.gun!!.rounds = weapon.magazine
            Rules.BASE.step(world, input(tick))
            recent.observe(world)
            walker.observe(world, recent.takeIf { knows })
            val soldier = world.soldier
            listOf(0.0, 0.5, 1.0).drop(if (tick == 1) 2 else 0).map { part ->
                val moment = walker.sample(part)
                val aim = recent.aim(part)!!
                val bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(moment.placement.heading) - moment.pose.hips, 360.0)
                val range = AIM_RANGES.getValue(weapon)
                val held = hold(weapon, moment.pose, if (soldier.stance == Stance.STAND) 0.0 else 1.0, aim.pitch, bearing, 1.0)
                Shown(tick, soldier.aim.settledOn != null && (aimed || part == 1.0), world.events.any { it is Event.Shot && it.who == soldier.id }, maxOf(range.least - bearing, bearing - range.most), held.palmGap, figure(Moment(held.pose, moment.placement, moment.loaded(Side.LEFT), moment.loaded(Side.RIGHT))))
            }
        }
    }

    /** One foe so far away that he hardly changes his bearing. */
    private fun duel(at: Vec2 = Vec2(50.0, 38.0)) = field(Vec2(50.0, 50.0), listOf(ScenarioFoe(5, FoeKind.PEHREDAR, at))).also { it.foes[0].hp = 1e9 }

    private fun check(cases: List<Pair<String, List<Shown>>>) {
        val worst = cases.mapNotNull { (name, shown) -> shown.filter { it.aims }.maxByOrNull { it.outside }?.let { name to it } }.filter { it.second.outside > 0 }.sortedByDescending { it.second.outside }
        assertTrue(cases.any { (_, shown) -> shown.any { it.fired } }, "Nobody fires")
        assertTrue(worst.isEmpty(), "${worst.size} of ${cases.size}: " + worst.take(5).joinToString { (name, it) -> "$name: %.1f degrees outside and a palm %.0f mm off at tick ${it.tick}".format(it.outside, it.palms * 1000) })
    }

    @Test fun `both arms reach the gun on every tick, whichever way he goes and with every gun`() =
        check(guns.flatMap { gun -> listOf(Gait.WALK, Gait.RUN).flatMap { gait -> (0 until 360 step 15).map { degrees ->
            "$gun $gait to $degrees" to play(duel(), gun, 60) { stick(gait, way(degrees)).copy(tap = if (it == 25) 5L else null, holdFire = it < 25) }
        } } })

    @Test fun `while he aims his boots carry him as well as without a gun`() {
        for (degrees in 0 until 360 step 15) {
            val figures = play(duel(), Weapon.INSAS, 75) { stick(Gait.WALK, way(degrees)).copy(holdFire = true) }.filterIndexed { i, _ -> i > 0 && (i - 1) % 3 != 0 }.drop(28).map { it.figure }
            val measure = Measure(figures, DT / 2)
            // On the same film without a gun he is in the air for 125 ms, to 90 and to 270.
            measure.flight().let { assertTrue(it.value < 125, "to $degrees: $it") }
            measure.slide().let { assertTrue(it.value < 3, "to $degrees: $it") }
            measure.kneeOffToes().let { assertTrue(it.value < 30, "to $degrees: $it") }
        }
    }

    @Test fun `every shot of a steady walk leaves a gun that both hands hold`() {
        for (gun in listOf(Weapon.INSAS, Weapon.SHOTGUN)) for (stance in listOf(Stance.STAND, Stance.CROUCH)) for (knows in listOf(false, true)) {
            val shots = (0 until 360 step 45).flatMap { degrees ->
                play(duel(), gun, 120, knows = knows) { stick(Gait.WALK, way(degrees)).copy(stance = stance) }.chunked(3).map { it.last() }.filter { it.fired && it.tick > 40 }.map { degrees to it }
            }
            val outside = shots.count { it.second.outside > 0 }
            val off = shots.count { it.second.palms > 0.010 }
            val worst = shots.maxBy { it.second.palms }
            println("$gun $stance ${if (knows) "with his gun" else "without"}: ${shots.size} shots, $outside outside, $off with a palm off, worst %.0f mm to ${worst.first}".format(worst.second.palms * 1000))
            if (knows) assertTrue(shots.size > 8 && outside + off == 0, "$gun $stance: $outside of ${shots.size} outside, $off with a palm off")
        }
    }

    @Test fun `both arms reach the gun while the target passes close by`() =
        check(listOf(Weapon.INSAS, Weapon.PISTOL, Weapon.LMG).flatMap { gun -> listOf(Gait.WALK, Gait.RUN).flatMap { gait -> (0 until 360 step 15).flatMap { degrees -> listOf(-90, 90).map { side ->
            "$gun $gait to $degrees, he passes at $side" to play(duel(Vec2(50.0, 50.0) + way(degrees) * 4.0 + way(degrees + side) * 1.5), gun, 80) { stick(gait, way(degrees)) }.filter { it.tick > 20 }
        } } } })

    /**
     * Somebody stands up elsewhere. For so many ticks after that the gun may be out of reach. The drawn gun turns by up to 56 degrees
     * in a tick and hips over stepping feet by about 10, crouched by 4. The limits are the measured level, so that it gets no worse.
     */
    private fun recovers(gait: Gait, stance: Stance, most: Int) {
        val late = listOf(Weapon.INSAS, Weapon.PISTOL, Weapon.LMG).flatMap { gun -> (0 until (if (gait == Gait.STILL) 1 else 360) step 45).flatMap { degrees -> listOf(90, 135, 180, -90, -135).map { to ->
            val world = duel()
            val shown = play(world, gun, 100, before = {
                if (it == 40) world.foes[0].hp = 0.0
                if (it == 41) world.foes[0].also { foe -> foe.hp = 1e9; foe.pos = world.soldier.pos + way(to) * 12.0 }
            }) { stick(gait, way(degrees)).copy(stance = stance) }
            "$gun to $degrees, the next one at $to" to shown.filter { it.outside > 0 && it.tick > 40 }.maxOfOrNull { it.tick - 40 }
        } } }.filter { it.second != null }.sortedByDescending { it.second }
        println("$gait $stance: ${late.take(6)}")
        assertTrue(late.all { it.second!! <= most }, "$gait $stance: ${late.take(4)}")
    }

    /** The new target stands up while he walks. For each limit, that is a level measured here and not one that anyone set, except 600 m/s² and the crouched hips. */
    private fun keepsHisFeet(stance: Stance, air: Double, hips: Double) {
        val takes = listOf(Weapon.INSAS, Weapon.PISTOL).flatMap { gun -> (0 until 360 step 45).flatMap { degrees -> listOf(90, 170, -90, -170).map { to ->
            val world = duel()
            val shown = play(world, gun, 85, before = {
                if (it == 40) world.foes[0].hp = 0.0
                if (it == 41) world.foes[0].also { foe -> foe.hp = 1e9; foe.pos = world.soldier.pos + way(to) * 12.0 }
            }) { stick(Gait.WALK, way(degrees)).copy(stance = stance, holdFire = true) }
            "$gun to $degrees, the next one at $to" to Measure(shown.filterIndexed { i, _ -> i > 0 && (i - 1) % 3 != 0 }.drop(28).map { it.figure }, DT / 2)
        } } }
        fun hold(limit: Double, what: String, of: (Measure) -> Worst) {
            val broken = takes.map { it.first to of(it.second) }.filter { it.second.value > limit }.sortedByDescending { it.second.value }
            assertTrue(broken.isEmpty(), "$what: ${broken.size} of ${takes.size} pass $limit: ${broken.take(3)}")
        }
        hold(air, "ms in the air") { it.flight() }
        hold(hips, "mm of the hips in a sixtieth of a second") { it.pelvisStep() }
        hold(600.0, "m/s² of a boot") { it.acceleration(true, BOOTS) }
    }

    @Test fun `a new target does not lift a walking man off the ground`() = keepsHisFeet(Stance.STAND, 120.0, 18.5)
    @Test fun `a new target does not lift a crouched man off the ground`() = keepsHisFeet(Stance.CROUCH, 184.0, 15.0)

    @Test fun `sheet of a soldier who aims north and walks left, right and back`() {
        for ((name, degrees) in listOf("left" to 270, "right" to 90, "back" to 180))
            sheet("gun-$name", play(duel(), Weapon.INSAS, 60) { stick(Gait.WALK, way(degrees)) }.chunked(3).drop(39).take(12).map { "${it.last().tick}" to it.last().figure }, View.entries)
    }

    @Test fun `a quarter turn or an about turn on the spot brings the gun back into reach`() = recovers(Gait.STILL, Stance.STAND, 14)
    @Test fun `crouched he turns on the spot more slowly, but arrives`() = recovers(Gait.STILL, Stance.CROUCH, 31)
    @Test fun `walking he brings his hips round to a new target`() = recovers(Gait.WALK, Stance.STAND, 22)
    @Test fun `crouched and walking he brings his hips round to a new target`() = recovers(Gait.WALK, Stance.CROUCH, 51)
}
