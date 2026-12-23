package app.sherdil.actors.walk

import app.sherdil.actors.rig.Bone
import app.sherdil.actors.rig.Side
import app.sherdil.actors.rig.Socket
import app.sherdil.actors.rig.Solved
import app.sherdil.actors.rig.Vec3
import app.sherdil.actors.rig.heel
import app.sherdil.actors.rig.shin
import app.sherdil.actors.rig.solve
import app.sherdil.actors.rig.toeTip
import app.sherdil.rules.*
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The low wall runs east along y = 50, and he stands south of it. */
private fun atWall(kind: CoverKind = CoverKind.SANDBAG_WALL, gap: Double = 0.5, from: Double = 40.0, to: Double = 60.0, foes: List<ScenarioFoe> = emptyList(), x: Double = 50.0) =
    Scenario("wall", Size(100.0, 100.0), Vec2(x, 50.0 + gap), cover = listOf(ScenarioCover(kind, Shape.Box(from, 49.4, to - from, 0.6))), foes = foes).world(seed = 7)

/** One finished tick: what the rules say, and eight figures on the way to it. */
private class Shot(val tick: Int, val soldier: Soldier, val way: List<Solved>, val miss: Double) {
    val end get() = way.last()
    val head get() = end[Bone.HEAD].at.y
    val helmet get() = (end[Bone.HEAD] * Vec3(0.0, 0.195, 0.0)).y
    val hips get() = end[Bone.PELVIS].at.y
}

private fun shoot(world: World, ticks: Int, input: (Int) -> Input): List<Shot> {
    val walker = Walker(world.soldier.id)
    fun shot(tick: Int): Shot {
        walker.observe(world)
        val moments = (1..8).map { walker.sample(it / 8.0) }
        return Shot(tick, world.soldier.copy(), moments.map { solve(it.pose, it.placement) }, moments.maxOf { it.miss })
    }
    return listOf(shot(0)) + (1..ticks).map {
        Rules.BASE.step(world, input(it))
        shot(it)
    }
}

private fun List<Shot>.heads() = joinToString(" ") { "%d:%.2f".format(it.tick, it.head) }

/** The furthest any part of both soles is from where it was at the start, in metres. */
private fun List<Shot>.bootsMoved() = Side.entries.flatMap { listOf(heel(it), toeTip(it)) }.maxOf { part ->
    val start = first().end[part].at
    flatMap { it.way }.maxOf { (it[part].at - start).length }
}

/** The most the hips change their speed from one figure to the next, in metres per second squared. */
private fun List<Shot>.jolt(bone: Bone = Bone.PELVIS) =
    flatMap { it.way }.map { it[bone].at.y }.windowed(3) { (a, b, c) -> abs(a - 2 * b + c) * 240 * 240 }.max()

class CrouchTest {
    @Test
    fun `Crouch · his head sinks below 1,15 m on the tick and his heels stay down`() {
        val shots = shoot(field(), 40) { Input(stance = if (it <= 20) Stance.CROUCH else Stance.STAND) }
        println(shots.heads())
        val down = shots.first { it.soldier.stance == Stance.CROUCH }
        assertEquals(CROUCH_TICKS, down.tick)
        assertTrue(shots[0].head in 1.35..1.6 && down.head < 1.15, shots.heads())
        assertTrue(shots.subList(0, down.tick + 1).zipWithNext().all { (a, b) -> b.head < a.head }, "He does not sink steadily: ${shots.heads()}")
        assertTrue(shots.filter { it.soldier.stance == Stance.CROUCH && it.soldier.change == null }.all { it.head < 1.15 }, shots.heads())
        assertTrue(abs(shots[28].head - shots[0].head) < 0.01, shots.heads())
        assertTrue(shots.bootsMoved() < 0.001, "A boot moved ${shots.bootsMoved()} m")
        assertTrue(shots.maxOf { it.miss } < 0.001)
        println("jolt %.1f head %.1f".format(shots.jolt(), shots.jolt(Bone.HEAD)))
        assertTrue(shots.jolt() < 90, "His hips jolt with ${shots.jolt()} m/s²")
    }

