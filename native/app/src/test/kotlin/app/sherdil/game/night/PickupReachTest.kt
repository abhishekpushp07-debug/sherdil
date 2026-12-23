package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Event
import app.sherdil.rules.Vec2
import app.sherdil.rules.offeredItem
import org.junit.Assert.*
import org.junit.Test

class PickupReachTest {
    private fun at(x: Double, y: Double): NightSession {
        val post = chowki7().withArmouryDoor()
        val placed = post.copy(scenario = post.scenario.copy(soldier = Vec2(x, y)))
        return NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L)).apply {
            frame(0L)
        }
    }

    @Test fun uthaoAppearsOnlyNearLootAndStaysInThumbReach() {
        // Painkiller #325 is alone at (77.5, 149.2) on the south slope.
        val far = at(79.501, 149.2)
        val edge = at(79.5, 149.2)
        assertNull(offeredItem(far.world))
        assertNull(far.fieldPrompt())
        assertEquals(325L, offeredItem(edge.world)?.id)
        assertEquals(325L, edge.view.button)
        for ((w, h) in listOf(1440f to 720f, 1280f to 720f, 720f to 720f, 720f to 829f)) {
            val controls = FieldControls(w, h)
            val button = controls.use
            assertTrue(w - button.x in 0f..560f && h - button.y in 0f..480f)
            assertNull(controls.buttonAt(button.x, button.y, far))
            assertEquals(Control.USE, controls.buttonAt(button.x, button.y, edge))
        }
        assertEquals("Painkiller", edge.fieldPrompt())
        edge.use(true)
        edge.use(false)
        assertEquals(1, edge.frame(33_333_334L))
        assertEquals(325L, edge.world.controls.take)
        assertTrue(Event.Picked("painkiller", 1) in edge.world.events)
        assertNull(edge.fieldPrompt())
        assertNull(edge.view.button)
    }

    @Test fun aPressBetweenTwoItemsTakesOnlyTheNamedOffer() {
        val game = at(62.25, 105.0)
        assertEquals(318L, offeredItem(game.world)?.id)
        assertEquals("Hand grenade", game.fieldPrompt())
        // Both are 0.75 m away. Walking west takes him nearer the rounds during his press.
        game.move(-.6, .0, .0)
        game.use(true)
        game.frame(33_333_334L)
        assertTrue(game.world.soldier.pos.x < 62.25)
        assertEquals(318L, game.world.controls.take)
        assertTrue(Event.Picked("frag", 1) in game.world.events)
        assertEquals(319L, offeredItem(game.world)?.id)
        assertEquals("9mm Ball", game.fieldPrompt())
        game.frame(66_666_668L)
        game.use(false)
        game.frame(100_000_002L)
        assertNull(game.world.controls.take)
        assertEquals(319L, game.view.button)
        assertEquals(20, game.world.items.single { it.id == 319L }.count)
    }

    @Test fun automaticRoundsDoNotOfferATapAndOtherSuppliesHaveDistinctNames() {
        val walk = at(51.0, 98.0)
        assertNull(offeredItem(walk.world))
        assertNull(walk.fieldPrompt())
        walk.frame(33_333_334L)
        assertTrue(Event.Picked("ammo_5.56_ball", 24) in walk.world.events)
        assertEquals("9mm Subsonic", at(108.0, 119.4).fieldPrompt())
        // Smoke grenade at 24 units, rounded up across Roboto and Roboto Flex Medium.
        val width = 170f * FieldLabel.promptSize / 24f
        val button = FieldControls(720f, 720f).use
        assertTrue(width * AmmoText.fit(width) + 2 * 16f <= button.right - button.left)
        assertEquals("7.62 Ball", at(95.0, 113.8).fieldPrompt())
        assertEquals("Smoke grenade", at(36.5, 102.5).fieldPrompt())
        assertEquals("Flask of tea", at(47.8, 91.0).fieldPrompt())
    }

    @Test fun aLooseGunUsesTheSameNameAsTheSwapPanel() {
        val post = chowki7().withArmouryDoor()
        val pieces = post.scenario.items.map { if (it.id == 316L) it.copy(itemId = "smg") else it }
        val placed = post.copy(scenario = post.scenario.copy(soldier = Vec2(102.0, 103.8), items = pieces))
        val game = NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor().withSignalStair(), 7L))
        val gun = checkNotNull(offeredItem(game.world)?.gun)
        assertEquals(gun.weapon.fieldName, game.fieldPrompt())
    }
}
