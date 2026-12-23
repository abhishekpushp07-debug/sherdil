package app.sherdil.ai.pressure

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hostile
import kotlin.math.PI
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Where this phase takes over from the search and from the fight. */
class MeetTest {
    private val rules = Rules.BASE.withPressure()

    /** Five men of all sorts among rocks. The soldier ducks behind sandbags, rises, turns away and comes back, and now and then a man is badly hurt. */
    private fun fights(each: (World, before: Map<Long, Vec2>, seed: Long) -> Unit) {
        for (seed in 1L..40L) {
            val random = Random(seed)
            val world = field(seed = seed).also {
                it.soldier.hand = Slot.KHUKRI
                it.soldier.hp = 1e9
            }
            world.piece(CoverKind.SANDBAG_WALL, 45.0, 48.8, 55.0, 49.4)
            val starts = listOf(40.0, 45.0, 50.0, 55.0, 60.0).map { Vec2(it, 24.0) }
            repeat(12) {
                val at = Vec2(random.nextDouble(32.0, 68.0), random.nextDouble(10.0, 46.0))
                if (starts.none { start -> distance(start, at) < 2 }) world.piece(CoverKind.ROCK, at.x - 1, at.y - 0.5, at.x + 1, at.y + 0.5)
            }
            // Without grenades they push instead.
            val middle = if (seed % 2 == 0L) FoeKind.GOLABAAZ else FoeKind.BANDOOKCHI
            val kinds = listOf(FoeKind.DHAAVA, FoeKind.BANDOOKCHI, middle, FoeKind.BANDOOKCHI, FoeKind.DHAAVA)
            for ((kind, at) in kinds.zip(starts)) world.man(at.x, at.y, kind).heading = PI
            var facing = 0.0
            repeat(1200) {
                if (it % 40 == 0) facing = random.nextDouble(-PI, PI)
                if (it > 100 && it % 200 == 0) world.foes.random(random).let { man -> man.hp = 0.3 * man.kind.hp }
                world.soldier.heading = facing
                val before = world.foes.associate { man -> man.id to man.pos }
                rules.step(world, Input(aad = it % 400 in 60..320, holdFire = true))
                each(world, before, seed)
            }
        }
    }

    @Test
    fun `Meet · nobody moves faster than he can run`() {
        val fast = mutableListOf<String>()
        fights { world, before, seed ->
            for (man in world.foes) {
                val metres = distance(before.getValue(man.id), man.pos)
                // Sliding past a corner takes him a few millimetres farther.
                if (metres > man.kind.speed * DT * 1.01) fast += "Seed $seed, tick ${world.tick}: ${man.kind} moved ${metres / (man.kind.speed * DT)} times as far"
            }
        }
        assertEquals(emptyList(), fast)
    }

    @Test
    fun `Meet · a warning is followed by a shot unless something stops him`() {
        class Warning(val tick: Long, var sees: Boolean = true)
        val open = mutableMapOf<Pair<Long, Long>, Warning>()
        val empty = mutableListOf<String>()
        var warnings = 0
        fights { world, _, seed ->
            for (man in world.foes) {
                val key = seed to man.id
                val warning = open[key]
                if (warning != null) {
                    warning.sees = warning.sees && Senses.of(world)[man].seesNow
                    val sent = with(Pressure.of(world)) { flanks[man.id]?.runs == true || man.id in pushes || hurt[man.id]?.goal != null }
                    val stopped = !sent && !warning.sees || !man.hostile || mindOf(world, man).out || world.events.any { it is Event.Hit && it.target == man.id }
                    if (stopped || world.events.any { it is Event.Shot && it.who == man.id }) open -= key
                    else if (sent || world.tick - warning.tick > 40) {
                        empty += "Seed $seed, tick ${warning.tick}: ${man.kind}"
                        open -= key
                    }
                }
                if (world.events.any { it is Tell && it.act == Act.SHOT && it.who == man.id }) {
                    open[key] = Warning(world.tick)
                    warnings++
                }
            }
        }
        assertTrue(warnings > 500, "$warnings warnings")
        assertEquals(emptyList(), empty, "of $warnings")
    }
}
