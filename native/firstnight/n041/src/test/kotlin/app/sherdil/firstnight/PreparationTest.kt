package app.sherdil.firstnight

import app.sherdil.rules.Calibre
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Soldier
import app.sherdil.rules.Vec2
import app.sherdil.rules.addToBag
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.packCapacity
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The way from the slope to the first attack, played on the real map. */
class PreparationTest {
    private fun Item.record() = listOf(id, itemId, pos, count)

    private fun Soldier.kit() = listOf(bag.map { it.itemId to it.count }, Calibre.entries.map { ammo[it] }, gun?.rounds, vest, helmet, pack)

    /** The first group, the second and the one that comes at once but waits in the west. */
    private val groups = (chowki7().steps[2] as Step.Defend).probes.map { probe -> probe.men.map { it.id } }

    @Test
    fun `Supplies · two starts lay out the same 26 things, and taking one leaves the other night alone`() {
        val first = Played(seed = 1)
        val second = Played(seed = 2)
        val laid = first.world.items.map { it.record() }
        assertEquals(26, laid.map { it[0] }.toSet().size)
        assertEquals(laid, second.world.items.map { it.record() })
        first.toTrenchPack()
        first.take(300)
        assertEquals(laid.filter { it[0] != 300L }, first.world.items.map { it.record() })
        assertEquals(laid, Played(seed = 1).world.items.map { it.record() })
    }

    @Test
    fun `Bag · a full bag leaves the device where it lies, and after the pack the same press takes it once`() {
        val night = Played()
        while (night.man.carriedWeight + 10.0 <= packCapacity(0)) addToBag(night.man, "frag", 1)
        val device = night.world.items.first { it.id == 303L }.record()
        night.toTrenchPack()
        night.toArmouryDoor()
        night.walk(Vec2(54.3, 97.5))
        night.hold(303, 1)
        assertTrue(night.world.events.any { it is Event.PackRefused })
        night.hold(303, 30)
        assertEquals(0, night.man.devices)
        assertEquals(device, night.world.items.first { it.id == 303L }.record())

        night.walk(Vec2(54.3, 91.0), Vec2(59.5, 91.0), Vec2(59.5, 101.5), Vec2(77.5, 102.0), Vec2(77.5, 105.0), Vec2(75.5, 113.8))
        night.take(300)
        assertEquals(1, night.man.pack)
        night.toArmouryDoor()
        night.walk(Vec2(54.3, 97.5))
        night.hold(303, 30)
        night.hold(null, 1)
        night.take(303)
        assertEquals(1, night.man.devices)
        assertFalse(night.world.items.any { it.id == 303L })
    }

    @Test
    fun `Arrival · 3_01 m from the marker is not there yet, 3 m is, and nothing he carries changes`() {
        val night = Played()
        night.toTrenchPack()
        night.toArmouryDoor()
        assertEquals("chowki7_reach", night.night.step?.id)
        val kit = night.man.kit()
        night.man.pos = ARMOURY + Vec2(0.0, -3.01)
        night.step()
        assertEquals("chowki7_reach", night.night.step?.id)
        night.man.pos = ARMOURY + Vec2(0.0, -3.0)
        night.step()
        assertEquals("chowki7_plant", night.night.step?.id)
        assertEquals(kit, night.man.kit())
    }

    @Test
    fun `Placement · a push after 59 ticks costs him the time and nothing else`() {
        val night = Played().prepared()
        val spot = ChowkiId.WEST_SPOT
        night.hold(spot, 59)
        assertEquals(59, night.night.heldTicks)
        night.step(Input(take = spot, mx = 1.0))
        assertEquals(0, night.night.heldTicks)
        assertEquals(2, night.man.devices)
        night.hold(spot, 59)
        assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY) to 2, night.night.spots to night.man.devices)
        night.hold(spot, 1)
        assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY) to 1, night.night.spots to night.man.devices)
    }

    /** Plays from the armoury to one minute after the attack began, with the last placement at this tick after his arrival, and checks every tick. */
    private fun clocked(lastPlacement: Int): Played {
        val night = Played().prepared()
        val arrived = checkNotNull(night.night.arrived)
        night.hold(ChowkiId.WEST_SPOT, 60)
        night.toEastSpot()
        night.waitUntil(arrived + lastPlacement - 59)
        night.hold(ChowkiId.EAST_SPOT, 59)
        assertEquals(SpotState.EMPTY, night.night.spots[1])
        night.hold(ChowkiId.EAST_SPOT, 1)
        assertTrue(night.night.ready)
        val began = arrived + minOf(lastPlacement, 1800)
        assertEquals(began, night.night.pressure)
        night.waitUntil(began + 1900)
        assertEquals(listOf(began), night.ticksOf(NightEvent.FlareUp))
        assertEquals(listOf(began), night.ticksOf(NightEvent.StepDone("chowki7_plant")))
        val entered = night.log.mapNotNull { (_, event) -> (event as? NightEvent.Entered)?.foe }
        assertEquals(groups[0] + groups[2], entered.sorted(), "The second group is not due yet, and nobody comes twice")
        return night
    }

    @Test
    fun `Clock · both devices down at 42 s start the first group and the defence on that tick`() {
        val night = clocked(lastPlacement = 42 * 30)
        val began = checkNotNull(night.night.pressure)
        for (man in groups[0]) assertEquals(listOf(began), night.ticksOf(NightEvent.Entered(man)))
        night.waitUntil(began + 6300)
        assertEquals("chowki7_defend", night.night.step?.id)
        night.step()
        assertEquals(listOf(began + 6300), night.ticksOf(NightEvent.StepDone("chowki7_defend")))
    }

    @Test
    fun `Clock · an early, a last moment and a late placement each start one attack and lose no device`() {
        for (tick in listOf(1500, 1799, 1800, 1801, 2400)) {
            val night = clocked(tick)
            assertEquals(0, night.man.devices, "Placed at $tick")
            assertEquals(2, night.night.spots.count { it != SpotState.EMPTY })
            assertEquals(0, night.world.items.count { it.itemId == DEVICE })
            assertEquals(2, night.ticksOf(NightEvent.DevicePlaced(1)).size + night.ticksOf(NightEvent.DevicePlaced(2)).size)
        }
    }

    @Test
    fun `Device · a second crossing and a restored night set off nothing more`() {
        val night = Played().prepared()
        val spot = night.night.plant.spots[0]
        night.hold(spot.id, 60)
        fun cross(id: Long) {
            night.world.foes += Foe(id, FoeKind.BANDOOKCHI, spot.at + Vec2(-2.5, -4.33), 100.0, Routine.Stand)
            night.hold(null, 5)
        }
        cross(900)
        assertEquals(0.0, night.world.foe(900)?.hp)
        val restored = night.world.copy()
        cross(901)
        assertEquals(1, night.ticksOf(NightEvent.DeviceFired(spot.id)).size)
        assertEquals(100.0, night.world.foe(901)?.hp)

        restored.foes += Foe(902, FoeKind.BANDOOKCHI, spot.at + Vec2(-2.5, -4.33), 100.0, Routine.Stand)
        val rules = Rules.BASE.withMission()
        repeat(5) {
            rules.step(restored, Input(holdFire = true))
            assertFalse(NightEvent.DeviceFired(spot.id) in restored.events)
        }
        assertEquals(100.0, restored.foe(902)?.hp)
    }
}