    @Test
    fun `Crouch · his weight rests over his soles`() {
        for ((name, world, input) in listOf(
            Triple("in the open", field(), Input(stance = Stance.CROUCH)),
            Triple("at a low wall", atWall(), Input(aad = true)),
        )) {
            val walker = Walker(world.soldier.id).also { it.observe(world) }
            repeat(30) {
                Rules.BASE.step(world, input)
                walker.observe(world)
            }
            val moment = walker.sample(1.0)
            val figure = solve(moment.pose, moment.placement)
            val ahead = forward(moment.placement.heading)
            fun Vec3.forth() = Vec2(x - world.soldier.pos.x, z - world.soldier.pos.y) dot ahead
            val soles = Side.entries.map { figure[heel(it)].at.forth() to figure[toeTip(it)].at.forth() }
            assertTrue(soles.all { (heel, toe) -> toe > heel }, "$name: his toes do not point ahead: $soles")
            val weight = weight(figure).forth()
            println("$name: weight %.3f, soles %s".format(weight, soles))
            // Two centimetres inside the hindmost and the foremost end of his boots.
            assertTrue(weight in soles.minOf { it.first } + 0.02..soles.maxOf { it.second } - 0.02, "$name: his weight is at $weight and his soles at $soles")
        }
    }

    /** Where his weight acts, from the usual share of each part of a body in the whole. */
    private fun weight(figure: Solved): Vec3 {
        fun between(a: Bone, b: Bone) = (figure[a].at + figure[b].at) * 0.5
        val parts = listOf(
            between(Bone.PELVIS, Bone.CHEST) to 0.50, figure[Bone.HEAD].at to 0.09,
            between(Bone.THIGH_L, Bone.SHIN_L) to 0.10, between(Bone.THIGH_R, Bone.SHIN_R) to 0.10,
            between(Bone.SHIN_L, Bone.FOOT_L) to 0.045, between(Bone.SHIN_R, Bone.FOOT_R) to 0.045,
            figure[Bone.FOOT_L].at to 0.015, figure[Bone.FOOT_R].at to 0.015,
            figure[Bone.FOREARM_L].at to 0.045, figure[Bone.FOREARM_R].at to 0.045,
        )
        return parts.fold(Vec3.ZERO) { sum, (at, share) -> sum + at * share }
    }

    @Test
    fun `Crouch · he goes down in time while he walks any way`() {
        for (degrees in 0 until 360 step 45) {
            val way = forward(Math.toRadians(degrees.toDouble())) * 0.5
            for (start in 20..28) {
                val shots = shoot(field(Vec2(50.0, 50.0)), 60) { Input(mx = way.x, my = way.y, stance = if (it in start..start + 15) Stance.CROUCH else Stance.STAND) }
                for (shot in shots) if (shot.soldier.stance == Stance.CROUCH && shot.soldier.change == null) assertTrue(shot.head < 1.15, "$degrees from $start, tick ${shot.tick}: ${shots.heads()}")
                assertTrue(shots.maxOf { it.miss } < 0.006, "$degrees from $start: a boot missed ${shots.maxOf { it.miss }}")
                assertTrue(shots.last().head > 1.45)
            }
        }
    }

    @Test
    fun `Stance · a change taken back returns to the same height with the same legs`() {
        val rest = shoot(field(), 2) { Input() }.last()
        for (tick in 1 until CROUCH_TICKS) {
            val shots = shoot(field(), 30) { Input(stance = if (it <= tick) Stance.CROUCH else Stance.STAND) }
            val back = shots[tick + minOf(tick + 3, CROUCH_TICKS)]
            assertTrue(abs(back.hips - rest.hips) < 0.004, "After $tick he stands at ${back.hips}, not ${rest.hips}")
            assertTrue(shots.bootsMoved() < 0.001 && shots.maxOf { it.miss } < 0.001, "After $tick")
            for (figure in shots.flatMap { it.way }) for (side in Side.entries) {
                val hip = figure[app.sherdil.actors.rig.thigh(side)].at
                val knee = figure[shin(side)].at
                assertEquals(Bone.SHIN_R.offset.length, (knee - hip).length, 1e-9)
            }
            assertTrue(shots.jolt() < 140, "After $tick his hips jolt with ${shots.jolt()} m/s²")
        }
    }

