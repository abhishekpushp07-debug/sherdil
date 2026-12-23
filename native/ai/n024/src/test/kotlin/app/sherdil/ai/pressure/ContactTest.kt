package app.sherdil.ai.pressure

import app.sherdil.ai.fight.fighterOf
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Lost sight, blocked ways, any order of men, and a partner who is gone. */
class ContactTest {
    private val place = Vec2(50.0, 50.0)
    private val rules = Rules.BASE.withPressure()

    /** The soldier has a blade in his hand, so he hurts nobody. */
    private fun hunt(vararg at: Vec2, kind: FoeKind = FoeKind.DHAAVA) = field().also {
        it.soldier.hand = Slot.KHUKRI
        it.soldier.hp = 1e9
        for (each in at) it.man(each.x, each.y, kind).heading = PI
    }
    private fun World.run(ticks: Int, each: World.() -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each()
    }
    private fun World.goalOf(foe: Foe) = Pressure.of(this).flanks[foe.id]?.goal

    @Test
    fun `Flank · a runner who lost sight cannot follow an unseen turn`() {
        /** What he does while the soldier is out of his sight, and his plan after he sees him again. */
        fun runs(change: World.() -> Unit): Pair<List<Any?>, Vec2?> {
            val world = hunt(Vec2(50.0, 25.0))
            val man = world.foes[0]
            world.run(60)
            world.piece(CoverKind.BRICK_WALL, 35.0, 42.0, 65.0, 42.5)
            world.run(2)
            world.change()
            val done = mutableListOf<Any?>()
            repeat(400) {
                world.run(1)
                if (Senses.of(world)[man].seesNow) {
                    world.run(2)
                    return done to Pressure.of(world).flanks[man.id]?.front?.at
                }
                done.add(listOf(man.pos, man.heading, man.stance, world.goalOf(man)))
            }
            error("He never sees him again")
        }
        val (still, after) = runs {}
        val (turned, _) = runs { soldier.heading = PI / 2 }
        val (moved, afterMove) = runs { soldier.pos = Vec2(53.0, 47.0) }
        val both = minOf(still.size, turned.size, moved.size)
        assertTrue(both > 60, "He runs for two seconds without seeing him: $both")
        assertEquals(still.take(both), turned.take(both))
        assertEquals(still.take(both), moved.take(both))
        assertEquals(place, after)
        assertEquals(Vec2(53.0, 47.0), afterMove, "Seeing him again, he plans anew")
    }

    @Test
    fun `Flank · when his side is blocked he takes the other or stays and fights`() {
        fun arrives(block: World.() -> Unit): Pair<World, Vec2?> {
            val world = hunt(Vec2(55.0, 25.0))
            world.block()
            var goal: Vec2? = null
            world.run(500) { goal = goal ?: goalOf(foes[0]) }
            return world to goal
        }
        val (free, east) = arrives {}
        assertTrue(checkNotNull(east).x > 50 && free.foes[0].pos.x > 50, "He begins on the east")

        // Sandbags lie where all places on the east are.
        val (other, west) = arrives { piece(CoverKind.SANDBAG_WALL, 51.5, 38.0, 64.0, 62.0) }
        assertTrue(checkNotNull(west).x < 51, "He goes to $west")
        assertTrue(distance(other.foes[0].pos, west) < 3)

        // Every place at his side is walled in, so nobody can get there.
        val (closed, _) = arrives { pen(this) }
        val man = closed.foes[0]
        assertEquals(null, closed.goalOf(man), "He gives the run up")
        var shots = 0
        closed.run(300) { shots += events.count { it is Event.Shot && it.who == man.id } }
        assertTrue(shots > 0, "He fights where he is, at ${man.pos}")
    }

    /** Walls round the soldier and all places beside him. */
    private fun pen(world: World) {
        for (side in listOf(36.0, 64.0)) {
            world.piece(CoverKind.SANDBAG_WALL, 36.0, side, 64.6, side + 0.6)
            world.piece(CoverKind.SANDBAG_WALL, side, 36.0, side + 0.6, 64.0)
        }
    }

    @Test
    fun `Flank · two rushers get two places in any order`() {
        // For both the same place on the east is nearest.
        val starts = listOf(Vec2(52.0, 25.0), Vec2(55.0, 25.0))
        for (order in listOf(starts, starts.reversed())) for (reversed in listOf(false, true)) {
            val world = hunt(*order.toTypedArray())
            if (reversed) world.foes.reverse()
            val goals = mutableMapOf<Long, Vec2>()
            world.run(500) { for (foe in foes) goalOf(foe)?.let { goals.putIfAbsent(foe.id, it) } }
            val (one, two) = goals.values.toList()
            assertTrue(distance(one, two) >= 1.5, "$one and $two")
            for (foe in world.foes) assertTrue(distance(foe.pos, goals.getValue(foe.id)) < 5, "He got to his place: ${foe.pos} of $goals")
        }
    }

    @Test
    fun `Flank · when a partner is lost the other goes on and nobody is sent after him`() {
        val ways = listOf<World.(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true }, { mindOf(this, it).out = true })
        for ((name, lose) in listOf("dies", "gives up", "runs").zip(ways)) {
            val world = hunt(Vec2(47.0, 28.0), Vec2(53.0, 28.0), Vec2(50.0, 24.0), kind = FoeKind.BANDOOKCHI)
            world.piece(CoverKind.SANDBAG_WALL, 10.0, 48.8, 90.0, 49.4)
            for (foe in world.foes) Pressure.of(world).used[foe.id] = 1
            var lost: Foe? = null
            var partner: Foe? = null
            var place: Any? = null
            var arrived = false
            repeat(700) {
                rules.step(world, Input(aad = it >= 60, holdFire = true))
                val pushes = Pressure.of(world).pushes
                if (lost == null && pushes.size == 2) {
                    lost = world.foe(pushes.firstKey())
                    partner = world.foe(pushes.lastKey())
                    place = pushes.getValue(checkNotNull(partner).id)
                    world.lose(checkNotNull(lost))
                } else if (lost != null) {
                    assertTrue(pushes.keys.all { who -> who == partner?.id }, "$name: only the partner still goes: $pushes")
                    if (pushes.isNotEmpty()) assertEquals(place, pushes.values.single(), "$name: to the same place")
                    arrived = arrived || distance(checkNotNull(partner).pos, this.place) < 8.5
                }
            }
            assertTrue(arrived, "$name: ${partner?.pos}")
        }
    }
}
