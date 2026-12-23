package app.sherdil.firstnight

import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Soldier
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.applyHit
import app.sherdil.rules.carriedWeight
import app.sherdil.rules.guard
import app.sherdil.rules.packCapacity
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** From the end of the defence to the fire, played on the real map. */
class LastStepsPlayedTest {
    private fun Soldier.kit() = listOf(bag.map { it.itemId to it.count }, Calibre.entries.map { ammo[it] }, gun?.rounds, vest, helmet, pack)

    private val beside = Vec2(77.5, 107.0)

    /** The scout has come as far as the snowbank and falls there during the defence. */
    private fun scoutFalls(night: Played) {
        while (night.world.foe(ChowkiId.SCOUT) == null) night.step()
        with(night.world.foe(ChowkiId.SCOUT)!!) {
            pos = beside
            hp = 0.0
        }
        night.step()
    }

    /** Both devices are down, the scout has fallen beside the snowbank and the post is safe. */
    private fun collecting(rules: Rules = Rules.BASE, waiting: Input = Input(), during: (Played) -> Unit = {}) = Played(rules = rules).prepared().also { night ->
        night.hold(ChowkiId.SOUTH_SPOT, 60)
        night.toEastSpot()
        night.hold(ChowkiId.EAST_SPOT, 60)
        scoutFalls(night)
        night.walk(Vec2(89.2, 113.0), Vec2(78.7, 113.0), Vec2(77.5, 108.0))
        during(night)
        night.waitForTheEnd(waiting)
    }

    @Test
    fun `Collect · the end of the defence is told once and takes nothing from him`() {
        var kit = emptyList<Any?>()
        val night = collecting { kit = it.man.kit() }
        val began = checkNotNull(night.night.pressure)
        night.hold(null, 300)
        assertEquals(listOf(began + 6300), night.ticksOf(NightEvent.StepDone("chowki7_defend")))
        assertEquals("chowki7_collect", night.night.step?.id)
        assertEquals(kit, night.man.kit())
    }

    @Test
    fun `Clue · seeing the radio early skips nothing, and it can be taken when the post is safe`() {
        val night = collecting { early ->
            early.take(ChowkiId.RADIO)
            early.take(ChowkiId.RADIO)
            assertEquals(1, early.ticksOf(NightEvent.ClueSeen).size)
            assertEquals("chowki7_defend", early.night.step?.id)
            assertFalse(early.night.radioHeld)
        }
        assertEquals(beside, night.night.radioAt)
        assertEquals(ChowkiId.RADIO, night.attempt.view().button)
        night.take(ChowkiId.RADIO)
        assertEquals("chowki7_mark", night.night.step?.id)
    }

    @Test
    fun `Radio · an ordinary one weighs what it weighs, the scout's fits a full bag and weighs nothing`() {
        val night = collecting()
        val man = night.man
        val before = man.carriedWeight
        night.take(night.world.addItem("radio", man.pos))
        assertEquals(before + 2.0, man.carriedWeight, 1e-9)
        assertEquals("chowki7_collect", night.night.step?.id)

        while (man.carriedWeight < packCapacity(man.pack)) addToBag(man, "bandage", 1)
        val full = man.carriedWeight
        assertTrue(full + 2.0 > packCapacity(man.pack))
        val second = night.world.addItem("radio", man.pos)
        night.take(second)
        assertTrue(night.world.items.any { it.id == second }, "A second ordinary radio does not fit")
        night.take(ChowkiId.RADIO)
        assertTrue(night.night.radioHeld)
        assertEquals(full, man.carriedWeight)
    }

    @Test
    fun `Radio · a finger that stays down over the change of step gives one radio and one step`() {
        val night = collecting(waiting = Input(take = ChowkiId.RADIO))
        val kit = night.man.kit()
        night.hold(ChowkiId.RADIO, 200)
        night.hold(null, 1)
        assertEquals("chowki7_collect", night.night.step?.id, "Only a press from this step counts")
        night.hold(ChowkiId.RADIO, 100)
        repeat(3) {
            night.hold(null, 1)
            night.hold(ChowkiId.RADIO, 50)
        }
        assertEquals("chowki7_mark", night.night.step?.id)
        assertEquals(1, night.ticksOf(NightEvent.StepDone("chowki7_collect")).size)
        assertEquals(kit, night.man.kit())
    }

    /** A whole night in which he once falls to this health and shoots so many men from the trench. */
    private fun goals(health: Double, kills: Int): Goals {
        var now: (World) -> Unit = {}
        val night = collecting(Rules.BASE.with(Stage.DAMAGE) { world -> now(world).also { now = {} } }) { night ->
            night.walk(Vec2(78.7, 113.0), Vec2(82.0, 114.6))
            // He goes into cover, then lets go of the button and looks out over it.
            repeat(15) { night.step(Input(aad = true)) }
            repeat(15) { night.step() }
            assertEquals(Guard.PEEKING, night.man.guard)
            repeat(kills) { count ->
                val foe = Foe(900L + count, FoeKind.BANDOOKCHI, Vec2(82.0, 135.0), 1.0, Routine.Stand)
                night.world.foes += foe
                now = { shootAt(it, it.soldier, Weapon.INSAS, foe, chance = 1.0) }
                night.step()
                assertEquals(0.0, foe.hp)
            }
            now = { applyHit(it, Hit(it.soldier.id, 100.0 - health, Cause.FALL, it.soldier.pos, by = null)) }
            night.step()
            assertEquals(health, night.man.hp)
            night.man.hp = 100.0
            night.walk(Vec2(82.0, 113.0), Vec2(77.5, 108.0))
        }
        night.walk(Vec2(77.5, 108.0))
        night.take(ChowkiId.RADIO)
        night.walk(Vec2(78.7, 102.0), Vec2(88.2, 102.0), STAIR_FOOT, Vec2(85.5, 98.0), night.night.mark.at)
        night.hold(ChowkiId.FIRE, 90)
        assertEquals(Status.WON, night.world.status)
        assertEquals(1, night.log.count { it.second == NightEvent.StepDone("chowki7_mark") })
        return checkNotNull(night.attempt.result()).goals
    }

    @Test
    fun `Goals · each goal of a finished night stands by itself`() {
        with(goals(health = 39.0, kills = 5)) { assertEquals(listOf(false, true, false), listOf(healthKept, coverKillsDone, cacheFound)) }
        with(goals(health = 40.0, kills = 4)) { assertEquals(listOf(true, false, false), listOf(healthKept, coverKillsDone, cacheFound)) }
    }

    @Test
    fun `Goals · one press on the hidden crate with a full bag is a discovery, and the thing stays there`() {
        val night = Played()
        while (night.man.carriedWeight < packCapacity(night.man.pack)) addToBag(night.man, "bandage", 1)
        night.walk(Vec2(100.0, 126.0), Vec2(112.5, 121.0))
        val hidden = night.world.items.single { it.itemId == "att_suppressor" }
        assertFalse(night.attempt.view().goals.cacheFound, "He has only come near")
        val before = listOf(hidden.id, hidden.pos, hidden.count)
        assertEquals(hidden.id, night.attempt.view().button)
        repeat(2) {
            night.take(hidden.id)
            assertTrue(night.attempt.view().goals.cacheFound)
            val still = night.world.items.single { it.itemId == "att_suppressor" }
            assertEquals(before, listOf(still.id, still.pos, still.count))
        }
        assertEquals(2, night.log.count { it.second is Event.PackRefused })
    }
}
