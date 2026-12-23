package app.sherdil.ai.fight

import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.State
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.hitChance
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** How foes use their guns in the real fight. The soldier stands still, holds his fire and cannot fall. */
class GunTest {
    private val rules = Rules.BASE.withFighting()
    private val soldier = Vec2(30.0, 10.0)

    private fun duel(
        cover: CoverKind? = CoverKind.SANDBAG_WALL, kind: FoeKind = FoeKind.BANDOOKCHI, seed: Long = 5, options: Options = Options(), metres: Double = 25.0,
    ): World = Scenario(
        "guns", Size(60.0, 60.0), soldier,
        cover = listOfNotNull(cover?.let { ScenarioCover(it, Shape.Box(33.0, 7.0 + metres, 3.0, 0.8)) }),
        foes = listOf(ScenarioFoe(100, kind, Vec2(30.0, 10.0 + metres))),
    ).world(seed, options).also { it.soldier.hp = 1e6 }

    private fun World.play(ticks: Int, each: (List<Event>) -> Unit = {}) = repeat(ticks) {
        rules.step(this, Input(holdFire = true))
        each(events)
    }

    private fun World.playUntil(done: () -> Boolean) {
        val start = tick
        while (!done()) {
            check(tick - start < 3000) { "It never happens" }
            play(1)
        }
    }

    private fun World.gun(foe: Foe) = Fighting.attach(this).gunOf(this, foe)

    @Test
    fun `Combat · he reloads only while he is down`() {
        val full = FoeKind.BANDOOKCHI.weapon.magazine
        val reload = (FoeKind.BANDOOKCHI.weapon.reload / DT).roundToInt()
        for (cover in listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_HIGH, null)) {
            val world = duel(cover)
            val foe = world.foes[0]
            val gun = world.gun(foe)
            repeat(3) {
                var shots = 0
                world.playUntil {
                    shots += world.events.count { it is Event.Shot }
                    gun.rounds == 0
                }
                assertEquals(full, shots, "$cover")
                var ticks = 0
                var noises = 0
                world.playUntil {
                    noises += world.events.count { it is Event.Noise && it.radius == 5.0 && it.who == foe.id }
                    if (gun.rounds > 0) return@playUntil true
                    if (foe.stance == Stance.CROUCH) ticks++
                    assertTrue(foe.stance == Stance.CROUCH || ticks == 0, "$cover: he rises in the middle of it")
                    assertTrue(world.events.none { it is Event.Shot } || ticks == 0)
                    val spot = fighterOf(world, foe).spot
                    if (spot != null && ticks > 0) assertTrue(distance(foe.pos, spot.at) < 0.002, "$cover: he is not behind it")
                    false
                }
                assertTrue(ticks in reload - 1..reload + 1, "$cover: $ticks ticks")
                assertEquals(1, noises, "$cover")
                assertEquals(full, gun.rounds)
            }
        }
    }

    @Test
    fun `Combat · nothing saves him the rest of a reload`() {
        val reload = (FoeKind.BANDOOKCHI.weapon.reload / DT).roundToInt()
        val breaks = listOf<Pair<String, (World) -> Unit>>(
            "a new fight" to { Fighting.attach(it).standDown(it.foes[0]) },
            "his cover breaks" to { it.removeCover(it.cover[0].id) },
            "he goes far" to { Fighting.attach(it).keepOnly(it, emptySet()) },
            "his hands are busy" to { fighterOf(it, it.foes[0]).busy = true },
        )
        for ((name, happens) in breaks) {
            val world = duel()
            val foe = world.foes[0]
            val gun = world.gun(foe)
            world.playUntil { gun.rounds == 0 }
            var down = 0
            fun play() {
                world.play(1)
                if (foe.stance == Stance.CROUCH && gun.rounds == 0) down++
            }
            repeat(40) { play() }
            assertEquals(0, gun.rounds)
            happens(world)
            while (gun.rounds == 0) {
                check(world.tick < 3000)
                play()
            }
            assertTrue(down in reload - 2..reload + 2, "$name: $down ticks")
        }
    }

    @Test
    fun `Combat · his chance is the rule times his skill`() {
        for (difficulty in Difficulty.entries) for (kind in FoeKind.entries) for (metres in listOf(3.0, 25.0, 34.8)) {
            val world = duel(cover = null, kind = kind, options = Options(difficulty), metres = metres)
            val foe = world.foes[0]
            val gun = world.gun(foe)
            assertEquals(0.0, shotChance(world, foe, gun), "He has not seen him yet")
            world.playUntil { Senses.of(world)[foe].seesNow }
            val rule = hitChance(world, foe, world.soldier, gun.weapon, gun.bloom)
            val wanted = if (rule == 0.0) 0.0 else (rule * kind.skill * SKILL.getValue(difficulty)).coerceIn(0.02, 0.95)
            assertEquals(wanted, shotChance(world, foe, gun), 1e-12, "$kind $difficulty $metres m")
            world.soldier.hp = 0.0
            assertEquals(0.0, shotChance(world, foe, gun))
        }
    }

    @Test
    fun `Combat · the first shot waits his reaction time`() {
        for (difficulty in Difficulty.entries) for (kind in FoeKind.entries) {
            val world = duel(cover = null, kind = kind, options = Options(difficulty), metres = 20.0)
            val foe = world.foes[0]
            world.playUntil { Minds.of(world)[foe].state is State.Combat }
            val start = world.tick
            world.playUntil { world.events.any { it is Event.Shot } }
            // Never earlier than the half second of his warning.
            val wanted = maxOf(15.0, kind.react * REACTION.getValue(difficulty) * 30)
            assertEquals(wanted, (world.tick - start).toDouble(), 1.0, "$kind $difficulty")
        }
    }

    @Test
    fun `Combat · losing sight for a moment does not make him wait again`() {
        val world = duel(cover = null, kind = FoeKind.NISHANCHI, metres = 20.0)
        val foe = world.foes[0]
        world.playUntil { world.events.any { it is Event.Shot } }
        val ready = fighterOf(world, foe).plan?.ready
        world.soldier.pos = Vec2(30.0, 59.0)
        world.playUntil { Minds.of(world)[foe].state is State.Lost }
        world.soldier.pos = soldier
        world.playUntil { Minds.of(world)[foe].state is State.Combat }
        assertEquals(ready, fighterOf(world, foe).plan?.ready)
    }

    private companion object {
        val SKILL = mapOf(Difficulty.RANGROOT to 0.8, Difficulty.JAWAN to 1.0, Difficulty.COMMANDO to 1.15, Difficulty.SHERDIL to 1.25)
        val REACTION = mapOf(Difficulty.RANGROOT to 1.4, Difficulty.JAWAN to 1.0, Difficulty.COMMANDO to 0.8, Difficulty.SHERDIL to 0.65)
    }
}
