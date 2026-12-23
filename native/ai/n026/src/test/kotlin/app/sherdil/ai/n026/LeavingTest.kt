package app.sherdil.ai.n026

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hostile
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** The aim leaves out whoever is leaving, so his flag has to be right in every tick. */
class LeavingTest {
    private val rules = Rules.BASE.withMorale()
    private fun World.tick(count: Int = 1) = repeat(count) { rules.step(this, Input()) }
    private fun World.saved() = Records(
        rules = 1, { Place(Scenario("field", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0))) },
        listOf(SensesCodec, MindsCodec, FightingCodec, PressureCodec, SquadsCodec, MoraleCodec),
    ).saveAndOpen(this)

    /** A squad of men who know of nobody. No save takes the long life that the field gives the soldier. */
    private fun calm(exits: List<Vec2>, vararg places: Vec2): Pair<World, List<Long>> {
        val world = field(*exits.toTypedArray()).also { it.soldier.hp = Player.HP }
        val men = world.bringIn(*places.map { FoeKind.BANDOOKCHI to it }.toTypedArray())
        world.tick()
        return world to men
    }

    private fun World.loseHeart() {
        Morale.of(this)[1]!!.morale = 10.0
        tick()
    }

    @Test
    fun `Morale · whoever runs for a way out says so, and nobody else`() {
        val (world, men) = calm(listOf(Vec2(50.0, 2.0)), Vec2(48.0, 12.0), Vec2(52.0, 12.0))
        val (weaker, other) = men.map { world.foe(it)!! }
        assertEquals(listOf(false, false), listOf(weaker.leaving, other.leaving))
        weaker.hp = 50.0
        Morale.of(world)[1]!!.morale = 30.0
        world.tick()
        assertEquals(listOf(true, false), listOf(weaker.leaving, other.leaving), "Only the shaken man runs")
        assertEquals(true, weaker.hostile, "Being hostile is another thing")

        val seen = world.fingerprint()
        weaker.leaving = false
        assertNotEquals(seen, world.fingerprint())
        weaker.leaving = true
        val opened = world.saved()
        assertEquals(listOf(true, false), men.map { opened.foe(it)!!.leaving }, "A save in the middle of his flight keeps it")
        assertEquals(world.fingerprint(), opened.fingerprint())
    }

    @Test
    fun `Morale · a runner whose ways are all shut is still leaving`() {
        val (world, men) = calm(listOf(Vec2(50.0, 2.0)), Vec2(20.0, 20.0))
        for (box in listOf(Shape.Box(17.0, 17.0, 6.0, 0.5), Shape.Box(17.0, 22.5, 6.0, 0.5), Shape.Box(17.0, 17.0, 0.5, 6.0), Shape.Box(22.5, 17.0, 0.5, 6.0)))
            world.addCover(CoverKind.BRICK_WALL, box)
        world.loseHeart()
        world.tick(90)
        assertEquals(true, world.foe(men.single())!!.leaving)
    }

    @Test
    fun `Morale · a man who gives up is not leaving, nor when he takes up arms again`() {
        val (world, men) = calm(emptyList(), Vec2(50.0, 20.0))
        val man = world.foe(men.single())!!
        world.loseHeart()
        assertEquals(true to false, man.leaving to man.surrendered, "He is thirty metres away, and runs")
        world.soldier.pos = Vec2(man.pos.x, man.pos.y - 10.0)
        world.alarm(man.id)
        world.tick(3)
        assertEquals(false to true, man.leaving to man.surrendered)

        world.soldier.pos = Vec2(99.0, 99.0)
        world.tick(1200)
        assertEquals(false to false, man.leaving to man.surrendered)
    }

    private val way = Vec2(2.0, 97.0)
    private val leftHand = Vec2(0.5, 50.0)
    private fun World.gone() = events.filterIsInstance<Escaped>().map { it.who }

    /** Everyone who leaves within these ticks, and where he was last seen. */
    private fun World.leavers(ticks: Int, each: () -> Unit = {}): Map<Long, Vec2> = buildMap {
        repeat(ticks) {
            val before = foes.associate { it.id to it.pos }
            tick()
            for (man in gone()) put(man, before.getValue(man))
            each()
        }
    }

    @Test
    fun `Morale · a calm man whom his mission calls off runs for its way out`() {
        val (world, men) = calm(listOf(Vec2(50.0, 2.0)), Vec2(40.0, 72.0))
        world.soldier.pos = Vec2(95.0, 95.0)
        val man = world.foe(men.single())!!
        breakOff(world, man, way)
        val stride = man.kind.speed / 30
        var here = man.pos
        var walked = 0
        val left = world.leavers(600) {
            if (world.foe(man.id) == null) return@leavers
            assertEquals(true to true, mindOf(world, man).out to man.leaving, "Tick ${world.tick}")
            val step = distance(here, man.pos)
            assertEquals(true, step <= stride + 1e-9 && distance(man.pos, way) <= distance(here, way), "Nobody else moves him, tick ${world.tick}")
            if (step > stride * 0.9) walked++
            here = man.pos
        }
        assertEquals(setOf(man.id), left.keys)
        assertEquals(true, distance(left.getValue(man.id), way) < 1.2, "He left at $left")
        // Forty-five metres.
        assertEquals(true, walked >= 42 / stride, "He runs")
    }

    @Test
    fun `Morale · when the way his mission names is shut, he takes another`() {
        val door = Vec2(98.0, 50.0)
        val (world, men) = calm(listOf(door), Vec2(40.0, 72.0))
        for (box in listOf(Shape.Box(0.0, 90.0, 9.0, 0.5), Shape.Box(8.5, 90.0, 0.5, 10.0))) world.addCover(CoverKind.BRICK_WALL, box)
        breakOff(world, world.foe(men.single())!!, way)
        val left = world.leavers(1200)
        assertEquals(true, distance(left.getValue(men.single()), door) < 1.2, "He left at $left")
    }

    @Test
    fun `Morale · ten men called off in one tick all leave`() {
        val (world, men) = calm(emptyList(), *Array(10) { Vec2(20.0 + 2 * it, 80.0) })
        for (man in men) breakOff(world, world.foe(man)!!, way)
        val left = world.leavers(600)
        assertEquals(men.toSet(), left.keys)
        assertEquals(true, left.values.all { distance(it, way) < 1.2 }, "They left at $left")
        assertEquals(Nerve.START, Morale.of(world)[1]!!.morale)
    }

    @Test
    fun `Morale · those who go on fighting do not mind that others were called off, but they mind when one falls`() {
        val (world, men) = calm(listOf(leftHand), *Array(5) { Vec2(30.0 + 4 * it, 40.0) })
        world.soldier.hp = 1e6
        men.forEach(world::alarm)
        world.tick(3)
        val nerve = Morale.of(world)[1]!!
        nerve.morale = 60.0
        for (man in men.take(2)) breakOff(world, world.foe(man)!!, leftHand)
        val left = world.leavers(600) { assertEquals(60.0, nerve.morale, "Tick ${world.tick}") }
        assertEquals(men.take(2).toSet(), left.keys)
        assertEquals(true, men.drop(2).all { world.fights(it) && !world.foe(it)!!.leaving })

        val third = world.foe(men[2])!!
        breakOff(world, third, leftHand)
        world.tick(5)
        Rules.BASE.with(Stage.DAMAGE) { applyHit(it, Hit(third.id, 1000.0, Cause.BULLET, from = it.soldier.pos, by = it.soldier.id)) }.withMorale().step(world, Input())
        assertEquals(0.0, third.hp)
        assertEquals(60.0 - Nerve.DEATH / 5, nerve.morale, "He was not gone yet, so he costs what every death costs")
    }

    @Test
    fun `Morale · a man who was called off goes on after a save, and still costs nothing`() {
        val (world, men) = calm(listOf(leftHand), Vec2(40.0, 72.0), Vec2(44.0, 72.0))
        world.soldier.pos = Vec2(95.0, 95.0)
        breakOff(world, world.foe(men[0])!!, way)
        world.tick(60)
        val opened = world.saved()
        var left = 0
        repeat(600) {
            for (each in listOf(world, opened)) each.tick()
            assertEquals(world.events.toList(), opened.events.toList())
            assertEquals(world.fingerprint(), opened.fingerprint())
            left += opened.gone().size
        }
        assertEquals(1, left)
        assertEquals(Nerve.START, Morale.of(opened)[1]!!.morale)
    }

    @Test
    fun `Morale · nothing changes for the dead, the tied, a prisoner and a man who already runs`() {
        val (world, men) = calm(emptyList(), Vec2(50.0, 49.0), Vec2(20.0, 20.0), Vec2(30.0, 20.0), Vec2(40.0, 20.0))
        val (tied, dead, prisoner, runner) = men.map { world.foe(it)!! }
        tied.surrendered = true
        repeat(60) { rules.step(world, Input(tie = true)) }
        assertEquals(listOf(tied.id), Morale.of(world).tied.keys.toList())
        prisoner.surrendered = true
        dead.hp = 0.0
        breakOff(world, runner, leftHand)
        assertEquals(true, runner.leaving)
        val before = world.fingerprint()
        for (man in listOf(tied, dead, prisoner, runner)) breakOff(world, man, way)
        assertEquals(before, world.fingerprint())
    }

    @Test
    fun `Morale · a mission may call a man off in any stage and between two ticks`() {
        for (stage in Stage.entries) for (wait in listOf(20, 45, 70, 95)) {
            val (world, men) = calm(listOf(leftHand), Vec2(40.0, 40.0), Vec2(60.0, 40.0))
            world.soldier.hp = 1e6
            men.forEach(world::alarm)
            world.tick(wait)
            val man = world.foe(men[0])!!
            Rules.BASE.withMorale().with(stage) { breakOff(it, man, leftHand) }.step(world, Input())
            val left = world.leavers(600) { assertEquals(0, world.events.count { it is Event.Shot && it.who == man.id }, "Called in $stage after $wait ticks, he fires") }
            assertEquals(setOf(man.id), left.keys, "Called in $stage after $wait ticks")
        }
    }

    @Test
    fun `Morale · a man who gives up after he was called off costs what giving up costs, and so does his next flight`() {
        val (world, men) = calm(listOf(leftHand), Vec2(50.0, 20.0), Vec2(90.0, 20.0))
        val man = world.foe(men[0])!!
        val nerve = Morale.of(world)[1]!!
        breakOff(world, man, way)
        nerve.morale = 25.0
        world.tick()
        nerve.morale = 10.0
        world.soldier.pos = Vec2(man.pos.x, man.pos.y + 10.0)
        world.alarm(man.id)
        world.tick(3)
        assertEquals(true, man.surrendered)
        assertEquals(0.0, nerve.morale)

        world.soldier.pos = Vec2(99.0, 99.0)
        world.tick(1200)
        assertEquals(false to false, man.leaving to man.surrendered)
        nerve.morale = 60.0
        Morale.of(world).flee(world, man)
        assertEquals(setOf(man.id), world.leavers(900).keys)
        assertEquals(60.0 - Nerve.DEATH / 2 / 2, nerve.morale)
    }

    @Test
    fun `Morale · a mission that kept the man from before a load calls off the one who is there now`() {
        val (before, men) = calm(listOf(leftHand), Vec2(40.0, 72.0), Vec2(44.0, 72.0))
        val (kept, gone) = men.map { before.foe(it)!! }
        for (world in listOf(before.copy(), before.saved())) {
            world.foes.removeAll { it.id == gone.id }
            breakOff(world, kept, way)
            assertEquals(true to true, world.foe(kept.id)!!.let { it.leaving to mindOf(world, it).out })
            assertEquals(false, kept.leaving, "The old one is nobody's business")

            val here = world.fingerprint()
            breakOff(world, gone, way)
            assertEquals(here, world.fingerprint(), "He is not there any more")
        }
    }
}
