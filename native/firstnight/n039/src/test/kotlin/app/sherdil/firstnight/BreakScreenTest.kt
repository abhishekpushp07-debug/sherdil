package app.sherdil.firstnight

import app.sherdil.firstnight.Yard.play
import app.sherdil.firstnight.loss.FatalHit
import app.sherdil.firstnight.loss.Loss
import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.LossReport
import app.sherdil.firstnight.loss.Post
import app.sherdil.firstnight.loss.lossReport
import app.sherdil.rules.Cause
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.Hit
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.plus
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Mistakes in the view, the loss and the result that no other test noticed. */
class BreakScreenTest {
    private val quiet = Input(holdFire = true)

    private fun kill(who: Long, target: Long, cause: Cause = Cause.BULLET) =
        Event.Kill(who, target, Vec2(50.0, 80.0), cause, Vec2(50.0, 70.0), Weapon.AK, gun = null, head = false)

    @Test
    fun `Break · at exactly 2 m the button is there, the marker shows the nearer spot, and a view never changes later`() {
        val world = Yard.world {
            it.arrived = 0
            addToBag(soldier, DEVICE, 2)
            soldier.pos = Yard.SPOTS[1].at + Vec2(2.0, 0.0)
        }
        val view = world.nightView()
        assertEquals(Yard.SPOTS[1].id, view.button)
        assertEquals(Yard.SPOTS[1].at, view.target)
        world.play(60, quiet.copy(take = view.button))
        assertEquals(SpotState.ARMED, world.nightView().spots[1])
        assertEquals(SpotState.EMPTY, view.spots[1])
    }

    @Test
    fun `Break · only his own kills count, and his own death is not one of them`() {
        val soldier = Yard.world().soldier.id
        val events = listOf(kill(10, 11), kill(soldier, soldier), kill(soldier, 12))
        val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == 9L) { it.events += events; it.soldier.hp = 0.0 } }
        val attempt = Attempt(Yard.mission, rules, seed = 7)
        repeat(10) { attempt.step(quiet) }
        assertEquals(mapOf<Weapon?, Int>(Weapon.AK to 1), attempt.result()?.kills)
    }

    @Test
    fun `Break · the goals count what he did and lost on his last tick`() {
        val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == 9L) { it.events += kill(it.soldier.id, 12); applyHit(it, Hit(it.soldier.id, 500.0, Cause.FALL, it.soldier.pos, by = null)) } }
        val attempt = Attempt(Yard.mission, rules, seed = 7)
        attempt.world.soldier.pos = Vec2(11.0, 60.9)
        repeat(10) { attempt.step(quiet.copy(aad = true)) }
        assertEquals(Goals(lowestHealth = 0.0, cacheFound = false, coverKills = 1), attempt.result()?.goals)
    }

    @Test
    fun `Break · another man's kill is not his kill from cover`() {
        val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == 9L) it.events += listOf(kill(10, 11), kill(it.soldier.id, 12)) }.withMission()
        val world = Yard.world { soldier.pos = Vec2(11.0, 60.9) }
        repeat(10) { rules.step(world, quiet.copy(aad = true)) }
        assertNotNull(world.soldier.shelter)
        assertEquals(1, world.nightView().goals.coverKills)
    }

    @Test
    fun `Break · a noise from somewhere else does not make his kill loud`() {
        val rules = Rules.BASE.with(Stage.DAMAGE) {
            if (it.tick == 0L) it.events += listOf(kill(it.soldier.id, 12, Cause.BLADE), Event.Noise(10, Vec2(90.0, 90.0), 150.0))
            if (it.tick == 1L) it.soldier.hp = 0.0
        }
        val attempt = Attempt(Yard.mission, rules, seed = 7)
        attempt.world.foes += Foe(10, FoeKind.BANDOOKCHI, Vec2(90.0, 90.0), hp = 100.0, Routine.Stand)
        repeat(2) { attempt.step(quiet) }
        assertEquals(1, attempt.result()?.silentKills)
    }

    @Test
    fun `Break · when he and the hut fall together the line is about him`() {
        val hit = FatalHit(5, FoeKind.BANDOOKCHI, Weapon.AK, Cause.BULLET, Vec2(9.0, 0.0), 9.0, seen = true)
        val causes = listOf(LossCause.SoldierFell(Vec2(0.0, 0.0), hit, reason = null), LossCause.PostFell(Post(1, "hut", 0.0, 100.0)))
        assertEquals(Word.OUT_SHOT, LossReport(Loss(1, causes), viewHeading = 0.0).word)
    }

    @Test
    fun `Break · the loss names the hut in the language of the player`() {
        val attempt = Attempt(Yard.mission, Rules.BASE, seed = 7, hut = Word.HUT.english)
        with(Night.of(attempt.world)) {
            arrived = 0
            pressure = 0
            hutLoss = 750
        }
        attempt.step(quiet)
        val post = attempt.world.lossReport(0.0)?.loss?.primary as LossCause.PostFell
        assertEquals("Signal hut", post.post.name)
    }

    @Test
    fun `Break · the west group is sent into hiding on the tick the light dies`() {
        val world: World = chowki7().start(1)
        val west = (chowki7().steps[2] as Step.Defend).probes[2]
        world.foes.clear()
        Night.of(world).arrived = 0
        Night.of(world).spotStates.fill(SpotState.SPENT)
        val rules = Rules.BASE.withMission()
        repeat(600) { rules.step(world, quiet) }
        // The men stand in a row across this place, and the scout is at one end of it.
        fun sentTo(place: Vec2) = distance(place, Night.of(world).orders.getValue(ChowkiId.SCOUT)) < 1.5
        assertTrue(sentTo(west.wait))
        rules.step(world, quiet)
        assertTrue(sentTo(west.hide))
    }

    @Test
    fun `Break · a night without its hidden crate is refused with a reason`() {
        for (id in listOf(ChowkiId.TANK, 999L)) assertContains(chowki7().copy(cache = id).problems(), "There is no hidden thing $id")
    }
}
