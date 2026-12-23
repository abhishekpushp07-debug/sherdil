package app.sherdil.game.night

import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Floor
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.*
import org.junit.Assert.*
import org.junit.Test

class FieldReadoutTest {
    private fun at(position: Vec2): NightSession {
        val post = chowki7().withArmouryDoor()
        val placed = post.copy(scenario = post.scenario.copy(soldier = position))
        return NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor(), 7L))
    }

    @Test fun onlyAnInReachPressRevealsTheContentsEvenWhenThePackIsFull() {
        val outside = at(Vec2(112.5, 121.5))
        assertNull(outside.view.button)
        assertNull(outside.fieldPrompt())
        val goal = fieldObjective(outside.view, Floor.OUTSIDE, 0.0)
        assertEquals("Reach the armoury", goal.title)

        val game = at(Vec2(112.5, 121.0))
        val man = game.world.soldier
        while (man.carriedWeight < packCapacity(man.pack)) check(addToBag(man, "bandage", 1) == 0)
        game.frame(0L)
        game.frame(33_333_334L)
        assertEquals(310L, game.view.button)
        assertEquals("Search", game.fieldPrompt())
        assertFalse(game.view.goals.cacheFound)
        assertEquals(goal, fieldObjective(game.view, Floor.OUTSIDE, 0.0))

        game.use(true)
        game.use(false)
        game.frame(100_000_000L)
        assertTrue(game.view.goals.cacheFound)
        assertEquals(310L, game.view.button)
        assertEquals("Suppressor", game.fieldPrompt())
        assertEquals(goal, fieldObjective(game.view, Floor.OUTSIDE, 0.0))
        assertEquals("Take AK", at(Vec2(102.0, 103.8)).fieldPrompt())
    }

    @Test fun roundsFollowTheGunAndDoNotCountASecondCalibreAsReserve() {
        val man = NightSession().world.soldier
        val first = man.readAmmo(0)
        assertEquals(20, first.rounds)
        assertEquals(40, first.spare)
        assertEquals("5.56", first.calibre)
        assertEquals("Ball", first.kind)
        man[Slot.LONG1] = Gun(501L, Weapon.AK, 13).also { it.ammoType = "tracer" }
        man.hand = Slot.LONG1
        val second = man.readAmmo(0)
        assertEquals("7.62", second.calibre)
        assertEquals("Tracer", second.kind)
        assertEquals(13, second.rounds)
        assertEquals(0, second.spare)
        assertFalse(second.low)
        man[Slot.LONG1] = null
        assertEquals(0, man.readAmmo(0).rounds)
        assertFalse(man.readAmmo(0).pulse)
    }

    @Test fun aQuarterStartsASlowWarningAndReloadCancelsIt() {
        val man = NightSession().world.soldier
        val gun = requireNotNull(man.gun)
        gun.rounds = 6
        assertFalse(man.readAmmo(1).low)
        gun.rounds = 5
        assertTrue(man.readAmmo(0).pulse)
        assertFalse(man.readAmmo(16).pulse)
        assertTrue(man.readAmmo(16).low)
        assertTrue(man.readAmmo(30).pulse)
        gun.rounds = gun.weapon.magazine
        assertFalse(man.readAmmo(31).pulse)
    }
}
