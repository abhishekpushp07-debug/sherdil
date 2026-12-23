package app.sherdil.game.night

import app.sherdil.ai.senses.Senses
import app.sherdil.ai.senses.SensesCodec
import app.sherdil.ai.senses.withSenses
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import app.sherdil.save.SaveWriter
import org.junit.Assert.*
import org.junit.Test

class AwarenessEyeTest {
    // The fingerprint deliberately omits empty records. The save codec includes them.
    private fun saved(senses: Senses) = SaveWriter().apply { SensesCodec.write(senses, this) }.done()

    @Test fun drawingAfterReinforcementsArriveNeverCreatesASavedMemory() {
        val game = NightSession()
        game.frame(0L)
        game.frame(33_333_334L)
        val world = game.world
        val senses = Senses.of(world)
        senses[world.foes.first()].aware = 25.0
        world.addFoe(FoeKind.PEHREDAR, Vec2(15.0, 183.0))
        val before = saved(senses)
        val fingerprint = world.fingerprint()
        val eye = AwarenessEye()
        repeat(3) { eye.read(world) }
        assertEquals(fingerprint, world.fingerprint())
        assertArrayEquals(before, saved(senses))
        assertEquals(.25, eye.fill, 1e-12)
    }

    @Test fun aLateArrivalOnlyGetsARecordDuringSensingAndRetryDropsTheReferences() {
        var guard = -1L
        lateinit var before: ByteArray
        val rules = NIGHT_RULES.withArmouryDoor().withSignalStair().with(Stage.END) { world ->
            when (world.tick) {
                2L -> {
                    guard = world.addFoe(FoeKind.PEHREDAR, Vec2(15.0, 183.0))
                    before = saved(Senses.of(world))
                }
                3L -> Senses.of(world)[guard].aware = 60.0
                4L -> Senses.of(world)[guard].aware = 100.0
                else -> Unit
            }
        }
        val game = NightSession(Attempt(chowki7().withArmouryDoor(), rules, 7L))
        val step = 33_333_334L
        game.frame(0L)
        repeat(3) { assertEquals(1, game.frame((it + 1) * step)) }
        repeat(8) {
            assertEquals(0, game.frame(3 * step + it + 1))
            assertEquals(AwarenessEye.State.HIDDEN, game.eye.state)
            assertArrayEquals(before, saved(Senses.of(game.world)))
        }
        game.frame(4 * step)
        assertEquals(.6, game.eye.fill, 1e-12)
        game.frame(5 * step)
        assertEquals(AwarenessEye.State.SEEN, game.eye.state)
        game.world.status = Status.LOST
        game.retry()
        assertEquals(AwarenessEye.State.HIDDEN, game.eye.state)
    }

    @Test fun `Hud · eye shows hidden, noticed, seen`() {
        val world = NightSession().world
        val eye = AwarenessEye()
        fun expect(state: AwarenessEye.State, fill: Double) {
            val before = world.fingerprint()
            eye.read(world)
            assertEquals(state, eye.state)
            assertEquals(fill, eye.fill, 1e-12)
            assertEquals(before, world.fingerprint())
        }

        world.addFoe(FoeKind.PEHREDAR, Vec2(15.0, 183.0))
        val (a, b, c) = world.foes
        val senses = Senses.of(world)
        for (foe in world.foes) senses[foe].aware = 0.0
        expect(AwarenessEye.State.HIDDEN, 0.0)
        senses[a].aware = 21.0
        senses[b].aware = 60.0
        senses[c].aware = 35.0
        expect(AwarenessEye.State.NOTICED, .6)
        senses[a].aware = 99.999
        expect(AwarenessEye.State.NOTICED, .99999)
        senses[a].aware = 100.0
        expect(AwarenessEye.State.SEEN, 1.0)
        a.surrendered = true
        b.hp = 0.0
        expect(AwarenessEye.State.NOTICED, .35)
        senses[c].aware = 0.0
        expect(AwarenessEye.State.HIDDEN, 0.0)
    }

    @Test fun aGuardStartsFillingTheEyeBeforeTheFirstWarning() {
        val guard = ScenarioFoe(3L, FoeKind.PEHREDAR, Vec2(50.0, 60.0))
        val world = Scenario("eye", Size(100.0, 100.0), Vec2(50.0, 50.0), foes = listOf(guard)).world(7L)
        val rules = Rules.BASE.withSenses()
        val eye = AwarenessEye()
        val before = world.fingerprint()
        eye.read(world)
        assertEquals(before, world.fingerprint())
        assertEquals(AwarenessEye.State.HIDDEN, eye.state)
        repeat(12) { tick ->
            rules.step(world, Input(holdFire = true))
            val senses = Senses.of(world)
            if (tick == 0) assertTrue(senses.threats.isEmpty())
            assertTrue(senses[guard.id].seesNow)
            eye.read(world)
            // At ten metres a stationary standing soldier is noticed in 0.4 s.
            assertEquals((tick + 1) / 12.0, eye.fill, 1e-12)
            val expected = if (tick == 11) AwarenessEye.State.SEEN else AwarenessEye.State.NOTICED
            assertEquals(expected, eye.state)
        }
    }

    @Test fun theEyeStaysClearOfHealthStaminaSwapWarningsAndTheObjective() = with(AwarenessEye) {
        assertTrue(width >= 41f && height >= 41f)
        assertTrue(top > 76f && top + height < 124f)
        assertTrue(top + height < 147f - 18f - 2f)
        for (w in listOf(720f, 864f, 979f, 980f, 1149f, 1150f, 1280f, 1440f)) {
            val switch = ammoPanel(w, 720f)
            assertTrue(switch.swapY > top + height || switch.swapX + 155f < left(w))
            assertTrue(w - 235f + staminaWidth < left(w))
            assertTrue(left(w) + width <= w - 20f)
        }
    }
}
