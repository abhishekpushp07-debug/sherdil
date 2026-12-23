package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.Step
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Event
import app.sherdil.rules.Action
import app.sherdil.rules.DUCK_TICKS
import app.sherdil.rules.GameClock
import app.sherdil.rules.Guard
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.PEEK_TICKS
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.fingerprint
import app.sherdil.rules.guard
import app.sherdil.rules.swapTicks
import org.junit.Assert.*
import org.junit.Test

class NightSessionTest {
    private val tick = 33_333_334L

    private fun startAt(position: Vec2): NightSession {
        val night = chowki7().withArmouryDoor()
        val placed = night.copy(scenario = night.scenario.copy(soldier = position))
        return NightSession(Attempt(placed, NIGHT_RULES.withArmouryDoor(), 7L)).apply {
            toggleAutoFire()
            frame(0L)
        }
    }

    @Test fun coverUsesTheNearbySandbagAndReleasesIntoTheTimedPeek() {
        val game = startAt(Vec2(84.0, 116.3))
        val man = game.world.soldier
        assertTrue(game.canCover)
        game.cover(true)
        game.move(1.0, 0.0, 0.0)
        game.frame(tick)
        assertTrue(game.world.controls.aad)
        assertEquals(201L, man.shelter?.cover)
        assertEquals(Guard.DUCKED, man.guard)
        assertTrue(man.pos.x > 84.0)
        game.move(0.0, 0.0, 0.0)
        game.cover(false)
        repeat(PEEK_TICKS - 1) { game.frame((it + 2) * tick) }
        assertEquals(Guard.DUCKED, man.guard)
        game.frame((PEEK_TICKS + 1) * tick)
        assertEquals(Guard.PEEKING, man.guard)
        assertTrue(Event.Peeked in game.world.events)
        game.cover(true)
        repeat(DUCK_TICKS) { game.frame((PEEK_TICKS + 2 + it) * tick) }
        assertEquals(Guard.DUCKED, man.guard)
        game.pause()
        game.frame(100 * tick)
        game.frame(101 * tick)
        assertFalse(game.world.controls.aad)
        assertFalse(NightSession().canCover)
    }

    @Test fun onlyThePickedUpRifleCanBeSwappedAndOnePressGivesOneRequest() {
        val game = startAt(Vec2(102.0, 103.8))
        val man = game.world.soldier
        assertNull(game.nextWeapon)
        game.switchWeapon()
        game.frame(tick)
        assertNull(game.world.controls.swap)
        assertEquals(316L, game.view.button)
        game.use(true)
        game.use(false)
        game.frame(3 * tick)
        assertEquals(Weapon.AK, man[Slot.LONG1]?.weapon)
        assertEquals(Slot.LONG1, game.nextWeapon)
        val requests = mutableListOf<Slot>()
        game.afterTick = { world -> world.controls.swap?.let { requests.add(it) } }
        game.switchWeapon()
        game.frame(4 * tick)
        assertTrue(man.action is Action.Swap)
        assertNull(game.nextWeapon)
        game.switchWeapon()
        repeat(swapTicks(Weapon.AK)) { game.frame((it + 5) * tick) }
        assertEquals(listOf(Slot.LONG1), requests)
        assertEquals(Slot.LONG1, man.hand)
        assertEquals(Slot.LONG0, game.nextWeapon)
        game.switchWeapon()
        game.pause()
        game.frame(100 * tick)
        game.frame(101 * tick)
        assertNull(game.world.controls.swap)
    }