    @Test
    fun `Cover · at a low wall his head stays below 1 m while he is protected`() {
        for (gap in listOf(0.35, 0.5, 0.79)) {
            val world = atWall(gap = gap)
            val shots = shoot(world, 80) { Input(aad = it <= 20 || it in 41..60) }
            println("$gap ${shots.heads()}")
            for (shot in shots) if (shot.soldier.guard == Guard.DUCKED && shot.tick > DUCK_TICKS) {
                assertTrue(shot.head < 1.0, "Tick ${shot.tick}: ${shots.heads()}")
                if (shot.soldier.shelter!!.ticks == 0) assertTrue(shot.tick < 6 || shot.helmet < 1.005, "The helmet shows at ${shot.helmet} on tick ${shot.tick}")
            }
            assertTrue(shots.count { it.soldier.guard == Guard.DUCKED } > 40)
            val inWall = shots.flatMap { it.way }.maxOf { f -> listOf(Bone.HEAD, Bone.SHIN_R, Bone.SHIN_L, Bone.HAND_R, Bone.HAND_L).maxOf { 50.0 - f[it].at.z } }
            println("$gap deepest joint in the wall %.3f".format(inWall))
        }
    }

    @Test
    fun `Cover · walking along the wall he stays below its edge`() {
        for (mx in listOf(0.5, -0.5, 1.0)) {
            val shots = shoot(atWall(), 90) { Input(mx = if (it in 15..70) mx else 0.0, aad = true) }
            println("$mx ${shots.maxOf { if (it.tick > 5) it.head else 0.0 }} ${shots.last().soldier.pos}")
            for (shot in shots) if (shot.tick > DUCK_TICKS) assertTrue(shot.head < 1.0, "Tick ${shot.tick}: ${shots.heads()}")
            assertTrue(shots.maxOf { it.miss } < 0.006)
        }
    }

    @Test
    fun `Peek · both sides rise and show him on the tick that ends his protection`() {
        val low = atWall()
        val right = atWall(CoverKind.STONE_WALL_HIGH, from = 46.0, to = 50.3, x = 50.0, foes = listOf(ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(50.6, 30.0))))
        val left = atWall(CoverKind.STONE_WALL_HIGH, from = 49.7, to = 54.0, x = 50.0, foes = listOf(ScenarioFoe(9, FoeKind.PEHREDAR, Vec2(49.4, 30.0))))
        for ((name, world, side) in listOf(Triple("low", low, 0), Triple("right", right, 1), Triple("left", left, -1))) {
            val shots = shoot(world, 60) { Input(aad = it <= 20, holdFire = true) }
            val seen = shots.first { it.tick > 20 && it.soldier.guard == Guard.PEEKING }
            val before = shots[seen.tick - 1]
            println("$name ${seen.tick} ${seen.soldier.shelter} ${shots.heads()}")
            assertEquals(20 + PEEK_TICKS, seen.tick, name)
            if (side == 0) assertTrue(before.helmet < 1.005 && seen.helmet > 1.06, "$name: ${before.helmet} ${seen.helmet}") else assertTrue(before.head < 1.0 && seen.head > 1.05, "$name: ${shots.heads()}")
            assertTrue(shots.last().head - shots[20].head > 0.3, name)
            val aside = shots.last().end[Bone.HEAD].at.x - shots[20].end[Bone.HEAD].at.x
            if (side == 0) assertTrue(abs(aside) < 0.05, "$name: $aside") else assertTrue(aside * side > 0.45, "$name: $aside")
            val off = shots.maxByOrNull { it.miss }!!
            // The rules throw him 0.6 m aside in six ticks. Between two ticks of that dart the boot may be a little off.
            assertTrue(off.miss < if (side == 0) 0.006 else 0.008, "$name: a boot misses its place by ${off.miss} m on tick ${off.tick}: ${shots.filter { it.miss > 0.002 }.map { it.tick to it.miss }}")
        }
    }
}
