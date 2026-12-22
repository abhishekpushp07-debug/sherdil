package app.sherdil.rules

import kotlin.math.floor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TargetTest {
    /** A soldier with foes 1, 2 and so on this many metres north of him, side by side so that nobody hides another. */
    private fun world(vararg metres: Double) = Scenario(
        "targets", Size(60.0, 120.0), soldier = Vec2(30.0, 110.0),
        foes = metres.mapIndexed { index, away -> ScenarioFoe(1L + index, FoeKind.BANDOOKCHI, Vec2(30.0, 110.0 - away)) },
    ).world(seed = 7).apply { foes.forEach { it.hp = 1e9 } }

    private fun World.step(input: Input = Input(holdFire = true)): Long? {
        Rules.BASE.step(this, input)
        return soldier.aim.target
    }

    @Test
    fun `Aim · threat rule picks the target`() {
        val world = world(15.0, 60.0, 30.0)
        val (near, far, middle) = world.foes
        assertEquals(near.id, world.step(), "The nearest when nobody aims")
        far.aiming = true
        assertEquals(far.id, world.step(), "A man who aims comes first, however far")
        middle.aiming = true
        assertEquals(far.id, world.step(), "He keeps the one he has while that one aims")
        far.aiming = false
        assertEquals(middle.id, world.step(), "Another aims and his own does not")
        middle.aiming = false
        assertEquals(middle.id, world.step(), "Then he keeps this one, although another is nearer")

        fun first(vararg metres: Double, change: (List<Foe>) -> Unit = {}) = world(*metres).also { change(it.foes) }.step()
        val peek: (List<Foe>) -> Unit = { it[0].posture = Posture.PEEK }
        assertEquals(2, first(15.0, 19.99, change = peek), "In one band the more exposed man comes first")
        assertEquals(1, first(15.0, 20.0, change = peek), "20 m starts the next band")
        assertEquals(1, first(19.99, 15.0), "Equal in one band, so the lower id")
        assertEquals(1, first(80.0), "An iron sight reaches 80 m")
        assertEquals(null, first(80.01), "and not a step further")
    }

    @Test
    fun `Aim · nobody dead, surrendered or civilian is ever his target`() {
        for (tap in listOf(null, 1L)) {
            for (spare in listOf<(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true })) {
                val world = world(10.0, 40.0)
                spare(world.foes[0])
                world.foes[0].aiming = true
                assertEquals(2, world.step(Input(tap = tap, holdFire = true)))
            }
            val civilian = world(40.0, 41.0).also { it.civilians += Civilian(90, Vec2(30.0, 105.0)) }
            assertEquals(1, civilian.step(Input(tap = 90, holdFire = true)))
        }
    }

    @Test
    fun `Aim · after a new magazine or a sprint he takes the best threat again`() {
        val busy = listOf(Input(reload = true, holdFire = true), Input(mx = 1.0, sprint = true, holdFire = true))
        for (input in busy) {
            val world = world(15.0, 40.0)
            world.soldier.gun?.rounds = 5
            world.foes[1].aiming = true
            assertEquals(2, world.step())
            world.foes[1].aiming = false
            assertEquals(2, world.step(), "He keeps the far man while nothing interrupts him")
            world.step(input)
            assertEquals(null, world.step(input), "$input")
            repeat(reloadTicks(Weapon.INSAS)) { world.step() }
            assertEquals(1, world.step(), "The nearest man again after $input")
        }
    }

    /** The rule of docs/v2/ACCURACY.md written as one sort, with sight checked for everyone. */
    private fun World.ranked(): List<Pair<Foe, List<Double>>> {
        val gun = checkNotNull(soldier.gun)
        return foes.filter {
            it.hostile && it.id in visible && distance(soldier.pos, it.pos) <= gun.weapon.sight.limit && hitChance(this, soldier, it, gun.weapon, gun.bloom) > 0.0
        }.map {
            it to listOf(
                if (it.aiming) 0.0 else 1.0, if (it.id == soldier.aim.target) 0.0 else 1.0, floor(distance(soldier.pos, it.pos) / 5),
                -targetFactor(this, soldier, it), it.id.toDouble(),
            )
        }.sortedWith { (_, a), (_, b) -> a.zip(b).map { (x, y) -> x.compareTo(y) }.firstOrNull { it != 0 } ?: 0 }
    }

    @Test
    fun `Aim · looking only at likely men gives the same target as looking at all`() {
        val rng = Rng(5)
        val decided = IntArray(5)
        var unseen = 0
        repeat(20_000) { index ->
            fun place() = Vec2(rng.between(1.0, 59.0), rng.between(20.0, 119.0))
            val soldier = Soldier(0, Vec2(30.0, 110.0), 100.0).apply {
                this[Slot.LONG0] = Gun(100, rng.pick(listOf(Weapon.INSAS, Weapon.SHOTGUN, Weapon.DMR)))
                stance = rng.pick(Stance.entries)
                gait = rng.pick(Gait.entries)
            }
            val foes = List(6) {
                val at = if (rng.next() < 0.5) place() else Vec2(30.0, 110.0 - rng.pick(listOf(5.0, 12.0, 14.99, 15.0, 20.0, 80.0)))
                Foe(1L + it, FoeKind.BANDOOKCHI, at, if (rng.next() < 0.1) 0.0 else 100.0, Routine.Stand).apply {
                    posture = rng.pick(Posture.entries)
                    stance = rng.pick(Stance.entries)
                    heading = rng.between(-3.0, 3.0)
                    aiming = rng.next() < 0.2
                    surrendered = rng.next() < 0.1
                    if (rng.next() < 0.5) velocity = Vec2(rng.between(-3.0, 3.0), rng.between(-3.0, 3.0))
                }
            }
            val cover = List(4) {
                val at = place()
                Cover(20L + it, rng.pick(CoverKind.entries), Shape.Box(at.x, at.y, rng.between(0.3, 8.0), 0.6), hp = 0.0)
            }
            val hill = if (index % 2 == 0) emptyList() else listOf(Zone(Shape.Circle(30.0, 110.0, 4.0), Surface.GROUND, ground = 3.0))
            val world = World(1, Size(60.0, 120.0), soldier, nextId = 200, foes = foes, cover = cover, zones = hill)
            lookAround(world)
            // Foes act after he looked around, so some men on his list have stepped out of sight by now.
            for (foe in foes) if (rng.next() < 0.2) foe.pos = place()
            for (last in world.visible.lastIndex downTo 1) world.visible.add(world.visible.removeAt(rng.below(last + 1)))
            soldier.aim.target = rng.pick(listOf(null, 1L, 4L))

            val ranked = world.ranked()
            assertEquals(ranked.firstOrNull()?.first?.id, bestTarget(world), "World $index")
            if (ranked.size > 1) decided[ranked[0].second.zip(ranked[1].second).indexOfFirst { (a, b) -> a != b }]++
            if (world.visible.any { id -> !lineOfSight(world, soldier.pos, soldier.eyes, foes[id.toInt() - 1].pos, foes[id.toInt() - 1].eyes) }) unseen++
        }
        println("Decided by aiming, current, band, exposure and id: ${decided.toList()}. Worlds with a man who stepped out of sight: $unseen")
        assertTrue(decided.all { it > 100 } && unseen > 1000, "${decided.toList()} $unseen")
    }
}
