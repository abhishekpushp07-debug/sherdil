package app.sherdil.game.night

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldSoundRouteTest {
    private val tick = 33_333_334L
    private val block = ShortArray(3200)

    /** Script only the incoming report. Warning lifetime and projection belong to the mission. */
    private fun incoming(mix: FieldMix, lens: ChaseCamera): NightSession {
        val post = chowki7()
        val scenario = post.scenario.copy(soldier = Vec2(15.0, 183.0), foes = listOf(
            ScenarioFoe(101L, FoeKind.NISHANCHI, Vec2(145.0, 183.0))))
        val rules = Rules.EMPTY.with(Stage.DAMAGE) { world ->
            val foe = world.foes.single()
            world.visible += foe.id
            foe.stance = Stance.CROUCH
            if (world.tick == 0L) {
                world.events += Tell(foe.id, Act.SHOT, foe.pos, .5)
                world.events += Event.Shot(foe.id, foe.kind.weapon, foe.pos, world.soldier.pos, world.soldier.id)
            }
        }
        return NightSession(Attempt(post.copy(scenario = scenario), rules, 7L)).apply {
            sound = { game -> mix.observe(game.world, lens.yawDegrees, game.warnings) }
            frame(0L)
        }
    }

    @Test fun mutingDoesNotMoveTheEdgeRingOrItsExpiryByOneTick() {
        fun run(enabled: Boolean): List<ThreatMark> {
            val starts = ArrayList<SoundStart>()
            val mix = FieldMix { starts.add(it) }.apply { prepare(); enable(enabled) }
            val lens = ChaseCamera().apply { resize(1280, 720); turn(270.0 - yawDegrees, .0) }
            val game = incoming(mix, lens)
            var signal = false
            val marks = (1..34).map { i ->
                if (i == 8) lens.turn(180.0, .0)
                assertEquals(1, game.frame(tick * i))
                val w = game.world
                lens.follow(w)
                val foe = w.foes.single()
                val p = lens.projectFigure(foe)
                mix.render(block)
                signal = signal || block.any { it.toInt() != 0 }
                threatMark(p.depth > .0 && p.x in 0f..1280f && p.y in 0f..720f, foe.id in game.warnings) {
                    lens.figureHeight(foe, 1f)
                }
            }
            assertEquals(enabled, signal)
            if (enabled) {
                val warning = starts.single { it.id == CombatCue.WARN }
                assertEquals(1L, warning.tick)
                assertEquals(0L, warning.frame)
            } else assertTrue(starts.isEmpty())
            return marks
        }
        val on = run(true)
        assertEquals(List(7) { ThreatMark.EDGE } + List(23) { ThreatMark.RING } + List(4) { ThreatMark.NONE }, on)
        assertEquals(on, run(false))
    }

    @Test fun checkpointRetryDropsTheQueuedMountainReturnBeforeTheNextSimulatedTick() {
        val mix = FieldMix().apply { prepare(); enable(true) }
        val session = incoming(mix, ChaseCamera())
        session.frame(tick)
        assertTrue(mix.playing >= 2)
        session.world.status = Status.LOST
        session.retry()
        assertEquals(0, mix.playing)
        mix.render(block)
        assertTrue(block.all { it.toInt() == 0 })
    }

    @Test fun shoulderAndScopedViewHaveTheSameDistantGainAndSamples() {
        val lane = Scenario("range", Size(380.0, 200.0), Vec2(36.0, 95.0),
            foes = listOf(ScenarioFoe(30L, FoeKind.NISHANCHI, Vec2(236.0, 95.0)))).world(7L)
        val foe = lane.foes.single()
        val man = lane.soldier
        man[Slot.LONG0] = Gun(43L, Weapon.SNIPER)
        man.hand = Slot.LONG0
        val camera = ChaseCamera().apply {
            resize(1280, 720)
            turn(90.0 - yawDegrees, .0)
            follow(lane)
        }
        val wide = camera.fov
        // Exercise the full 6x assistance ceiling with a separate short focal
        // length. The default 46 degree shoulder view needs less at 200 m.
        val short = FieldOptic()
        val starts = mutableListOf<SoundStart>()
        fun report(active: Boolean): ShortArray {
            repeat(10) {
                Rules.EMPTY.step(lane, Input())
                lane.visible += foe.id
                man.aim.target = if (active) foe.id else null
                camera.follow(lane)
                short.observe(lane, 1.0, .0, 2.0, 5.5, 480.0, 1280.0, false)
            }
            if (active) assertTrue(camera.fov < wide / 3) else assertEquals(wide, camera.fov, .00001)
            assertEquals(if (active) 6.0 else 1.0, short.gain, .00001)
            lane.events += Event.Shot(foe.id, Weapon.SNIPER, foe.pos, man.pos, man.id)
            val sound = FieldMix { if (!it.echo) starts.add(it) }.apply { prepare(); enable(true) }
            sound.observe(lane, camera.yawDegrees, emptySet())
            return ShortArray(3200).also { sound.render(it) }
        }
        val normal = report(false)
        assertTrue(normal.any { it.toInt() != 0 })
        assertArrayEquals(normal, report(true))
        assertEquals(2, starts.size)
        assertEquals(starts.first().gain, starts.last().gain, .0)
    }
}
