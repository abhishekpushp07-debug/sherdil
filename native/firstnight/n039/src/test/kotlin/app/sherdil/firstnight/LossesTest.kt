package app.sherdil.firstnight

import app.sherdil.firstnight.loss.LossReport
import app.sherdil.firstnight.loss.lossReport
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
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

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
        assertEquals(Word.BLAST, world.lossReport(0.0)?.word, "A blast comes before reloading in the open")
    }

    @Test
    fun `Death · hit from the open side of his cover`() {
        duel(behindFence, Vec2(11.5, 75.0))
        play(100, quiet.copy(aad = true))
        assertEquals(Word.EXPOSED_SIDE, shot(quiet.copy(aad = true)).word)
    }

    @Test
    fun `Death · reloading comes before standing too long in the open`() {
        duel(open, north)
        world.soldier.gun!!.rounds = 1
        play(100)
        attempt.step(quiet.copy(reload = true))
        assertEquals(Word.RELOADING, shot().word)
    }

    @Test
    fun `Death · more than 3 seconds in the open is the reason, and less is only a better shot`() {
        duel(open, north)
        play(80)
        assertEquals(Word.OUT_SHOT, shot().word)
        attempt.retry()
        duel(open, north)
        play(100)
        assertEquals(Word.OPEN_GROUND, shot().word)
    }
}
