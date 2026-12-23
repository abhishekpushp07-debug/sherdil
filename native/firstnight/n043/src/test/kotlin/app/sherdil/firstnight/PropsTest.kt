package app.sherdil.firstnight

import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PropsTest {
    private fun Played.checkRadio(carried: Boolean) = with(world.props()) {
        assertEquals(carried, radioCarried)
        assertEquals(if (carried) null else night.radioAt, radioOnGround)
    }

    @Test
    fun `Radio · it leaves the ground on the tick it is in his hands, and he keeps it to the end and after a retry`() {
        val before = Played()
        assertEquals(null to false, before.world.props().let { it.radioOnGround to it.radioCarried }, "The scout still has it")

        val night = collecting { it.checkRadio(carried = false) }
        assertTrue(night.night.radioAt != null)
        night.checkRadio(carried = false)
        night.step(Input(take = ChowkiId.RADIO))
        night.checkRadio(carried = false)
        night.step()
        assertEquals("chowki7_mark", night.night.step?.id)
        night.checkRadio(carried = true)

        night.man.hp = 0.0
        night.step()
        night.attempt.retry()
        night.checkRadio(carried = true)
        night.toTheFire()
        repeat(90) {
            night.hold(ChowkiId.FIRE, 1)
            night.checkRadio(carried = true)
        }
        assertEquals(Status.WON, night.world.status)
    }

    @Test
    fun `Marker · it stands at the foot of the stair until he is up, then at the fire, and does not move when he turns`() {
        var watch: (World) -> Unit = {}
        val night = collecting(Rules.BASE.with(Stage.END) { watch(it) })
        night.take(ChowkiId.RADIO)
        fun marker() = night.attempt.view().target
        val foot = night.night.defend.hut.foot
        val fire = night.night.mark.at
        fun turn(expected: Vec2) = repeat(16) {
            val way = it * PI / 8
            // Too weak a push to walk.
            night.step(Input(mx = 0.05 * sin(way), my = 0.05 * cos(way)))
            night.man.heading = way
            assertEquals(expected, marker())
        }
        turn(foot)
        // Every tick of the climb shows one of the two, and which one depends only on the floor.
        val seen = mutableListOf<Vec2?>()
        watch = { world ->
            val target = world.nightView().target
            assertEquals(if (Night.of(world).floor == Floor.ROOF) fire else foot, target)
            seen += target
        }
        night.toTheFire()
        assertEquals(listOf<Vec2?>(foot, fire), seen.distinct())
        turn(fire)
    }

    @Test
    fun `Fire · his movement follows the hold, and the flame is there on the winning tick and not before`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        assertEquals(0.0, night.world.props().lighting)
        night.toTheFire()
        for (tick in 1..60) {
            night.hold(ChowkiId.FIRE, 1)
            assertEquals(tick / 90.0, night.world.props().lighting, 1e-9)
        }
        night.step()
        assertEquals(0.0, night.world.props().lighting, "He let go")
        for (tick in 1..90) {
            assertFalse(night.world.props().flame)
            night.hold(ChowkiId.FIRE, 1)
            assertEquals(tick / 90.0, night.world.props().lighting, 1e-9)
        }
        assertEquals(Status.WON, night.world.status)
        assertTrue(night.world.props().flame)
        assertNull(night.attempt.view().target)
    }

    @Test
    fun `Fire · a man who falls during the hold no longer lights it`() {
        val night = collecting()
        night.take(ChowkiId.RADIO)
        night.toTheFire()
        night.hold(ChowkiId.FIRE, 89)
        // He would have lit it on this tick.
        night.man.hp = 0.0
        night.hold(ChowkiId.FIRE, 1)
        assertEquals(Status.LOST, night.world.status)
        assertEquals(0.0, night.world.props().lighting)
        assertFalse(night.world.props().flame)
    }

    @Test
    fun `Fire · placing a device or taking the radio is not the lighting movement`() {
        val night = Played().prepared()
        repeat(60) {
            night.hold(ChowkiId.SOUTH_SPOT, 1)
            assertEquals(0.0, night.world.props().lighting)
        }
        assertEquals(1, night.man.devices)
    }
}
