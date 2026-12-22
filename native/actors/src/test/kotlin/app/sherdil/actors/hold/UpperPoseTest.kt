package app.sherdil.actors.hold

import app.sherdil.actors.hold.UpperPose.*
import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.Gait
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.ready
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val HOLD = Input(holdFire = true)

class UpperPoseTest {
    private fun World.shotNow() = events.any { it is Event.Shot && it.who == soldier.id }

    /** Steps the real rules and answers with the pose after every tick. */
    private fun World.play(ticks: Int, input: Input = Input(), rules: Rules = Rules.BASE, recent: Recent = Recent(soldier.id)) =
        List(ticks) {
            rules.step(this, input)
            recent.observe(this, POUCH)
            upperPose(soldier, recent.sinceShot, recent.sinceHurt)
        }

    @Test
    fun `Pose · a soldier with nobody in sight idles and then loads`() {
        val world = alone()
        assertEquals(List(5) { IDLE }, world.play(5))
        world.soldier.gun!!.rounds = 5
        assertEquals(List(5) { LOADING }, world.play(5, Input(reload = true)))
        assertEquals(LOADING, world.play(66).last())
        assertEquals(IDLE, world.play(1).single(), "The hands are free on the tick the rounds arrive")
    }

    @Test
    fun `Pose · the rifle settles once and stays up through the pause between bursts`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        val poses = List(40) {
            val pose = world.play(1, recent = recent).single()
            if (world.shotNow()) assertEquals(SHOOTING, pose)
            pose
        }
        val raised = poses.indexOf(SHOOTING)
        assertTrue(raised > 5, "He settles first")
        assertEquals(List(raised) { SETTLING } + List(40 - raised) { SHOOTING }, poses)
    }

    @Test
    fun `Pose · a hit on a settled soldier leaves the rifle where the rules aim it`() {
        val world = duel()
        world.play(20, HOLD)
        assertTrue(world.soldier.ready)
        val recent = Recent(world.soldier.id)
        assertEquals(List(5) { SHOOTING }, world.play(5, HOLD, hitOnTick(world.tick), recent))
        assertEquals(4, recent.sinceHurt)
    }

    @Test
    fun `Pose · a hit takes over the hands of a reload and then gives them back`() {
        val world = duel()
        world.soldier.gun!!.rounds = 5
        val hit = hitOnTick(3)
        val poses = world.play(20, Input(holdFire = true, reload = true), hit)
        assertEquals(List(3) { LOADING } + List(HURT_TICKS) { HURT } + List(17 - HURT_TICKS) { LOADING }, poses)
    }

    @Test
    fun `Pose · a hit outranks idle, settling and swapping`() {
        val idle = duel()
        idle.foes[0].surrendered = true
        assertEquals(HURT, idle.play(1, rules = hitOnTick(0)).single())
        val settling = duel()
        assertEquals(listOf(SETTLING, HURT), settling.play(2, rules = hitOnTick(1)))
        assertEquals(listOf(SWAPPING, HURT), duel().play(2, Input(swap = Slot.SIDE), hitOnTick(1)))
    }

    @Test
    fun `Pose · a shot between shells shows the shot, then the live reload`() {
        val world = duel()
        world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - 5)
        world.arm(Weapon.SHOTGUN, rounds = 0)
        val recent = Recent(world.soldier.id)
        val loading = Input(reload = true)
        val poses = buildList {
            while (!world.shotNow()) add(world.play(1, loading, recent = recent).single())
        }
        assertEquals(List(poses.size - 1) { LOADING } + SHOOTING, poses)
        assertNull(world.soldier.action)
        assertEquals(LOADING, world.play(1, loading, recent = recent).single())
        assertIs<Action.Reload>(world.soldier.action)
    }

    @Test
    fun `Pose · a shot and a wound on one tick between shells show the shot, then the wound`() {
        val world = duel()
        world.foes[0].pos = world.soldier.pos.copy(y = world.soldier.pos.y - 5)
        world.arm(Weapon.SHOTGUN, rounds = 0)
        val shotTick = world.copy().run { stepUntil(Input(reload = true)) { shotNow() } } - 1L
        val recent = Recent(world.soldier.id)
        val poses = world.play(shotTick.toInt() + 2, Input(reload = true), hitOnTick(shotTick), recent)
        assertEquals(1L to 1L, recent.sinceShot to recent.sinceHurt, "Both came on the same tick")
        assertEquals(listOf(LOADING, SHOOTING, HURT), poses.takeLast(3))
    }

    @Test
    fun `Pose · the last round shows before the sidearm comes out`() {
        val world = duel(Options(autoReload = false, autoSidearm = true))
        world.soldier.gun!!.rounds = 1
        val recent = Recent(world.soldier.id)
        val poses = buildList { while (!world.shotNow()) add(world.play(1, recent = recent).single()) }
        assertIs<Action.Swap>(world.soldier.action, "The same tick already starts the draw")
        assertEquals(SHOOTING, poses.last())
        assertEquals(SWAPPING, world.play(1, recent = recent).single())
    }

    @Test
    fun `Pose · a sprint lowers the rifle and a swap goes on through it`() {
        val world = duel()
        val sprint = Input(mx = 1.0, sprint = true, tap = world.foes[0].id)
        assertEquals(IDLE, world.play(3, sprint).last())
        assertEquals(Gait.SPRINT, world.soldier.gait)
        assertNotNull(world.soldier.aim.target, "He keeps the foe the player chose")
        assertEquals(SWAPPING, world.play(3, sprint.copy(swap = Slot.SIDE)).last())
        assertEquals(Gait.SPRINT, world.soldier.gait)
    }

    @Test
    fun `Pose · a roll or a climb keeps both hands, even when he is hit`() {
        val soldier = alone().soldier
        soldier.action = Action.Roll(heading = 0.0, ticksLeft = 5)
        assertEquals(ROLLING, upperPose(soldier, sinceShot = null, sinceHurt = 0))
        soldier.action = Action.Climb(ticksLeft = 5)
        assertEquals(CLIMBING, upperPose(soldier, sinceShot = null, sinceHurt = 0))
    }

    @Test
    fun `Pose · a soldier who falls on the tick he fires is down`() {
        val world = duel()
        world.play(20, HOLD)
        world.soldier.hp = 1.0
        val fallen = Rules.BASE.with(Stage.DAMAGE) { shootAt(it, it.foes[0], Weapon.PISTOL, it.soldier, chance = 1.0) }
        assertEquals(DOWN, world.play(1, rules = fallen).single())
        assertTrue(world.shotNow())
        assertEquals(Status.LOST, world.status)
    }

    @Test
    fun `Pose · looking twice at one tick changes nothing and other people's shots do not count`() {
        val world = duel()
        val recent = Recent(world.soldier.id)
        val foe = Recent(world.foes[0].id)
        assertNull(recent.sinceShot)
        world.stepUntil(rules = hitOnTick(4)) { tick == 5L }
        repeat(3) {
            recent.observe(world, POUCH)
            foe.observe(world, POUCH)
        }
        assertFalse(world.shotNow())
        assertEquals(null to 0L, recent.sinceShot to recent.sinceHurt)
        assertEquals(0L to null, foe.sinceShot to foe.sinceHurt)
        Rules.BASE.step(world, HOLD)
        recent.observe(world, POUCH)
        assertEquals(1, recent.sinceHurt)
    }

    @Test
    fun `Pose · a memory of a later tick refuses an earlier world`() {
        val world = duel()
        val start = world.copy()
        val recent = Recent(world.soldier.id)
        world.play(5, rules = hitOnTick(4), recent = recent)
        assertFailsWith<IllegalStateException> { recent.observe(start, POUCH) }
    }
}
