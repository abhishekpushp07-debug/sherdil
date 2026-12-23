package app.sherdil.ai.squads

import app.sherdil.rules.FoeKind
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Vec2
import kotlin.test.Test
import kotlin.test.assertEquals

class LineTest {
    private val fire = Order.FIRE
    private val move = Order.MOVE

    /** One squad in a row. Man 2 sees the soldier and calls it out. */
    private fun line(vararg men: ScenarioFoe, y: Double = 80.0) = Trial(field(*men), men.map { it.id }).also {
        it.notices(2, 115.0, y)
        it.step(2)
    }

    private fun row(count: Int) = Array(count) { man(it + 1L, 100.0 + it * 10, 100.0) }
    private fun orders(trial: Trial, squad: Int = 0) = trial.squads.all.elementAt(squad).members.map { it.order }
    private fun halves(trial: Trial) = trial.squads.all.single().members.map { it.half }

    @Test
    fun `Squad · the line splits into fire and move`() {
        val four = line(*row(4))
        assertEquals(listOf<Order?>(fire, fire, move, move), orders(four))
        assertEquals(listOf<Half?>(Half.LEFT, Half.LEFT, Half.RIGHT, Half.RIGHT), halves(four))
        // Seen from the other side, left is the other end.
        assertEquals(listOf<Order?>(move, move, fire, fire), orders(line(*row(4), y = 120.0)))
        assertEquals(listOf<Order?>(fire, fire, move), orders(line(*row(3))))
        // Where they stand counts, not their ids.
        assertEquals(listOf<Order?>(move, fire, move, fire), orders(line(man(1, 130.0, 100.0), man(2, 110.0, 100.0), man(3, 120.0, 100.0), man(4, 100.0, 100.0))))

        // They keep their halves when they change places. When one falls, the rest divide again, and the last one fires.
        four.world.foe(1)!!.pos = Vec2(140.0, 100.0)
        four.step(10)
        assertEquals(listOf<Order?>(fire, fire, move, move), orders(four))
        four.world.foe(2)!!.hp = 0.0
        four.step()
        assertEquals(listOf<Order?>(move, null, fire, fire), orders(four))
        four.world.foe(3)!!.surrendered = true
        four.world.foe(1)!!.hp = 0.0
        four.think(4, Alarm.COMBAT)
        four.step(2)
        assertEquals(listOf(null, null, null, fire), orders(four))

        // Only the line gets these orders. Man 5 is out of earshot and knows of nothing to fire at.
        val mixed = line(
            man(1, 100.0, 100.0, FoeKind.RADIOWALA), man(2, 110.0, 100.0), man(3, 120.0, 100.0, FoeKind.DHAAVA), man(4, 130.0, 100.0),
            man(5, 136.0, 100.0), man(6, 115.0, 105.0, FoeKind.GOLABAAZ),
        )
        assertEquals(listOf(null, fire, null, move, null, null), orders(mixed))

        // Nobody has an order before the fight or after it.
        val quiet = Trial(field(*row(4)), listOf(1, 2, 3, 4))
        quiet.step(2)
        assertEquals(List<Order?>(4) { null }, orders(quiet))
        for (id in listOf(2L, 4L)) mixed.think(id, Alarm.ALERT)
        mixed.step(2)
        assertEquals(List<Order?>(6) { null }, orders(mixed))
    }

    @Test
    fun `Squad · five men split three and two and six three and three, also in one place`() {
        val five = line(*Array(5) { man(it + 1L, 100.0 + it * 5, 100.0) })
        assertEquals(listOf<Order?>(fire, fire, fire, move, move), orders(five))
        assertEquals(listOf<Order?>(fire, fire, fire, move, move, move), orders(line(*Array(6) { man(it + 1L, 100.0 + it * 5, 100.0) })))
        val heap = line(*Array(5) { man(it + 1L, 115.0, 100.0) })
        assertEquals(listOf(3, 2), listOf(fire, move).map { order -> orders(heap).count { it == order } })
    }

    @Test
    fun `Squad · left and right are seen from the middle of the line`() {
        // Man 1 stands off to the side, so the soldier lies in another direction for him than for the whole line.
        val bent = line(man(1, 105.0, 87.0), man(2, 126.0, 87.0), man(3, 118.0, 107.0))
        val target = Vec2(115.0, 80.0)
        val men = bent.world.foes.map { it.pos }
        val middle = Vec2(men.sumOf { it.x } / 3, men.sumOf { it.y } / 3)
        val right = men.indices.maxBy { (target.x - middle.x) * men[it].y - (target.y - middle.y) * men[it].x }
        assertEquals(List(3) { if (it == right) move else fire }, orders(bent).map { it!! })
    }

    @Test
    fun `Squad · a newcomer to the line gets an order, also when another falls in the same tick`() {
        fun three() = line(man(1, 100.0, 100.0), man(2, 110.0, 100.0), man(3, 140.0, 100.0))
        val joined = three()
        assertEquals(listOf(fire, move, null), orders(joined))
        joined.member(3).contact = joined.member(2).contact
        joined.step()
        assertEquals(listOf<Order?>(fire, fire, move), orders(joined))

        val swapped = three()
        swapped.member(3).contact = swapped.member(2).contact
        swapped.world.foe(1)!!.hp = 0.0
        swapped.step()
        assertEquals(listOf(null, fire, move), orders(swapped))
        assertEquals(listOf(null, Half.LEFT, Half.RIGHT), halves(swapped))
    }

    @Test
    fun `Squad · a promoted flanker gets his order in the tick of his promotion`() {
        val trial = line(man(1, 100.0, 100.0, FoeKind.DHAAVA), man(2, 110.0, 100.0))
        assertEquals(listOf(null, fire), orders(trial))
        trial.think(1, Alarm.COMBAT)
        trial.world.foe(2)!!.hp = 0.0
        trial.step()
        assertEquals(listOf(fire, null), orders(trial))
    }

    @Test
    fun `Squad · every squad that fights divides its own line`() {
        val trial = Trial(
            field(man(1, 50.0, 100.0), man(2, 60.0, 100.0), man(3, 200.0, 100.0), man(4, 210.0, 100.0)), listOf(1, 2), listOf(3, 4),
        )
        trial.notices(1, 55.0, 80.0)
        trial.notices(3, 205.0, 80.0)
        trial.step(2)
        for (squad in 0..1) assertEquals(listOf<Order?>(fire, move), orders(trial, squad))
    }
}
