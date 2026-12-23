package app.sherdil.ai.n026

import app.sherdil.ai.fight.FightingCodec
import app.sherdil.ai.minds.MindsCodec
import app.sherdil.ai.pressure.PressureCodec
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.squads.SquadsCodec
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Player
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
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
}
