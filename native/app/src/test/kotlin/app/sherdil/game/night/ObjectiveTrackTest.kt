package app.sherdil.game.night

import app.sherdil.firstnight.*
import app.sherdil.rules.Item
import app.sherdil.rules.Rules
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.fingerprint
import org.junit.Assert.*
import org.junit.Test

class ObjectiveTrackTest {
    @Test fun `Hud · objective shows step and distance`() {
        val game = NightSession()
        val east = Vec2(140.0, 50.0)
        val view = game.view.copy(target = east, metres = 120.0)
        val goal = fieldObjective(view, Floor.OUTSIDE, 0.0)
        assertEquals(120, goal.metresFrom(Vec2(20.0, 50.0)))
        assertEquals(100, goal.metresFrom(Vec2(40.0, 50.0)))
        assertEquals(101, goal.metresFrom(Vec2(39.5, 50.0)))
        assertEquals(100, goal.metresFrom(Vec2(39.501, 50.0)))
    }

    @Test fun aStaleSupplyNeverOverridesAnActivePlacementOrACompletedDefence() {
        val game = NightSession()
        val night = Night.of(game.world)
        val spot = night.plant.spots.first().at
        val kit = Item(303L, DEVICE, Vec2(54.0, 98.8), 1)
        val ready = game.view.copy(step = night.plant, devices = 1, target = spot)
        val plant = fieldObjective(ready, Floor.OUTSIDE, 0.0, kit)
        assertEquals("Plant the claymores", plant.title)
        assertEquals(spot, plant.at)
        val late = ready.copy(step = night.defend)
        assertEquals("Finish planting", fieldObjective(late, Floor.OUTSIDE, 0.0, kit).title)
        val empty = late.copy(devices = 0)
        assertEquals("Find a claymore", fieldObjective(empty, Floor.OUTSIDE, 0.0, kit).title)
        val armed = empty.copy(spots = empty.spots.map { SpotState.ARMED }, target = null)
        val defend = fieldObjective(armed, Floor.OUTSIDE, 0.0, kit)
        assertEquals("Hold the signal hut", defend.title)
        assertNull(defend.metresFrom(spot))
    }

    @Test fun allFiveObjectivesFollowTheMissionFromFirstStepToTheLastSignalTick() {
        val post = chowki7()
        // Keep the actual hut, stair, rooftop and five keys. Put the early work beside
        // the foot of the stair so this HUD check needs no scripted travel or combat.
        val foot = STAIR_FOOT
        val supply = Vec2(foot.x + .8, foot.y)
        val compact = post.copy(
            scenario = post.scenario.copy(soldier = foot, items = post.scenario.items.map {
                if (it.id == 303L) it.copy(pos = supply) else it
            }),
            steps = post.steps.map { step ->
                when (step) {
                    is Step.Reach -> step.copy(at = foot)
                    is Step.Plant -> step.copy(spots = listOf(step.spots.first().copy(at = foot)))
                    is Step.Defend -> step.copy(seconds = 1, probes = step.probes.map { group ->
                        group.copy(men = group.men.map { if (it.id == ChowkiId.SCOUT) it.copy(pos = foot) else it })
                    })
                    else -> step
                }
            },
        )
        val game = NightSession(Attempt(compact, Rules.BASE.withSignalStair(), 7L))
        val world = game.world
        game.frame(0L)
        fun tick(n: Int = 1) = repeat(n) {
            assertEquals(1, game.frame((world.tick + 1) * 33_333_334L))
        }
        fun expect(number: Int, title: String, at: Vec2?, metres: Int?) {
            val before = world.fingerprint()
            val goal = requireNotNull(game.currentObjective())
            assertEquals(post.steps[number - 1].id, goal.key)
            assertEquals("0$number", goal.number)
            assertEquals(title, goal.title)
            assertEquals(at, goal.at)
            assertEquals(metres, goal.metresFrom(world.soldier.pos))
            assertEquals(before, world.fingerprint())
        }
        expect(1, "Reach the armoury", foot, 0)
        tick()
        expect(2, "Pick up claymores", supply, 1)
        game.use(true)
        tick()
        game.use(false)
        tick()
        expect(2, "Plant the claymores", foot, 0)
        game.use(true)
        tick(60)
        game.use(false)
        expect(3, "Hold the signal hut", null, null)
        tick(31)
        expect(4, "Recover the radio", foot, 0)
        game.use(true)
        tick()
        expect(4, "Recover the radio", foot, 0)
        game.use(false)
        tick()
        expect(5, "Reach the roof", foot, 0)
        val fire = Night.of(world).mark.at
        game.move(-.85, 0.0, 0.0)
        tick(30)
        expect(5, "Reach the roof", fire, 5)
        tick(30)
        expect(5, "Light the signal", fire, 4)
        tick(11)
        game.move(0.0, .85, 0.0)
        tick(16)
        game.move(0.0, 0.0, 0.0)
        assertEquals(ChowkiId.FIRE, game.view.button)
        game.use(true)
        tick(89)
        expect(5, "Light the signal", fire, 2)
        tick()
        assertEquals(Status.WON, world.status)
        assertNull(game.currentObjective())
    }
}
