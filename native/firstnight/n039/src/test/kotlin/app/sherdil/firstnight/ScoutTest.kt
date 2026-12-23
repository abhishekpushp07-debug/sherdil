package app.sherdil.firstnight

import app.sherdil.ai.fight.findPath
import app.sherdil.ai.fight.gridOf
import app.sherdil.ai.minds.mindOf
import app.sherdil.rules.BODY_RADIUS
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.Shape
import app.sherdil.rules.Vec2
import app.sherdil.rules.addToBag
import app.sherdil.rules.fingerprint
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Where the radio lies, whatever becomes of the scout. */
class ScoutTest {
    private val attempt = Attempt(chowki7(), Rules.BASE, seed = 3).apply {
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
        }
        world.soldier.pos = Vec2(20.0, 20.0)
        step(Input(holdFire = true))
    }
    private val world get() = attempt.world
    private val night get() = Night.of(world)
    private val scout get() = world.foe(ChowkiId.SCOUT)!!
    private val here = Vec2(30.0, 100.0)
    private val farther = Vec2(10.0, 100.0)

    private fun tick() = attempt.step(Input(holdFire = true))

    private fun scoutAt(at: Vec2) {
        scout.pos = at
        tick()
    }

    private fun runsAway() {
        scoutAt(here)
        mindOf(world, scout).out = true
        scoutAt(farther)
    }

    private fun postIsSafe() {
        night.postHeld = true
        tick()
    }

    @Test
    fun `Scout · tied, he leaves the radio where he was tied`() {
        scoutAt(here)
        world.foes -= scout
        tick()
        assertEquals(here, night.radioAt)
    }

    @Test
    fun `Scout · when he runs away the radio lies where he began to run`() {
        runsAway()
        assertNull(night.radioAt, "He may still come back")
        world.foes -= scout
        tick()
        assertEquals(here, night.radioAt)
    }

    @Test
    fun `Scout · still running when the post is safe, he has left the radio behind too`() {
        runsAway()
        postIsSafe()
        assertEquals(here, night.radioAt)
    }

    @Test
    fun `Scout · shot while he runs, he drops it where he falls`() {
        runsAway()
        scout.hp = 0.0
        tick()
        assertEquals(farther, night.radioAt)
    }

    @Test
    fun `Scout · once he takes up arms again he has it with him`() {
        runsAway()
        mindOf(world, scout).out = false
        val back = here + Vec2(5.0, 0.0)
        scoutAt(back)
        world.foes -= scout
        tick()
        assertEquals(back, night.radioAt)
    }

    @Test
    fun `Scout · he ran and then gave up, so he leaves it where he was tied and not where he began to run`() {
        runsAway()
        scout.surrendered = true
        tick()
        world.foes -= scout
        tick()
        assertEquals(farther, night.radioAt)
    }

    @Test
    fun `Scout · a prisoner nobody has tied has it with him until the post is safe`() {
        scoutAt(here)
        scout.surrendered = true
        mindOf(world, scout).out = true
        scoutAt(farther)
        assertNull(night.radioAt)
        postIsSafe()
        assertEquals(farther, night.radioAt)
    }

    @Test
    fun `Scout · where he was last counts in a copy and in the fingerprint`() {
        runsAway()
        val copy = world.copy()
        assertEquals(world.fingerprint(), copy.fingerprint())
        night.scoutAt = farther
        assertNotEquals(world.fingerprint(), copy.fingerprint())
    }

    @Test
    fun `Scout · wherever he stood on his way, the soldier can walk there`() {
        val night = Attempt(chowki7(), NIGHT_RULES, seed = 3)
        with(Night.of(night.world)) {
            arrived = 0
            pressure = 0
        }
        night.world.soldier.pos = Vec2(20.0, 20.0)
        var places = 0
        repeat(ticks(200)) {
            night.step(Input(holdFire = true))
            Night.of(night.world).hutLoss = 0
            val at = night.world.foe(ChowkiId.SCOUT)?.pos
            if (it % 30 == 0 && at != null) {
                assertNotNull(findPath(gridOf(night.world), ARMOURY, at), "Nobody can walk to $at")
                places++
            }
        }
        assertTrue(places > 150)
    }

    @Test
    fun `Roll · it lets go of a device even between walls, where he cannot move`() {
        val spot = Yard.SPOTS[0]
        val room = BODY_RADIUS + 0.02
        val walls = listOf(
            Shape.Box(spot.at.x - 2, spot.at.y - room - 1, 4.0, 1.0), Shape.Box(spot.at.x - 2, spot.at.y + room, 4.0, 1.0),
            Shape.Box(spot.at.x - room - 1, spot.at.y - 2, 1.0, 4.0), Shape.Box(spot.at.x + room, spot.at.y - 2, 1.0, 4.0),
        ).map { ScenarioCover(CoverKind.STONE_WALL_HIGH, it) }
        val attempt = Attempt(Yard.mission.copy(scenario = Yard.SCENARIO.copy(cover = Yard.SCENARIO.cover + walls)), Rules.BASE, seed = 7)
        attempt.world.soldier.pos = spot.at
        addToBag(attempt.world.soldier, DEVICE, 1)
        Night.of(attempt.world).arrived = 0
        repeat(30) { attempt.step(Input(take = spot.id, holdFire = true)) }
        assertEquals(30, Night.of(attempt.world).heldTicks)
        attempt.step(Input(take = spot.id, holdFire = true, roll = true))
        assertEquals(0, Night.of(attempt.world).heldTicks)
        repeat(5) { attempt.step(Input(take = spot.id, holdFire = true)) }
        assertEquals(0, Night.of(attempt.world).heldTicks, "The roll is not over")
    }
}