    @Test fun emptyMagazinePrefersLoadedThenReloadableThenMainAndNeverSelectsAnEmptySlot() {
        val attempt = Attempt(chowki7(), Rules.BASE, 6L)
        val man = attempt.world.soldier
        // A dry secondary rifle, a loaded sidearm, and a primary with reserve ammunition.
        man[Slot.LONG1] = Gun(500, Weapon.AK, rounds = 0)
        man[Slot.SIDE] = Gun(501, Weapon.PISTOL)
        man[Slot.LONG0]!!.rounds = 0
        man.hand = Slot.LONG1
        val game = NightSession(attempt)
        assertEquals(Slot.SIDE, game.nextWeapon)
        man[Slot.SIDE]!!.rounds = 0
        assertEquals(Slot.LONG0, game.nextWeapon)
        man.hand = Slot.SIDE
        assertEquals(Slot.LONG0, game.nextWeapon)
        man[Slot.LONG0] = null
        assertEquals(Slot.LONG1, game.nextWeapon)
        man[Slot.LONG1] = null
        assertNull(game.nextWeapon)
    }

    @Test fun displayedNightMatchesThirtyDirectAttemptStepsAcrossDisplayRates() {
        val reference = Attempt(chowki7().withArmouryDoor(), NIGHT_RULES.withArmouryDoor(), 8L)
        repeat(30) { reference.step(Input(my = -1.0)) }
        for (rate in listOf(20, 60, 120)) {
            val game = NightSession(8L)
            assertTrue(game.world.cover.any { it.id == ARMOURY_DOOR })
            assertEquals(ARMOURY, game.view.target)
            assertEquals(Vec2(80.0, 138.0), game.world.soldier.pos)
            val ticks = mutableListOf<Long>()
            game.afterTick = { ticks += it.tick }
            game.move(0.0, 1.0, 0.0)
            for (i in 0..rate) game.frame(i * 1_000_000_000L / rate)
            assertEquals((1L..30L).toList(), ticks)
            assertEquals(reference.world.fingerprint(), game.world.fingerprint())
        }
    }

    @Test fun aHeldDeviceNeedsSixtyTicksAndTheNamedRadioWaitsForRelease() {
        // Bring one real device, its marker and the scout's fallback position together.
        // Shorten the defence so this test only exercises input transitions.
        val start = Vec2(54.0, 98.6)
        val original = chowki7()
        val compact = original.copy(
            scenario = original.scenario.copy(soldier = start),
            steps = original.steps.map { step ->
                when (step) {
                    is Step.Plant -> step.copy(spots = listOf(step.spots.first().copy(at = start)))
                    is Step.Defend -> step.copy(seconds = 1, probes = step.probes.map { group ->
                        group.copy(men = group.men.map { if (it.id == ChowkiId.SCOUT) it.copy(pos = start) else it })
                    })
                    else -> step
                }
            },
        )
        val game = NightSession(Attempt(compact, Rules.BASE, 7L))
        game.frame(0L)
        var time = 0L
        fun advance(count: Int = 1) {
            repeat(count) {
                time += tick
                assertEquals(1, game.frame(time))
            }
        }
        advance()
        game.use(true)
        advance()
        game.use(false)
        advance()
        assertEquals(ChowkiId.SOUTH_SPOT, game.view.button)
        game.use(true)
        advance(59)
        assertEquals(59.0 / 60, game.view.progress, 1e-9)
        advance()
        assertTrue(game.view.step is Step.Defend)
        game.use(false)
        advance(31)
        assertEquals(ChowkiId.RADIO, game.view.button)
        game.use(true)
        advance(3)
        assertTrue(game.view.step is Step.Collect)
        game.use(false)
        advance()
        assertTrue(game.view.step is Step.Mark)
    }

    @Test fun stickKeepsItsBearingAndEdgesAreConsumedOnceAcrossCatchUp() {
        val game = NightSession()
        val controls = mutableListOf<Input>()
        game.afterTick = { controls += it.controls }
        game.frame(0)
        game.move(0.0, 1.0, 90.0)
        game.toggleAutoFire()
        game.toggleSprint()
        game.reload()
        assertEquals(0, game.frame(10))
        assertEquals(2, game.frame(tick * 2))
        game.move(0.0, 1.0, 180.0)
        game.frame(tick * 3)
        assertEquals(1, controls.count { it.reload })
        assertTrue(controls.all { it.sprint && it.holdFire && it.mx > .999 })
        game.move(0.0, 0.0, 180.0)
        game.move(0.0, 1.0, 180.0)
        game.toggleCrouch()
        game.frame(tick * 5)
        assertEquals(Stance.CROUCH, controls[3].stance)
        assertFalse(controls[3].sprint)
        assertTrue(controls[3].my > .999)
        assertNull(controls[4].stance)
    }

