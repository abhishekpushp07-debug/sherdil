package app.sherdil.ai.senses

import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.InputLog
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.rules.randomPilot
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ReplayTest {
    /** The foe looks away for the whole run, except for what these rules let him notice. */
    private fun run(rules: Rules): World = duel(30.0).also {
        it.foes[0].heading = 0.0
        rules.withSenses().play(it, 300)
    }

    private fun noise(at: Vec2) = Rules.BASE.with(Stage.NOISE) { if (it.tick == 12L) it.events += Event.Noise(77, at, 45.0) }

    /** He turns round for one tick and then looks away again. */
    private fun glance(tick: Long) = Rules.BASE
        .with(Stage.NOISE) { if (it.tick == tick) it.foes[0].heading = PI }
        .with(Stage.END) { it.foes[0].heading = 0.0 }

    @Test
    fun `Fingerprint · awareness and heard count`() {
        val runs = mapOf(
            "noticed nothing" to run(Rules.BASE),
            "heard a noise" to run(noise(Vec2(50.0, 200.0))),
            "heard it elsewhere" to run(noise(Vec2(50.0, 201.0))),
            "saw him" to run(glance(12)),
            "saw him later" to run(glance(15)),
        )
        // Even after his awareness has faded, what he remembers keeps every run apart. Nothing else in the world differs.
        assertEquals(runs.size, runs.values.map { it.fingerprint() }.toSet().size)
        assertEquals(1, runs.values.map { world -> world.copy().also { it.parts.clear() }.fingerprint() }.toSet().size)
    }

    @Test
    fun `Fingerprint · the smallest difference in what a foe knows counts`() {
        val sound = Heard(Vec2(4.0, 5.0), tick = 6, radius = 14.0, blur = 1.0)
        val memories = listOf<Sense.() -> Unit>(
            { aware = 40.0 }, { aware = 40.1 }, { lastSeen = Vec2(1.0, 2.0) }, { lastSeen = Vec2(1.0, 2.1) },
            { lastSeenHeading = 1.0 }, { lastSeenHeading = 1.1 }, { lastSeenTick = 5 }, { lastSeenTick = 6 },
            { heard = sound }, { heard = sound.copy(at = Vec2(4.0, 5.1)) }, { heard = sound.copy(tick = 7) },
            { heard = sound.copy(radius = 14.1) }, { heard = sound.copy(blur = 1.1) },
        )
        // It also counts which of two foes knows it.
        val prints = memories.flatMap { remember ->
            listOf(0, 1).map { index ->
                val world = duel(30.0).also { it.addFoe(FoeKind.BANDOOKCHI, Vec2(5.0, 5.0)) }
                Senses.of(world)[world.foes[index]].remember()
                world.fingerprint()
            }
        }
        assertEquals(prints.size, prints.toSet().size)
    }

    @Test
    fun `Replay · a recorded run gives every foe the same memory`() {
        val camp = Scenario(
            "camp", Size(60.0, 80.0), soldier = Vec2(30.0, 12.0),
            cover = listOf(ScenarioCover(CoverKind.HUT_WALL, Shape.Box(20.0, 24.0, 12.0, 0.4))),
            foes = FoeKind.entries.mapIndexed { index, kind -> ScenarioFoe(10L + index, kind, Vec2(4.0 + 4 * index, 40.0)) },
        )
        var saw = 0
        var heard = 0
        for (seed in 1L..10L) {
            val world = camp.world(seed)
            val pilot = randomPilot(seed)
            val log = InputLog("camp", seed)
            repeat(600) {
                val input = pilot(world)
                log.record(world, input)
                GAME.step(world, input)
            }
            assertEquals(world.fingerprint(), log.play(camp, GAME).fingerprint(), "seed $seed")
            for (foe in world.foes) with(Senses.of(world)[foe]) {
                if (lastSeen != null) saw++
                if (this.heard != null) heard++
            }
        }
        assertTrue(saw >= 50 && heard >= 50, "Only $saw foes saw him and $heard heard him")
    }
}
