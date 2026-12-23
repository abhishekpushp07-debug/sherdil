package app.sherdil.ai.fight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Tell
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.Zone
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.hitChance
import app.sherdil.rules.shootAt
import app.sherdil.rules.Soldier
import app.sherdil.rules.bulletPath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlindTest {
    private val rules = Rules.BASE.withFighting()
    private val old = Vec2(30.0, 10.0)

    /** The far side of the brick wall. Nobody sees the soldier there. */
    private val gone = Vec2(50.0, 5.0)

    private fun duel(seed: Long, vararg more: ScenarioCover, zones: List<Zone> = emptyList(), kind: FoeKind = FoeKind.BANDOOKCHI) = Scenario(
        "blind", Size(60.0, 60.0), old,
        cover = listOf(
            ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(29.0, 33.0, 3.0, 0.8)), ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(44.0, 9.0, 12.0, 1.0)),
        ) + more,
        foes = listOf(ScenarioFoe(100, kind, Vec2(30.0, 37.0))), zones = zones,
    ).world(seed)

    private fun World.play(ticks: Int, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each(events)
    }

    /** He has fought from his cover, and then the soldier slips away while he is down. */
    private fun slipped(seed: Long, holds: Boolean = false, kind: FoeKind = FoeKind.BANDOOKCHI): World = duel(seed, kind = kind).also { world ->
        val foe = world.foes[0]
        world.soldier.hp = 1e6
        while (Fighting.of(world)[foe].plan?.step != Step.DOWN || world.tick < 100) {
            check(world.tick < 1200)
            world.play(1)
        }
        fighterOf(world, foe).holds = holds
        world.soldier.pos = gone
    }

    @Test
    fun `Combat · blind fire goes only to the old spot`() {
        for (seed in 1L..20L) {
            val world = slipped(seed)
            val foe = world.foes[0]
            var blind = 0
            var shots = 0
            world.play(600) { events ->
                for (event in events) {
                    if (event is Event.Shot) {
                        shots++
                        assertEquals(old, event.to, "seed $seed")
                        assertTrue(Minds.of(world)[foe].state is State.Lost, "seed $seed: he fires in ${Minds.of(world)[foe].state}")
                    }
                    if (event is BlindShot) {
                        blind++
                        assertEquals(BlindShot(foe.id, old), event)
                    }
                    assertTrue(event !is Event.Hit)
                }
            }
            assertEquals(6, blind, "seed $seed: two bursts")
            assertEquals(blind, shots)
        }
    }

    @Test
    fun `Combat · a man who holds goes on firing blind, and an order brings one burst`() {
        val world = slipped(3, holds = true)
        val times = mutableListOf<Long>()
        world.play(200) { events -> if (events.any { it is BlindShot }) times += world.tick }
        assertTrue(times.size >= 9, "${times.size} rounds")
        assertTrue(times.zipWithNext { a, b -> b - a }.all { it < 60 }, "The gaps stay under 2 s: $times")

        // Someone keeps him in Combat, so only an order lets him fire at a place he does not see.
        val told = slipped(3)
        val foe = told.foes[0]
        fun rounds(): Int {
            var blind = 0
            repeat(200) {
                told.believes(foe, old)
                told.play(1) { events -> blind += events.count { it is BlindShot } }
            }
            return blind
        }
        assertEquals(0, rounds())
        assertTrue(fireBlind(told, foe))
        assertEquals(3, rounds())
        told.play(400)
        assertEquals(false, fireBlind(told, foe), "He is out of the fight")
    }

    @Test
    fun `Combat · a blind round hits with fifteen percent of the open chance and only near the old spot`() {
        val open = duel(1).run { hitChance(this, foes[0], soldier, FoeKind.BANDOOKCHI.weapon) } * 0.6
        for ((at, share) in listOf(old to 0.15, Vec2(30.9, 10.0) to 0.15, Vec2(31.1, 10.0) to 0.0, Vec2(35.0, 10.0) to 0.0)) {
            val world = duel(5)
            world.soldier.pos = at
            var hits = 0
            repeat(20_000) {
                world.soldier.hp = 100.0
                world.events.clear()
                blindRound(world, world.foes[0], world.newGun(FoeKind.BANDOOKCHI.weapon), old)
                hits += world.events.count { it is Event.Hit }
            }
            assertEquals(open * share, hits / 20_000.0, 0.005, "at $at")
        }
    }

    @Test
    fun `Combat · where the soldier is changes nothing about a blind round`() {
        val draws = listOf(old, Vec2(30.5, 10.0), Vec2(36.0, 10.0), gone).map { at ->
            val world = duel(9)
            world.soldier.pos = at
            world.soldier.hp = 1e6
            repeat(200) { blindRound(world, world.foes[0], world.newGun(FoeKind.BANDOOKCHI.weapon), old) }
            world.rng.next()
        }
        assertEquals(1, draws.toSet().size, "$draws")
    }

    @Test
    fun `Combat · hard cover and ground stop a blind round, and wood does not`() {
        fun hits(world: World): Int {
            world.soldier.stance = Stance.CROUCH
            var hits = 0
            repeat(4000) {
                world.soldier.hp = 100.0
                blindRound(world, world.foes[0], world.newGun(FoeKind.BANDOOKCHI.weapon), old)
                hits += world.events.count { it is Event.Hit }
                world.events.clear()
            }
            return hits
        }
        fun front(kind: CoverKind) = ScenarioCover(kind, Shape.Box(28.5, 10.5, 3.0, 0.4))
        assertEquals(0, hits(duel(2, front(CoverKind.ROCK))))
        assertTrue(hits(duel(2, front(CoverKind.LOG_PILE))) > 0)
        assertTrue(hits(duel(2)) > 50)
        // A standing man would be seen over the low ridge, and the soldier crouches behind it.
        assertEquals(0, hits(duel(2, zones = listOf(Zone(Shape.Box(0.0, 11.0, 60.0, 0.5), Surface.GROUND, 1.2)))))
        // He does not even see the place, so he does not try.
        val walled = duel(2, ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 20.0, 20.0, 1.0)))
        assertEquals(0.0, blindChance(walled, walled.foes[0], walled.newGun(FoeKind.BANDOOKCHI.weapon), old))
    }

    @Test
    fun `Combat · blind fire goes on the same in a copied world`() {
        val world = slipped(4, holds = true)
        fighterOf(world, world.foes[0]).blind = true
        val copy = world.copy()
        repeat(200) {
            world.play(1)
            copy.play(1)
            assertEquals(world.fingerprint(), copy.fingerprint(), "tick ${world.tick}")
        }
        assertTrue(distance(world.foes[0].pos, fighterOf(world, world.foes[0]).spot!!.at) < 0.01)
    }

    @Test
    fun `Combat · an aimed burst that began as a blind warning shows that he aims`() {
        for (seed in 1L..5L) {
            val world = slipped(seed)
            val foe = world.foes[0]
            while (fighterOf(world, foe).plan?.run { step == Step.TELL && blind } != true) {
                check(world.tick < 2000)
                world.play(1)
            }
            world.soldier.pos = old
            var rounds = 0
            world.play(25) { events ->
                if (events.any { it is Event.Shot } && events.none { it is BlindShot }) {
                    rounds++
                    assertTrue(foe.aiming, "seed $seed, tick ${world.tick}")
                }
            }
            assertTrue(rounds > 0)
        }
    }

    @Test
    fun `Combat · nobody warns with an empty gun`() {
        for (wait in 0..4) {
            val world = slipped(3)
            val foe = world.foes[0]
            val gun = Fighting.of(world).gunOf(world, foe)
            while (world.events.none { it is BlindShot }) world.play(1)
            // The soldier comes back after such a long time that he must look anew, and his last round goes just then.
            fighterOf(world, foe).run { plan = plan?.copy(unseen = 200) }
            world.soldier.pos = old
            world.play(wait)
            gun.rounds = 0
            world.play(60) { events -> assertTrue(events.none { it is Tell } || gun.rounds > 0, "$wait ticks: he warns at tick ${world.tick}") }
        }
    }

    @Test
    fun `Combat · once he sees the soldier the blind burst is over`() {
        val world = slipped(3)
        val foe = world.foes[0]
        while (world.events.none { it is BlindShot }) world.play(1)
        world.soldier.pos = Vec2(30.0, 9.0)
        world.play(4)
        world.soldier.pos = gone
        // What he saw last is his new place, and one tick of delay belongs to his eyes.
        world.play(1)
        assertEquals(0, fighterOf(world, foe).plan?.sprayed)
        world.play(12) { events -> assertTrue(events.none { it is BlindShot }, "tick ${world.tick}") }
        assertEquals(Step.DOWN, fighterOf(world, foe).plan?.step)
    }

    @Test
    fun `Combat · a good blind round does what any other round does`() {
        for (crate in listOf(false, true)) {
            fun outcomes(fire: (World) -> Unit): Set<String> {
                val seen = mutableSetOf<String>()
                val world = if (crate) duel(7, ScenarioCover(CoverKind.CRATE, Shape.Box(29.0, 10.5, 2.0, 0.6), id = 50)) else duel(7)
                world.soldier.stance = if (crate) Stance.CROUCH else Stance.STAND
                repeat(3000) {
                    val copy = world.copy()
                    fire(copy)
                    world.rng.next()
                    if (copy.events.any { it is Event.Hit }) {
                        seen += copy.events.filter { it !is BlindShot }.joinToString() + copy.cover.find { it.id == 50L }?.hp + " " + copy.soldier.hp
                    }
                }
                return seen
            }
            val gun = duel(7).newGun(FoeKind.BANDOOKCHI.weapon)
            val usual = outcomes { shootAt(it, it.foes[0], gun.weapon, it.soldier, chance = 0.05, gun = gun.serial) }
            assertEquals(2, usual.size, "One for the body and one for the head")
            assertEquals(usual, outcomes { blindRound(it, it.foes[0], gun, old) })
        }
    }

    @Test
    fun `Combat · a soldier who shows himself during the warning ends the blind burst too`() {
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.MACHINEGUN)) for (ordered in listOf(false, true)) {
            val name = "$kind ordered $ordered"
            val world = slipped(3, kind = kind)
            val foe = world.foes[0]
            if (ordered) fireBlind(world, foe)
            while (Fighting.of(world)[foe].plan?.step != Step.TELL) {
                check(world.tick < 2000)
                if (ordered) world.believes(foe, old)
                world.play(1)
            }
            assertTrue(fighterOf(world, foe).plan!!.blind, name)
            // A second order, for the next time he rises.
            if (ordered) fireBlind(world, foe)
            world.soldier.pos = Vec2(30.0, 9.0)
            world.play(4)
            world.soldier.pos = gone
            world.play(1)
            assertEquals(0, fighterOf(world, foe).plan?.sprayed, name)
            assertEquals(false, fighterOf(world, foe).blind, "$name: an order is over too")
            world.play(25) { events -> assertTrue(events.none { it is BlindShot }, "$name: tick ${world.tick}") }
        }
    }

    @Test
    fun `Combat · the burst after a new wait is a full one`() {
        for ((kind, rounds) in listOf(FoeKind.BANDOOKCHI to 3, FoeKind.MACHINEGUN to 8)) {
            val world = slipped(3, holds = true, kind = kind)
            val foe = world.foes[0]
            // He is in the middle of a blind burst and has been up for more than 2 s without sight.
            while (Fighting.of(world)[foe].plan!!.run { step != Step.FIRE || !blind || fired == 0 || fired == rounds || unseen < 60 }) {
                check(world.tick < 3000)
                world.play(1)
            }
            world.soldier.pos = old
            while (world.events.none { it is Tell }) world.play(1)
            var shots = 0
            while (Fighting.of(world)[foe].plan!!.step != Step.DOWN) world.play(1) { events -> shots += events.count { it is Event.Shot } }
            assertEquals(rounds, shots, "$kind")
        }
    }

    @Test
    fun `Combat · he aims from an aimed warning to the end of its burst and at no other time`() {
        for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.MACHINEGUN)) for (seed in 1L..4L) {
            val world = slipped(seed, holds = true, kind = kind)
            val foe = world.foes[0]
            var aimed = 0
            repeat(1500) {
                // Every 7 s the soldier shows himself for 3 s.
                world.soldier.pos = if (world.tick % 210 < 90) old else gone
                world.play(1)
                val plan = Fighting.of(world)[foe].plan
                // A burst that began blind goes on without a warning of its own, so it may count as either.
                val open = plan != null && (plan.step == Step.TELL || plan.step == Step.FIRE) && !plan.blind
                if (foe.aiming) {
                    aimed++
                    assertTrue(open, "$kind $seed: tick ${world.tick}, he aims in ${plan?.step}, blind ${plan?.blind}")
                }
            }
            assertTrue(aimed > 50, "$kind $seed: $aimed ticks")
        }
    }

    @Test
    fun `Combat · a blind round that goes wide ends on the wall it meets`() {
        val old = Vec2(30.0, 10.0)
        var wide = 0
        val through = (1L..400L).count { seed ->
            // The wall stands just beside the line.
            val world = Scenario(
                "wide", Size(60.0, 60.0), old, listOf(ScenarioCover(CoverKind.STONE_WALL_HIGH, Shape.Box(30.6, 10.7, 4.0, 0.6))),
                foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 37.0))),
            ).world(seed)
            val foe = world.foes[0]
            blindRound(world, foe, world.newGun(foe.kind.weapon), old)
            val at = world.events.filterIsInstance<Event.Impact>().singleOrNull()?.at ?: return@count false
            wide++
            val stop = bulletPath(world, foe, Soldier(0, old, 100.0), foe.kind.weapon.penetration, at).stoppedAt
            stop != null && stop < 1 - 1e-6
        }
        assertEquals(0, through, "of $wide")
        assertTrue(wide > 200)
    }
}
