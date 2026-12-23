package app.sherdil.ai.fight

import app.sherdil.rules.CoverKind
import app.sherdil.rules.DT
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
}
