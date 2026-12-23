package app.sherdil.firstnight

import app.sherdil.rules.Action
import app.sherdil.rules.Cause
import app.sherdil.rules.Feed
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.applyHit
import app.sherdil.rules.plus
import app.sherdil.save.assertPartIsSaved
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** On the real map with the kit of the night, at the snowbank. Nobody acts but him, and a hit comes when the test says so. */
class HealHintTest {
    private class Hurt(hp: Double = 50.0) {
        private var hit: Long? = null
        private val rules = Rules.BASE.with(Stage.DAMAGE) {
            hit?.let { target -> applyHit(it, Hit(target, 1.0, Cause.BULLET, it.soldier.pos + Vec2(0.0, -20.0), by = if (target == it.soldier.id) 101 else it.soldier.id)) }
            hit = null
        }.withHealHint()
        val world = nightWithDoor().first.start(seed = 1)
        val man = world.soldier.also {
            it.pos = Vec2(64.0, 104.7)
            it.hp = hp
        }
        val shown get() = world.healHint != null

        /** On how many ticks he has seen it. */
        var shownFor = 0
            private set

        fun step(ticks: Int = 1, input: Input = COVER) = apply {
            repeat(ticks) {
                rules.step(world, input)
                if (shown) shownFor++
            }
        }

        fun hit(target: Long = man.id) = apply {
            hit = target
            step()
        }

        /** Until he has left the cover, and back behind it on the next tick. */
        fun leaveAndReturn() = apply {
            var ticks = 0
            while (man.shelter != null) {
                check(ticks++ < 60) { "He never left his cover" }
                step(input = Input(my = 1.0, holdFire = true))
            }
            assertFalse(shown, "It stays although he left the cover")
            man.pos = Vec2(64.0, 104.7)
            step(STEADY)
            assertNotNull(man.shelter)
        }
    }

    private companion object {
        /** One tick to get behind the cover, and then half a second. */
        const val STEADY = 16
        val COVER = Input(aad = true, holdFire = true)
        val HEAL = COVER.copy(heal = true)
    }

    @Test
    fun `Hint · he is told to bandage himself only when he is hurt, has a bandage, is behind cover and was not hit for 2 s`() {
        assertEquals(Word.HEAL, Hurt().step(STEADY).world.healHint)
        assertTrue(Hurt(hp = 59.9).step(STEADY).shown)
        assertFalse(Hurt(hp = 60.0).step(90).shown, "60 health is enough")
        assertFalse(Hurt().step(90, Input(holdFire = true)).shown, "He stands in the open")
        assertFalse(Hurt().apply { man.bag.removeAll { it.itemId == "bandage" } }.step(90).shown, "He has no bandage")
        val hit = Hurt().hit()
        assertFalse(hit.step(59).shown, "59 ticks after the hit")
        assertTrue(hit.step().shown, "60 ticks after the hit")
        assertTrue(hit.hit(102).shown, "Somebody else was hit")
    }

    @Test
    fun `Hint · it comes only after half a second in which he could heal, and never while his hands are busy`() {
        assertFalse(Hurt().step(STEADY - 1).shown)
        assertTrue(Hurt().step(STEADY).shown)

        // While he changes guns the button would do nothing.
        val swap = Hurt().apply { man[Slot.SIDE] = world.newGun(Weapon.PISTOL) }.step(STEADY)
        assertFalse(swap.step(input = COVER.copy(swap = Slot.SIDE)).shown)
        assertIs<Action.Swap>(swap.man.action)
        while (swap.man.action != null) assertFalse(swap.step().shown)
        assertFalse(swap.step(STEADY - 2).shown)
        assertTrue(swap.step().shown)

        // He gets up behind the cover after a roll.
        val rolled = Hurt().apply { man.action = Action.Recover(ticksLeft = 30) }
        while (rolled.man.action != null) assertFalse(rolled.step().shown)
        assertTrue(rolled.step(STEADY).shown)

        // A belt past its middle cannot be given up.
        val belt = Hurt().apply {
            man[man.hand] = world.newGun(Weapon.entries.first { it.feed == Feed.BELT }).also { it.rounds = 3 }
            man.ammo.add(checkNotNull(man.gun?.weapon?.calibre), 100)
        }.step(STEADY)
        assertFalse(belt.step(input = COVER.copy(reload = true)).shown)
        assertIs<Action.Reload>(belt.man.action)

        // A reload he would give up for it.
        val reload = Hurt().apply { checkNotNull(man.gun).rounds = 3 }.step(STEADY)
        assertTrue(reload.step(input = COVER.copy(reload = true)).shown)
        assertIs<Action.Reload>(reload.man.action)
        reload.step(input = HEAL)
        assertIs<Action.Heal>(reload.man.action)
    }

