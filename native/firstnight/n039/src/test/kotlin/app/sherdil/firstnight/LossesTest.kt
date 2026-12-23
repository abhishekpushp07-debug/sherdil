package app.sherdil.firstnight

import app.sherdil.firstnight.loss.LossCause
import app.sherdil.firstnight.loss.LossReport
import app.sherdil.firstnight.loss.Reason
import app.sherdil.firstnight.loss.lossReport
import app.sherdil.firstnight.loss.withLossRecord
import app.sherdil.rules.Cause
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.shootAt
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** N044 finds the cause of a loss. These cases show that the night gives it what it needs. */
class LossesTest {
    private var now: (World) -> Unit = {}
    private val attempt = Attempt(Yard.mission, Rules.BASE.with(Stage.DAMAGE) { world -> now(world).also { now = {} } }, seed = 7)
    private val world get() = attempt.world
    private val quiet = Input(holdFire = true)

    /** He stands at this place with one point of health and a rifleman at that one. */
    private fun duel(at: Vec2, foe: Vec2) {
        world.soldier.pos = at
        world.soldier.hp = 1.0
        world.foes += Foe(50, FoeKind.BANDOOKCHI, foe, 100.0, Routine.Stand)
    }

    private fun play(ticks: Int, input: Input = quiet) = repeat(ticks) { attempt.step(input) }

    private fun shot(input: Input = quiet, view: Double = 0.0): LossReport {
        now = { shootAt(it, it.foes[0], Weapon.AK, it.soldier, chance = 1.0) }
        attempt.step(input)
        return assertNotNull(world.lossReport(view), "He still stands")
    }

    private val open = Vec2(20.0, 80.0)
    private val north = Vec2(20.0, 60.0)
    private val behindFence = Vec2(11.5, 60.9)

    @Test
    fun `Death · cause priority`() {
        duel(open, north)
        play(100)
        attempt.step(quiet.copy(reload = true))
        now = { applyHit(it, Hit(it.soldier.id, 200.0, Cause.BLAST, north, by = 50)) }
        attempt.step(quiet)
        assertEquals(Reason.BLAST, world.lossReport(0.0)?.reason, "A blast comes before reloading in the open")
    }

    @Test
    fun `Death · hit from the open side of his cover`() {
        duel(behindFence, Vec2(11.5, 75.0))
        play(100, quiet.copy(aad = true))
        assertEquals(Reason.EXPOSED_SIDE, shot(quiet.copy(aad = true)).reason)
    }

    @Test
    fun `Death · reloading comes before standing too long in the open`() {
        duel(open, north)
        world.soldier.gun!!.rounds = 1
        play(100)
        attempt.step(quiet.copy(reload = true))
        assertEquals(Reason.RELOADING_IN_THE_OPEN, shot().reason)
    }

    @Test
    fun `Death · more than 3 seconds in the open is the reason, and less is only a better shot`() {
        duel(open, north)
        play(80)
        assertEquals(Word.OUT_SHOT, shot().word)
        attempt.retry()
        duel(open, north)
        play(100)
        assertEquals(Reason.OPEN_GROUND, shot().reason)
    }

    @Test
    fun `Loss · weapon, range and direction are told from where he looked`() {
        duel(open, north)
        play(5)
        val report = shot(view = PI / 2)
        val fell = report.loss.primary as LossCause.SoldierFell
        assertEquals(Weapon.AK, fell.hit?.weapon)
        val shooter = assertNotNull(report.shooter)
        assertEquals(FoeKind.BANDOOKCHI, shooter.kind)
        assertEquals(20.0, shooter.distance)
        assertEquals(-PI / 2, assertNotNull(shooter.bearing), 1e-9, "He looked east, so the shot came from his left")
    }

    @Test
    fun `Loss · a burnt hut has its own cause and no attacker`() {
        duel(open, north)
        world.soldier.hp = 100.0
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
            hutLoss = 749
        }
        world.foes[0].pos = Vec2(50.0, 57.0)
        attempt.step(quiet)
        val report = assertNotNull(world.lossReport(0.0))
        assertEquals(Word.HUT_BURNT, report.word)
        assertNull(report.shooter)
        val post = (report.loss.causes.single() as LossCause.PostFell).post
        assertEquals(listOf(0.0, 100.0), listOf(post.hp, post.maxHp))
        assertEquals("Signal jhopdi", post.name)
    }

    @Test
    fun `Loss · when both fall on one tick the soldier's own death comes first`() {
        duel(open, north)
        with(Night.of(world)) {
            arrived = 0
            pressure = 0
            hutLoss = 750
        }
        val causes = shot().loss.causes
        assertEquals(listOf(true, false), causes.map { it is LossCause.SoldierFell })
    }

    @Test
    fun `Loss · a retry forgets the loss`() {
        duel(open, north)
        shot()
        attempt.retry()
        play(1)
        assertNull(world.lossReport(0.0))
    }

    @Test
    fun `Loss · a guard who burns the hut on the real map leaves a record`() {
        val night = Attempt(chowki7(), Rules.BASE, seed = 7)
        night.world.soldier.pos = Vec2(20.0, 20.0)
        with(Night.of(night.world)) {
            arrived = 0
            pressure = 0
        }
        night.world.foes[0].pos = Vec2(84.0, 91.0)
        repeat(ticks(30)) { night.step(quiet) }
        assertEquals(Word.HUT_BURNT, night.world.lossReport(0.0)?.word)
    }

    @Test
    fun `Loss · a night brings its own record and refuses a second one`() {
        val twice = Attempt(chowki7(), Rules.BASE.withLossRecord { null }, seed = 7)
        assertFailsWith<IllegalStateException> { twice.step(quiet) }
    }
}
