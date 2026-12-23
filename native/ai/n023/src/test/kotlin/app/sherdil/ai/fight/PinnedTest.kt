package app.sherdil.ai.fight

import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Event
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What near rounds do to a man, and that nobody moves twice in one tick. */
class PinnedTest {
    /** A later phase marks a man at the end of a tick, and he feels it in the next one. */
    private fun rules(pins: (World) -> Boolean) = Rules.BASE.withFighting().with(Stage.AI) { world ->
        if (pins(world)) for (foe in world.foes) mindOf(world, foe).pinned = true
    }

    private fun duel(cover: Boolean) = map(60.0, 60.0, *(if (cover) arrayOf(CoverKind.CRATE to Shape.Box(29.0, 38.0, 2.0, 1.0)) else emptyArray())).also { world ->
        world.soldier.pos = Vec2(30.0, 20.0)
        world.soldier.hp = 1e9
        world.bandookchi(30.0, 41.0)
    }

    private fun World.play(ticks: Int, rules: Rules) = (1..ticks).flatMap {
        rules.step(this, Input(holdFire = true))
        events.toList()
    }

    @Test
    fun `Combat · a pinned man hits half as often, blind or not`() {
        val world = duel(cover = false)
        world.play(30, rules { false })
        val foe = world.foes[0]
        val gun = Fighting.of(world).gunOf(world, foe)
        val open = shotChance(world, foe, gun)
        val blind = blindChance(world, foe, gun, world.soldier.pos)
        assertTrue(open > 0.0 && blind > 0.0)
        world.play(1, rules { true })
        world.play(1, rules { true })
        assertTrue(mindOf(world, foe).slowed)
        gun.bloom = 0.0
        val slowed = shotChance(world, foe, gun) to blindChance(world, foe, gun, world.soldier.pos)
        // The same tick for a man nobody pins.
        world.play(2, rules { false })
        gun.bloom = 0.0
        assertEquals(shotChance(world, foe, gun) / 2, slowed.first, 1e-9)
        assertEquals(blindChance(world, foe, gun, world.soldier.pos) / 2, slowed.second, 1e-9)
    }

    @Test
    fun `Combat · a pinned man stays down and rises soon after the last near round`() {
        for (cover in listOf(true, false)) {
            val world = duel(cover)
            world.play(120, rules { false })
            val foe = world.foes[0]
            // Whoever is up may finish his burst.
            world.play(45, rules { true })
            val gun = Fighting.of(world).gunOf(world, foe)
            gun.rounds = 0
            val quiet = world.play(150, rules { true })
            assertTrue(quiet.none { it is Event.Shot && it.who == foe.id }, "cover $cover: he fires while he is pinned")
            assertEquals(Step.DOWN, fighterOf(world, foe).plan?.step)
            assertEquals(gun.weapon.magazine, gun.rounds, "He loads while he is down")
            val after = world.play(90, rules { false })
            assertTrue(after.any { it is Event.Shot && it.who == foe.id }, "cover $cover: he never rises again")
        }
    }

    @Test
    fun `Combat · a man who hears a shot does not walk and run in one tick`() {
        var moved = 0
        for (seed in 1L..20L) {
            val world = largeMap(foes = 40)
            repeat(seed.toInt()) { world.rng.next() }
            val rules = Rules.BASE.withFighting()
            repeat(240) {
                val before = world.foes.associate { it.id to it.pos }
                rules.step(world, Input())
                for (foe in world.foes) {
                    val metres = distance(foe.pos, before.getValue(foe.id))
                    if (metres > 0.0) moved++
                    assertTrue(metres <= foe.kind.speed * DT + 1e-9, "$seed: ${foe.kind} ${foe.id} goes $metres m at ${world.tick}")
                }
            }
        }
        assertTrue(moved > 1000)
    }
}