    /** Steps until it changes, and returns how many ticks that took. */
    private fun Hurt.untilItChanges(): Int {
        val before = shown
        for (tick in 1..2000) if (step().shown != before) return tick
        return 0
    }

    @Test
    fun `Hint · it stays for 12 s, rests for 30 s, stays for 12 s more and never comes again`() {
        val night = Hurt()
        assertEquals(listOf(STEADY, 360, 900, 360, 0), List(5) { night.untilItChanges() })
    }

    @Test
    fun `Hint · a hit or a step out of cover sends it away, but he still gets the rest of its 12 s`() {
        val hit = Hurt().step(STEADY - 1 + 100)
        assertFalse(hit.hit().shown, "It stays although he is hit")
        assertEquals(60, hit.untilItChanges())
        assertEquals(360 - 100, hit.untilItChanges())

        val halfASecond = Hurt().step(STEADY - 1 + 345).hit()
        assertEquals(listOf(60, 15), List(2) { halfASecond.untilItChanges() })
        val less = Hurt().step(STEADY - 1 + 346).hit()
        assertEquals(listOf(901, 360, 0), List(3) { less.untilItChanges() }, "It came back only to blink")

        val left = Hurt().step(STEADY - 1 + 100).leaveAndReturn()
        assertTrue(left.shown)
        val used = left.shownFor
        assertTrue(used in 101..110, "$used ticks")
        assertEquals(360 - used + 1, left.untilItChanges())
    }

    @Test
    fun `Hint · once he has begun to heal himself it never comes back, not even when he is broken off`() {
        val night = Hurt().step(STEADY)
        assertFalse(night.step(input = HEAL).shown)
        assertFalse(night.hit().step(300).shown)
        assertTrue(night.man.hp < 60.0 && night.man.bag.any { it.itemId == "bandage" }, "He could use another one")

        // He knew it already, before anybody told him.
        val early = Hurt(hp = 70.0).step(STEADY).step(input = HEAL)
        early.hit()
        early.man.hp = 40.0
        assertFalse(early.step(300).shown)
    }

    @Test
    fun `Hint · nothing is shown once the night is over`() {
        val night = Hurt().step(STEADY)
        night.world.status = Status.LOST
        assertNull(night.world.healHint)
    }

    @Test
    fun `Hint · it is part of the night, and a retry begins where the step began`() {
        val attempt = Attempt(nightWithDoor().first, nightWithDoor().second, seed = 1)
        attempt.world.soldier.pos = Vec2(64.0, 104.7)
        attempt.world.soldier.hp = 50.0
        repeat(STEADY) { attempt.step(COVER) }
        assertEquals(Word.HEAL, attempt.world.healHint)
        attempt.world.soldier.hp = 0.0
        attempt.step(COVER)
        assertEquals(Status.LOST, attempt.world.status)
        assertNull(attempt.world.healHint)
        attempt.retry()
        assertNull(attempt.world.healHint)
        attempt.world.soldier.pos = Vec2(64.0, 104.7)
        attempt.world.soldier.hp = 50.0
        repeat(STEADY) { attempt.step(COVER) }
        assertEquals(Word.HEAL, attempt.world.healHint)
    }

    @Test
    fun `Hint · a save keeps all of it`() = assertPartIsSaved(HealHintCodec, HealHint().apply {
        shown = true
        rounds = 1
        ticks = 7
        ended = 30
        lastHit = 40
        steadySince = 20
        learned = true
    })
}
