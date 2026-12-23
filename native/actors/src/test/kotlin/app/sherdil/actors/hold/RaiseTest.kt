package app.sherdil.actors.hold

import app.sherdil.actors.hold.tools.AHEAD
import app.sherdil.actors.hold.tools.SHOULDERED
import app.sherdil.actors.hold.tools.stand
import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Pose
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.turnX
import app.sherdil.actors.rig.turnY
import app.sherdil.actors.rig.tools.HELMET
import app.sherdil.actors.walk.Walker
import app.sherdil.rules.Action
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.guard
import app.sherdil.rules.scenarios.range
import app.sherdil.actors.hold.tools.Misses
import app.sherdil.rules.FoeKind
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Stance
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RaiseTest {
    private fun muzzle(weapon: Weapon, raised: Double, dip: Double = 0.0) =
        shoulder(weapon, stand(), 0.0, 0.0, AHEAD, raised, dip).gun * SOCKETS.getValue(weapon).muzzle

    /** The quickest gun goes up in the time it has to settle, and no gun may ever move faster than any does then. */
    private val limit = SHOULDERED.filter { it.rpm > 0 }.maxOf { weapon ->
        val ticks = ceil(weapon.settle / DT).toInt() - 1
        (1..ticks).maxOf { gap(muzzle(weapon, (it - 1.0) / ticks), muzzle(weapon, it.toDouble() / ticks)) }
    }

    @Test
    fun `the gun comes up and goes down without a jump through a whole fight, and is up before the first shot`() {
        assertTrue(limit < 0.20, "$limit m in a tick is a jump by itself")
        for (weapon in SHOULDERED.filter { it.rpm > 0 }) {
            val foes = range().foes.take(2).mapIndexed { i, it -> it.copy(pos = Vec2(28.0 + 4 * i, 98.0)) }
            val world = range().copy(foes = foes, cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(0.0, 5.0, 12.0, 0.6)))).world(seed = 7).also { it.arm(weapon, 3) }
            world.soldier.hp = 1e9
            for (foe in world.foes) foe.hp = 1e9
            val rules = Rules.BASE.with(Stage.AI) { }
            val recent = Recent(world.soldier.id)
            // Behind the hut wall at the far end nobody sees a man.
            val (near, away) = world.foes.map { it.pos } to Vec2(5.0, 2.0)
            var was: Double? = null
            var shots = 0
            var turned = false
            var loaded = false
            var waits = 0
            repeat(900) { tick ->
                // He sees one man and the other by turns, then nobody for so short a time that the gun is halfway down, and at last nobody.
                val seen = when {
                    tick < 400 -> tick / 47 % 2
                    tick % 60 in 0..4 || tick >= 600 -> -1
                    else -> 0
                }
                world.foes.forEachIndexed { i, foe -> foe.pos = if (i == seen) near[i] else away }
                rules.step(world, Input())
                recent.observe(world)
                val at = "$weapon on tick $tick"
                val now = recent.raised()
                val before = was ?: now
                assertEquals(before, recent.raised(0.0), 1e-9, at)
                val way = gap(muzzle(weapon, before, recent.dip(0.0)), muzzle(weapon, now, recent.dip()))
                assertTrue(way <= limit + 1e-9, "$at: the muzzle goes $way m, more than $limit")
                if (recent.sinceShot == 0L) {
                    shots++
                    assertEquals(1.0, before, 1e-9, "$at he fires a gun that was still coming up")
                }
                if (upperPose(world.soldier, recent.sinceShot, recent.sinceHurt) == UpperPose.SHOOTING) assertEquals(1.0, now, 1e-9, at)
                if (world.soldier.action is Action.Reload) {
                    loaded = true
                    assertTrue(now >= before, "$at he lowers the gun to load it")
                }
                turned = turned || seen == 1 && now == 1.0 && world.soldier.aim.settle > 1
                if (now > 0 && now < before) waits++
                was = now
            }
            assertTrue(shots > 2 && loaded && turned && waits > 0, "$weapon: $shots shots, loaded $loaded, turned $turned, $waits ticks down")
            assertEquals(0.0, was!!, "$weapon ends down")
        }
    }

    @Test
    fun `a new target at once after a shot leaves the gun up`() {
        val world = duel().also { it.arm(Weapon.INSAS) }
        val recent = Recent(world.soldier.id)
        world.stepUntil { recent.observe(this); recent.sinceShot == 0L }
        world.soldier.aim.unsettle()
        repeat(5) {
            Rules.BASE.step(world, Input())
            recent.observe(world)
            assertEquals(1.0, recent.raised(), "tick $it")
        }
    }

    /** Hits him every ten ticks. Behind sandbags the gun would come up into the bags. */
    @Test
    fun `a wound does not raise a gun that has nothing to aim at, and does not lower one that is up`() {
        val world = duel().also { it.arm(Weapon.INSAS) }
        world.foes.clear()
        val recent = Recent(world.soldier.id)
        var wounds = 0
        repeat(60) { tick ->
            Rules.BASE.step(world, Input())
            if (tick % 10 == 5) world.events += Event.Hit(8, world.soldier.id, world.soldier.pos, 1.0, Cause.BULLET, Vec2(5.0, 2.0), null, null, false)
            recent.observe(world)
            if (upperPose(world.soldier, recent.sinceShot, recent.sinceHurt) == UpperPose.HURT) wounds++
            assertEquals(0.0, recent.raised(), "tick $tick")
        }
        assertTrue(wounds > 10, "$wounds ticks hurt")

        val up = Raise()
        val soldier = world.soldier
        up.advance(soldier, UpperPose.SHOOTING)
        repeat(8) { up.advance(soldier, UpperPose.HURT) }
        assertEquals(1.0, up.at(1.0))
    }

    /** Legs that look to the left and a little down. */
    private fun glancing(crouch: Double): Pose = stand(crouch).also { it[Bone.NECK] = turnY(20.0) * turnX(-5.0); it[Bone.HEAD] = turnY(15.0) }

    private fun look(pose: Pose) = solve(pose)[Bone.HEAD].turn

    @Test
    fun `with the gun down his head looks where the walk had it, and goes to the sights without a jump`() {
        for (weapon in SHOULDERED) for (crouch in listOf(0.0, 1.0)) {
            val legs = glancing(crouch)
            fun pose(raised: Double) = shoulder(weapon, legs, crouch, 0.0, AHEAD, raised).pose
            val said = "$weapon, crouch $crouch"
            assertTrue(look(legs).degreesTo(look(pose(0.0))) < 0.5, "$said: ${look(legs).degreesTo(look(pose(0.0)))} degrees off the glance")
            assertTrue(look(pose(0.0)).degreesTo(look(pose(0.001))) < 0.1, "$said: he jerks as the gun starts")
            // The solver is left out at 0, so nothing of it may show just above.
            for (bone in listOf(Bone.NECK, Bone.HEAD)) assertTrue(pose(0.0)[bone].degreesTo(pose(0.001)[bone]) < 0.1, "$said: $bone jumps")
            for (step in 1..20) {
                val turned = look(pose((step - 1) / 20.0)).degreesTo(look(pose(step / 20.0)))
                assertTrue(turned < 12, "$said: his head turns $turned degrees on step $step")
            }
        }
    }

    private fun nose(pose: Pose) = look(pose) * Vec3.FORWARD

    /** The helmet moves with the bone of his head. */
    private val helmet = HELMET.places.toList().chunked(3).map { (x, y, z) -> Vec3(x.toDouble(), y.toDouble(), z.toDouble()) - Bone.HEAD.rest }

    private fun top(pose: Pose) = solve(pose)[Bone.HEAD].let { head -> helmet.maxOf { (head * it).y } }

    /** The rules bring him down behind sandbags, and the walk poses him there. */
    private fun ducked(): Pose {
        val world = Scenario("wall", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(47.0, 49.4, 6.0, 0.6)))).world(7)
        val walker = Walker(world.soldier.id).also { it.observe(world) }
        repeat(60) {
            Rules.BASE.step(world, Input(aad = true))
            walker.observe(world)
        }
        assertEquals(Guard.DUCKED, world.soldier.guard)
        return walker.sample(1.0).pose
    }

    @Test
    fun `behind sandbags no gun lifts his helmet, at rest or while he loads it`() {
        val legs = ducked()
        val before = top(legs)
        for (weapon in Weapon.entries) for (raised in listOf(0.0, 0.5, 1.0)) for (dip in listOf(0.0, 0.5, 1.0)) {
            val hold = hold(weapon, legs, 1.0, 0.0, -legs.hips, raised, dip, front = Front(ducked = 1.0))
            val higher = top(hold.pose) - before
            assertTrue(higher < 0.01, "$weapon, raised $raised, dip $dip: the helmet is $higher m higher")
            val aside = abs(Math.toDegrees(atan2(nose(hold.pose).x, -nose(hold.pose).z)))
            assertTrue(aside < 1.0, "$weapon, raised $raised, dip $dip: he looks $aside degrees aside")
            assertTrue(hold.palmGap < 0.001, "$weapon, raised $raised, dip $dip: a palm is ${hold.palmGap} m off")
        }
    }

    @Test
    fun `a man who crouches keeps both hands on a low gun when his hips face elsewhere`() {
        val world = duel().also { it.foes.clear() }
        val walker = Walker(world.soldier.id).also { it.observe(world) }
        repeat(30) {
            Rules.BASE.step(world, Input(stance = if (it == 0) Stance.CROUCH else null))
            walker.observe(world)
            // On the way down too.
            val legs = walker.sample(1.0).pose
            for (weapon in SHOULDERED) for (raised in listOf(0.0, 0.1, 0.4)) {
                val range = AIM_RANGES.getValue(weapon)
                for (bearing in listOf(range.least, -70.0, -60.0, -50.0, 0.0, range.most)) {
                    val gap = shoulder(weapon, legs, 1.0, 0.0, bearing, raised).palmGap
                    assertTrue(gap < 0.001, "$weapon on tick $it, raised $raised, $bearing from his hips: a palm is $gap m off")
                }
            }
        }
    }

    /** Every shot of a fight on the legs of the real walk. His bow and his lean round an edge now reach the aim. */
    @Test
    fun `on the legs of the walk he fires with both palms on the gun and his eye on the sights`() {
        val foe = Vec2(50.6, 36.0)
        // M09 turns the hips toward the aim next, so [most] may only become less.
        fun fight(name: String, cover: ScenarioCover?, most: Int = 0, input: (Int) -> Input) {
            var aimed = 0
            var aside = 0
            for (weapon in SHOULDERED.filter { it.rpm > 0 }) {
                val world = Scenario("fight", Size(100.0, 100.0), Vec2(50.0, 50.5), cover = listOfNotNull(cover), foes = listOf(ScenarioFoe(9, FoeKind.PEHREDAR, foe))).world(7).also { it.arm(weapon) }
                world.soldier.hp = 1e9
                world.foes[0].hp = 1e9
                val rules = Rules.BASE.with(Stage.AI) { }
                val walker = Walker(world.soldier.id).also { it.observe(world) }
                val recent = Recent(world.soldier.id)
                for (tick in 1..150) {
                    rules.step(world, input(tick))
                    world.foes[0].pos = foe
                    walker.observe(world)
                    recent.observe(world)
                    if (recent.sinceShot != 0L) continue
                    val (pose, placement) = walker.sample(1.0).let { it.pose to it.placement }
                    val aim = recent.aim()!!
                    val bearing = Math.IEEEremainder(aim.heading - Math.toDegrees(placement.heading) - pose.hips, 360.0)
                    val hold = hold(weapon, pose, if (world.soldier.stance == Stance.STAND) 0.0 else 1.0, aim.pitch, bearing, recent.raised(), recent.dip(), recent.kick(), recent.front(world, placement))
                    val missed = Misses(weapon, hold)
                    val at = "$name, $weapon on tick $tick, $bearing from his hips"
                    // Past this range the legs have to turn first.
                    if (bearing !in AIM_RANGES.getValue(weapon)) {
                        aside++
                        continue
                    }
                    assertTrue(hold.palmGap < 0.001, "$at: a palm is ${hold.palmGap} m off")
                    assertTrue(missed.eyeMm < 1.0, "$at: his eye is ${missed.eyeMm} mm off the sights")
                    assertTrue(missed.faceAside < 33, "$at: his face is ${missed.faceAside} degrees aside")
                    aimed++
                }
            }
            assertTrue(aimed > 50, "$name: only $aimed shots")
            assertTrue(aside <= most, "$name: $aside shots with his hips too far aside, and $aimed good ones")
        }
        fight("standing", null) { Input() }
        fight("crouched walk", null, most = 40) { Input(stance = if (it == 1) Stance.CROUCH else null, mx = if (it % 60 < 30) 0.4 else -0.4) }
        fight("over sandbags", ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(40.0, 49.4, 20.0, 0.6))) { Input(aad = it <= 12) }
        fight("round an edge", ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(46.0, 49.4, 4.3, 0.6))) { Input(aad = it <= 12) }
    }
}
