package app.sherdil.firstnight

import app.sherdil.rules.FoeKind
import app.sherdil.rules.Routine
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** A save and a log carry this number, so an edited mission is told apart from a damaged file. */
class ContentTest {
    private val aside = Vec2(0.5, 0.0)

    private inline fun <reified S : Step> Mission.change(change: (S) -> Step) = copy(steps = steps.map { if (it is S) change(it) else it })

    private fun Mission.changeGroup(change: (Probe) -> Probe) = change<Step.Defend> { it.copy(probes = listOf(change(it.probes[0])) + it.probes.drop(1)) }

    private fun Mission.changeMan(change: (ScenarioFoe) -> ScenarioFoe) =
        changeGroup { it.copy(men = listOf(change(it.men[0])) + it.men.drop(1)) }

    private fun Mission.changeSpot(change: (Spot) -> Spot) = change<Step.Plant> { it.copy(spots = listOf(change(it.spots[0])) + it.spots.drop(1)) }

    @Test
    fun `Content · the same mission built twice has the same number`() {
        assertEquals(chowki7().content, chowki7().content)
    }

    @Test
    fun `Content · whatever the author changes in the steps changes the number`() {
        val changes = mapOf<String, Mission.() -> Mission>(
            "the armoury" to { change<Step.Reach> { it.copy(at = it.at + aside) } },
            "the name of a step" to { change<Step.Reach> { it.copy(id = "reach2") } },
            "a step left out" to { copy(steps = steps.dropLast(1)) },
            "the order of the steps" to { copy(steps = steps.reversed()) },
            "the minute" to { change<Step.Plant> { it.copy(seconds = 61) } },
            "the id of a spot" to { changeSpot { it.copy(id = it.id + 50) } },
            "the place of a spot" to { changeSpot { it.copy(at = it.at + aside) } },
            "the heading of a spot" to { changeSpot { it.copy(heading = it.heading + 0.1) } },
            "the walls of the hut" to { change<Step.Defend> { it.copy(hut = it.hut.copy(walls = it.hut.walls.copy(w = 9.0))) } },
            "the floor of the hut" to { change<Step.Defend> { it.copy(hut = it.hut.copy(floor = it.hut.floor.copy(w = 9.0))) } },
            "the stair" to { change<Step.Defend> { it.copy(hut = it.hut.copy(stair = it.hut.stair.copy(w = 9.0))) } },
            "the foot of the stair" to { change<Step.Defend> { it.copy(hut = it.hut.copy(foot = it.hut.foot + aside)) } },
            "the length of the defence" to { change<Step.Defend> { it.copy(seconds = 211) } },
            "the flare" to { change<Step.Defend> { it.copy(flare = Shape.Circle(1.0, 2.0, 3.0)) } },
            "the fence" to { change<Step.Defend> { it.copy(fence = it.fence + 1) } },
            "the trench" to { change<Step.Defend> { it.copy(trench = it.trench?.copy(w = 9.0)) } },
            "no trench" to { change<Step.Defend> { it.copy(trench = null) } },
            "when a group enters" to { changeGroup { it.copy(enters = it.enters + 1) } },
            "where it waits" to { changeGroup { it.copy(wait = it.wait + aside) } },
            "when it advances" to { changeGroup { it.copy(advances = it.advances + 1) } },
            "its goal" to { changeGroup { it.copy(goal = it.goal + aside) } },
            "where it hides" to { changeGroup { it.copy(hide = it.hide + aside) } },
            "the id of a man" to { changeMan { it.copy(id = it.id + 50) } },
            "his kind" to { changeMan { it.copy(kind = FoeKind.DHAAVA) } },
            "his place" to { changeMan { it.copy(pos = it.pos + aside) } },
            "his beat" to { changeMan { it.copy(routine = Routine.Patrol(listOf(it.pos))) } },
            "whether he always comes" to { changeMan { it.copy(always = true) } },
            "the radio" to { change<Step.Collect> { it.copy(radio = it.radio + 50) } },
            "the scout" to { change<Step.Collect> { it.copy(scout = 113) } },
            "the id of the fire" to { change<Step.Mark> { it.copy(fire = it.fire + 50) } },
            "the place of the fire" to { change<Step.Mark> { it.copy(at = it.at + aside) } },
            "the hidden thing" to { copy(cache = null) },
            "the place of the hidden thing" to {
                copy(scenario = scenario.copy(items = scenario.items.map { if (it.id == cache) it.copy(pos = it.pos + aside) else it }))
            },
        )
        for ((name, change) in changes) assertNotEquals(chowki7().content, chowki7().change().content, name)
    }
}