    @Test fun pauseAndAStallCannotInventMovementOrAPress() {
        val game = NightSession()
        game.frame(150)
        assertEquals(GameClock.MAX_STEPS, game.frame(3_000_000_000L))
        game.move(1.0, 0.0, 0.0)
        game.toggleAutoFire()
        game.reload()
        game.pause()
        val before = game.world.soldier.pos
        assertEquals(0, game.frame(90_000_000_000L))
        assertEquals(0, game.frame(89_000_000_000L))
        assertEquals(1, game.frame(90_000_000_000L + tick))
        assertEquals(before, game.world.soldier.pos)
        assertEquals(Input(holdFire = true), game.world.controls)
    }

    @Test fun shortPressAndHeldUseFollowTheRealButtonEvenBetweenTicks() {
        val mission = chowki7().withArmouryDoor()
        val atDevice = mission.copy(scenario = mission.scenario.copy(soldier = Vec2(54.0, 98.6)))
        val game = NightSession(Attempt(atDevice, NIGHT_RULES.withArmouryDoor(), 9L))
        game.frame(0)
        game.frame(tick)
        assertTrue(game.view.step is Step.Plant)
        assertEquals(303L, game.view.button)
        game.use(true)
        game.use(false)
        game.frame(2 * tick)
        assertEquals(303L, game.world.controls.take)
        assertEquals(1, game.view.devices)
        game.frame(3 * tick)
        assertNull(game.world.controls.take)
        val next = requireNotNull(game.view.button)
        game.use(true)
        game.frame(6 * tick)
        assertEquals(next, game.world.controls.take)
        game.use(false)
        game.frame(7 * tick)
        assertNull(game.world.controls.take)
    }

    @Test fun everyShotAndWarningReachesTheObserverAndRetryRebindsTheWorld() {
        // A rule fixture forces two shots followed by loss during one slow frame.
        val rules = Rules.BASE.with(Stage.DAMAGE) { world ->
            val foe = world.foes.first()
            val man = world.soldier
            when (world.tick) {
                0L -> world.events += Event.Shot(foe.id, Weapon.INSAS, foe.pos, man.pos, man.id)
                1L -> world.events += Event.Shot(man.id, Weapon.INSAS, man.pos, foe.pos, foe.id)
                2L -> man.hp = 0.0
                else -> Unit
            }
        }
        val game = NightSession(Attempt(chowki7(), rules, 9L))
        val before = game.world
        val marks = mutableListOf<Set<Long>>()
        game.afterTick = { marks += game.warnings.toSet() }
        val tip = Vec3(80.12,2.15,137.1)
        game.muzzle = { id ->
            // A slow display frame must still sample the pose of the actual firing tick.
            assertEquals(game.world.tick.toInt(), marks.size)
            if (id == game.world.soldier.id) tip else null
        }
        game.frame(0L)
        assertEquals(3, game.frame(5 * tick))
        assertTrue(101L in marks[0] && 101L in marks[1])
        assertEquals(1, game.playerShots)
        assertEquals(1, game.enemyShots)
        val glint = game.bursts.effects.single { it.kind == BurstKind.FLASH && it.tick == 1L }
        assertEquals(1, glint.age)
        assertEquals(tip, glint.from)
        assertEquals(Status.LOST, game.result?.status)
        assertEquals(0, game.frame(9 * tick))
        game.retry()
        assertNotSame(before, game.world)
        assertEquals(1, game.run)
        assertEquals(0L, game.world.tick)
        assertNull(game.result)
        assertTrue(game.warnings.isEmpty())
        assertTrue(game.bursts.effects.isEmpty())
        assertNull(game.lastShot)
        assertEquals(0, game.frame(500 * tick))
        game.retry()
        assertEquals(1, game.run)
    }
}
