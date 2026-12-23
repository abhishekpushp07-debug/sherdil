package app.sherdil.firstnight.loss

import app.sherdil.ai.n026.Deed
import app.sherdil.ai.n026.DeedKind
import app.sherdil.ai.n026.Tied
import app.sherdil.ai.n026.izzatAfter
import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.ARMOURY_DOOR
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.DEVICE
import app.sherdil.firstnight.FirstNight
import app.sherdil.firstnight.Goals
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.NightEvent
import app.sherdil.firstnight.SaveSlot
import app.sherdil.firstnight.Shelf
import app.sherdil.firstnight.SpotState
import app.sherdil.firstnight.Word
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.devices
import app.sherdil.firstnight.hutHealth
import app.sherdil.firstnight.nightView
import app.sherdil.firstnight.shownByFlare
import app.sherdil.rules.Calibre
import app.sherdil.rules.Cause
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rules
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.save.Claim
import app.sherdil.save.Language
import app.sherdil.save.Profile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val PACK = 300L
private const val VEST = 301L
private const val HELMET = 302L
private const val HIDDEN = 310L
private val DEVICES = listOf(303L, 304L)
private val SPOTS = listOf(ChowkiId.SOUTH_SPOT, ChowkiId.EAST_SPOT)

private val quiet = Input(holdFire = true)

/** What the host has stored after this night. The test with the real store is in checkpoint-adapter, which this module cannot see. */
private fun Profile.after(attempt: Attempt, number: Long) = copy(claimed = claimed + setOfNotNull(attempt.claim(number, claimed)))

/** The real night. Nobody thinks in it, so the men stand where they come in and the test decides what happens. */
private fun night(difficulty: Difficulty = Difficulty.JAWAN, rules: Rules = Rules.BASE) =
    Attempt(chowki7(), rules, seed = 7, Options(difficulty))

private val Attempt.night get() = Night.of(world)
private val Attempt.stepId get() = night.step?.id?.removePrefix("chowki7_")
private val World.lying get() = items.map { it.id }

private fun Attempt.pass(ticks: Int) = repeat(ticks) { step(quiet) }

/** He is put beside the thing with his finger up, presses the button and lets go. */
private fun Attempt.pickUp(id: Long) {
    step(quiet)
    world.soldier.pos = world.items.first { it.id == id }.pos
    step(quiet.copy(take = id))
    step(quiet)
    assertTrue(id !in world.lying, "$id was not taken")
}

/** He holds the button until the device stands. That can begin the next step, so not one tick more is played. */
private fun Attempt.place(spot: Long) {
    val index = night.plant.spots.indexOfFirst { it.id == spot }
    world.soldier.pos = night.plant.spots[index].at
    while (night.spots[index] == SpotState.EMPTY) step(quiet.copy(take = spot))
}

/** Plays on, as the player would, until this step begins. */
private fun Attempt.playTo(goal: String) {
    while (stepId != goal) when (stepId) {
        "reach" -> { world.soldier.pos = ARMOURY; step(quiet) }
        "plant" -> { DEVICES.forEach { pickUp(it) }; SPOTS.forEach { place(it) } }
        "defend" -> { world.soldier.pos = Vec2(54.0, 96.0); step(quiet) }
        "collect" -> {
            step(quiet) // The radio is put down on the first tick of this step.
            world.soldier.pos = assertNotNull(night.radioAt)
            step(quiet.copy(take = ChowkiId.RADIO))
            step(quiet)
        }
        else -> error("The step $goal never came")
    }
}

/** Plays the rest of the night and lights the fire on the roof. */
private fun Attempt.win() {
    playTo("mark")
    world.soldier.pos = Vec2(86.85, 98.05) // On the stair, which leads to the roof.
    step(quiet)
    world.soldier.pos = night.mark.at
    while (world.status == Status.PLAYING) step(quiet.copy(take = ChowkiId.FIRE))
    assertEquals(Status.WON, world.status)
}

/** Everything a retry must undo: his place, health, rounds and bag, the ground, the map, the men and the luck. */
internal fun Attempt.spoil() = with(world) {
    pass(5)
    soldier.pos = Vec2(100.0, 60.0)
    soldier.hp = 31.0
    soldier.gun!!.rounds = 3
    soldier.ammo.take(Calibre.MM556, 15)
    soldier.bag.clear()
    items.removeLast()
    removeCover(ChowkiId.CACHE)
    foes.forEach { it.hp = 1.0 }
    rng.next()
    pass(5)
}

/** A blast ends his night, so the loss has something to record. */
internal fun Attempt.fall() {
    applyHit(world, Hit(world.soldier.id, 1000.0, Cause.BLAST, world.soldier.pos, by = null))
    step(quiet)
    assertEquals(Status.LOST, world.status)
}

/** Loses twice in the step he is in, each time after spoiling everything, and must find the boundary both times. */
private fun Attempt.mustReturnHere(check: () -> Unit = {}) {
    val boundary = world.fingerprint()
    val before = run
    val losses = List(2) {
        spoil()
        fall()
        assertNotEquals(boundary, world.fingerprint())
        val loss = assertNotNull(world.loss)
        retry()
        assertEquals(boundary, world.fingerprint(), "Retry ${it + 1} in $stepId")
        assertNull(world.loss, "The loss belongs to the night he gave up")
        assertEquals(Status.PLAYING, world.status)
        check()
        loss
    }
    assertEquals(before + 2, run)
    assertEquals(losses[0], losses[1], "The same mistake is explained the same way")
}

private fun World.burning() = lights.any { tick < it.until }

class LossRetryTest {
    @Test
    fun `Loss retry · in each of the five steps he begins again where that step began`() {
        val attempt = night()
        for (step in listOf("reach", "plant", "defend", "collect", "mark")) {
            attempt.playTo(step)
            attempt.mustReturnHere { assertEquals(step, attempt.stepId) }
        }
        // The night can still be won after ten losses.
        attempt.win()
        attempt.retry()
        assertEquals(10, attempt.run)
    }

    @Test
    fun `Loss retry · a retry keeps what he had spent, and a full restart gives everything back`() {
        fun World.carried() = Triple(soldier.gun!!.rounds, soldier.ammo[Calibre.MM556], soldier.bag.map { it.itemId to it.count })
        val full = Triple(20, 40, listOf("bandage" to 2))
        val attempt = night()
        assertEquals(full, attempt.world.carried())
        with(attempt.world.soldier) {
            gun!!.rounds = 13
            ammo.take(Calibre.MM556, 10)
            bag[0].count = 1
        }
        attempt.playTo("plant")
        val spent = Triple(13, 30, listOf("bandage" to 1))
        attempt.mustReturnHere { assertEquals(spent, attempt.world.carried()) }

        val restarted = attempt.startOver()
        assertEquals(full, restarted.world.carried())
        assertEquals("reach", restarted.stepId)
        assertEquals(chowki7().start(7).fingerprint(), restarted.world.fingerprint())
        assertEquals(spent, attempt.world.carried())
    }

    @Test
    fun `Loss retry · a jacket he took stays on, and what he left still lies there`() {
        val attempt = night()
        attempt.playTo("plant")
        attempt.pickUp(VEST)
        attempt.playTo("defend")
        val vest = assertNotNull(attempt.world.soldier.vest)
        val boundary = attempt.world.fingerprint()
        repeat(2) {
            attempt.pickUp(HELMET)
            attempt.pickUp(PACK)
            attempt.fall()
            attempt.retry()
            assertEquals(boundary, attempt.world.fingerprint())
            assertEquals(vest, attempt.world.soldier.vest)
            assertNull(attempt.world.soldier.helmet)
            assertEquals(0, attempt.world.soldier.pack)
            assertEquals(listOf(HELMET, PACK), attempt.world.lying.filter { it in PACK..HELMET }.sortedDescending())
        }
    }

    /** Two devices exist all night: on the ground, in his bag or on a spot. */
    private fun Attempt.allDevices() = world.items.filter { it.itemId == DEVICE }.sumOf { it.count } + world.soldier.devices +
        night.spots.count { it != SpotState.EMPTY }

    @Test
    fun `Loss retry · the minute of preparation begins again with no extra device`() {
        val attempt = night()
        attempt.playTo("plant")
        val arrived = attempt.night.arrived
        attempt.mustReturnHere()
        repeat(2) {
            DEVICES.forEach { attempt.pickUp(it) }
            attempt.place(ChowkiId.SOUTH_SPOT)
            assertEquals(1, attempt.world.soldier.devices)
            attempt.fall()
            attempt.retry()
            assertEquals(arrived, attempt.night.arrived)
            assertEquals(listOf(SpotState.EMPTY, SpotState.EMPTY), attempt.night.spots)
            assertEquals(0, attempt.world.soldier.devices)
            assertEquals(2, attempt.allDevices())
        }
        // The whole minute is there again, and not a tick more.
        attempt.pass(60 * TICKS_PER_SECOND - 1)
        assertEquals("plant", attempt.stepId)
        attempt.pass(1)
        assertEquals("defend", attempt.stepId)
    }

    @Test
    fun `Loss retry · an attack that found him half ready begins again with one spot filled and one device in the bag`() {
        val attempt = lateToDefend()
        attempt.mustReturnHere {
            assertEquals(listOf(SpotState.ARMED, SpotState.EMPTY), attempt.night.spots)
            assertEquals(1, attempt.world.soldier.devices)
            assertEquals(2, attempt.allDevices())
        }
        // The device he carries still works.
        attempt.place(ChowkiId.EAST_SPOT)
        assertTrue(attempt.night.ready)
        assertEquals(0, attempt.world.soldier.devices)
    }

    @Test
    fun `Loss retry · an attack that began with the hut already burning goes on from there`() {
        val attempt = lateToDefend()
        val hut = attempt.night.hutHealth
        assertTrue(hut < 100.0, "The guard beside the hut has done his harm on the first tick")
        val began = attempt.night.pressure
        val men = attempt.world.foes.map { it.id }
        val health = attempt.world.foes.map { it.hp }
        assertTrue(attempt.world.foe(102)!!.let { it.hp > 0.0 && it.hp < it.kind.hp }, "The guard is wounded")
        assertTrue(101L !in men && 102L in men && men.size > 1)

        attempt.mustReturnHere {
            assertEquals(hut, attempt.night.hutHealth)
            assertEquals(began, attempt.night.pressure)
            assertEquals(men, attempt.world.foes.map { it.id })
            assertEquals(health, attempt.world.foes.map { it.hp })
        }
        attempt.pass(1)
        assertTrue(attempt.night.hutHealth < hut, "The harm goes on from what was saved")
    }

    /** One guard is gone, the other is wounded and stands beside the hut, and the minute runs out with one spot still open. */
    private fun lateToDefend() = night().apply {
        playTo("plant")
        DEVICES.forEach { pickUp(it) }
        place(ChowkiId.SOUTH_SPOT)
        world.foes.removeAll { it.id == 101L }
        world.soldier.pos = ARMOURY
        world.foe(102)!!.pos = Vec2(84.0, 91.0)
        applyHit(world, Hit(102, 25.0, Cause.BULLET, world.soldier.pos, by = world.soldier.id))
        while (stepId == "plant") step(quiet)
        assertEquals("defend", stepId)
    }

    private val World.fence get() = cover.any { it.id == ChowkiId.WEST_FENCE }

    /** The west group stands in the saddle, where the flare shows it. */
    private fun Attempt.shown() = shownByFlare(world).filter { it >= ChowkiId.SCOUT }

    @Test
    fun `Loss retry · after the flare the fence stays open and its light does not come back`() {
        val attempt = night()
        attempt.playTo("collect")
        attempt.mustReturnHere {
            assertFalse(attempt.world.fence)
            assertFalse(attempt.world.burning())
            assertEquals(emptyList(), attempt.shown())
        }
        repeat(700) {
            attempt.step(quiet)
            assertFalse(attempt.world.events.any { it is NightEvent.FlareUp || it is Event.CoverBroken })
        }
        assertFalse(attempt.world.fence)
    }

    @Test
    fun `Loss retry · a loss after the flare in the same attack brings back the light and the fence, and both go once more`() {
        val attempt = night()
        attempt.playTo("defend")
        repeat(2) {
            assertTrue(attempt.world.fence && attempt.world.burning())
            assertEquals(4, attempt.shown().size)
            var opened = 0
            repeat(700) { attempt.step(quiet); opened += attempt.world.events.count { it == Event.CoverBroken(ChowkiId.WEST_FENCE) } }
            assertEquals(1, opened)
            assertFalse(attempt.world.fence || attempt.world.burning())
            attempt.fall()
            attempt.retry()
        }
    }

    @Test
    fun `Loss retry · on the roof he still has the radio, and it lies nowhere and is not told again`() {
        val attempt = night()
        attempt.playTo("mark")
        val radioAt = assertNotNull(attempt.night.radioAt)
        attempt.mustReturnHere {
            assertTrue(attempt.night.radioHeld)
            assertTrue(attempt.world.items.none { it.id == ChowkiId.RADIO || it.itemId == "radio" })
        }
        // He goes back to where it lay and tries to take it again.
        attempt.world.soldier.pos = radioAt
        val told = List(3) { listOf(quiet, quiet.copy(take = ChowkiId.RADIO)) }.flatten().flatMap { attempt.step(it); attempt.world.events.toList() }
        assertTrue(told.none { it is NightEvent.StepDone || it is NightEvent.ClueSeen }, "$told")
        assertEquals("mark", attempt.stepId)
        attempt.win()
    }

    @Test
    fun `Loss retry · the same failure costs Sherdil the whole night and Jawan only the step`() {
        for ((difficulty, goesOnAt) in listOf(Difficulty.JAWAN to "defend", Difficulty.SHERDIL to "reach")) {
            val attempt = night(difficulty)
            val start = attempt.world.fingerprint()
            attempt.playTo("defend")
            val defend = attempt.world.fingerprint()
            repeat(2) {
                attempt.playTo("defend")
                attempt.spoil()
                attempt.fall()
                attempt.retry()
                assertEquals(goesOnAt, attempt.stepId)
                assertEquals(if (difficulty == Difficulty.SHERDIL) start else defend, attempt.world.fingerprint(), "$difficulty")
                assertNull(attempt.world.loss)
            }
        }
    }

    @Test
    fun `Loss retry · his lowest health, the crate and his kills from cover are those of the checkpoint`() {
        var strike: (World) -> Unit = {}
        val attempt = night(rules = Rules.BASE.with(Stage.AI) { world -> strike(world).also { strike = {} } })
        fun goals() = attempt.world.nightView().goals

        /** Ducked behind the sandbags of the trench he shoots this man, and is wounded down to this health. */
        fun killFromCover(man: Long, health: Double) {
            attempt.world.soldier.pos = Vec2(73.0, 114.5)
            attempt.pass(1)
            strike = {
                applyHit(it, Hit(man, 1000.0, Cause.BULLET, it.soldier.pos, by = it.soldier.id))
                applyHit(it, Hit(it.soldier.id, it.soldier.hp - health, Cause.BULLET, it.soldier.pos, by = null))
            }
            attempt.step(quiet.copy(aad = true))
        }
        attempt.playTo("plant")
        killFromCover(man = 101, health = 60.0)
        val kept = Goals(lowestHealth = 60.0, cacheFound = false, coverKills = 1)
        assertEquals(kept, goals())
        attempt.playTo("defend")
        val boundary = attempt.world.fingerprint()
        repeat(2) {
            assertEquals(kept, goals())
            killFromCover(man = 102, health = 20.0)
            attempt.world.soldier.pos = attempt.world.items.first { it.id == HIDDEN }.pos
            attempt.pass(1)
            attempt.step(quiet.copy(take = HIDDEN))
            assertEquals(Goals(lowestHealth = 20.0, cacheFound = true, coverKills = 2), goals())
            attempt.fall()
            attempt.retry()
            assertEquals(boundary, attempt.world.fingerprint())
        }
        assertEquals(kept, goals())
    }

    @Test
    fun `Loss retry · a hut that burns is named, and a retry forgets it`() {
        val attempt = Attempt(chowki7(), Rules.BASE, seed = 7)
        attempt.playTo("defend")
        attempt.world.foe(102)!!.pos = Vec2(84.0, 91.0)
        while (attempt.world.status == Status.PLAYING) attempt.step(quiet)
        val post = Post(ChowkiId.FIRE, Word.HUT.hinglish, hp = 0.0, maxHp = 100.0)
        assertEquals(listOf<LossCause>(LossCause.PostFell(post)), attempt.world.loss?.causes)
        assertEquals(1, attempt.world.events.count { it is PostLost })
        assertEquals(LossText("The post is lost", listOf("Signal hut: health 0 / 100"), advice = null), attempt.world.lossReport(0.0)?.text(Language.ENGLISH))
        attempt.retry()
        assertNull(attempt.world.loss)
    }

    @Test
    fun `Loss retry · three defeats and a win pay once, and the defeats pay nothing`() {
        for (difficulty in listOf(Difficulty.JAWAN, Difficulty.SHERDIL)) {
            val attempt = night(difficulty)
            var profile = Profile(Language.HINDI)
            for (step in listOf("reach", "plant", "defend")) {
                attempt.playTo(step)
                attempt.fall()
                repeat(2) { profile = profile.after(attempt, number = 5) }
                assertEquals(Profile(Language.HINDI), profile)
                attempt.retry()
            }
            assertEquals(profile, profile.after(attempt, number = 5), "Nothing is paid while he still plays")
            attempt.win()
            assertEquals(3, attempt.run)
            // The last tick comes again, also after the game was closed and opened.
            profile = profile.after(attempt, number = 5)
            val opened = assertNotNull(Profile.read(profile.write()))
            assertEquals(1, opened.claimed.size)
            assertEquals(opened, opened.after(attempt, number = 5))

            // An older checkpoint of this attempt is won again.
            val again = night(difficulty).apply { win() }
            assertEquals(opened, opened.after(again, number = 5))
        }
    }

    @Test
    fun `Loss retry · a mission pays once whatever number the attempt has, and another mission pays too`() {
        val lost = night().apply { fall() }
        val won = night().apply { win() }
        val nobody = Profile()

        // The number changes on the retry, and later he plays the same night from the start.
        val paid = nobody.after(lost, number = 1).after(won, number = 2)
        assertEquals(setOf(Claim(2, "chowki7_won")), paid.claimed)
        assertEquals(paid, paid.after(won, number = 3))

        // A number that a lost night or another result has used already still pays.
        val used = nobody.copy(claimed = setOf(Claim(1, "chowki7_crate")))
        assertEquals(used.claimed + Claim(1, "chowki7_won"), used.after(lost, number = 1).after(won, number = 1).claimed)

        val again = chowki7()
        val other = Attempt(again.copy(scenario = again.scenario.copy(id = "other")), Rules.BASE, seed = 7).apply { win() }
        assertEquals(paid.claimed + Claim(2, "other_won"), paid.after(other, number = 2).claimed)
    }

    @Test
    fun `Loss retry · tying the same man again and again pays nothing until the night is won, and then once`() {
        // The button alone ties him here. How a man is tied is tested where that rule lives.
        val ties = Rules.BASE.with(Stage.ITEMS) { if (it.controls.tie) it.events += Tied(101) }
        var attempt = night(rules = ties)
        var izzat = 50
        repeat(3) {
            attempt.step(quiet.copy(tie = true))
            attempt.fall()
            izzat = izzatAfter(izzat, attempt.deeds)
            attempt.retry()
            attempt.step(quiet.copy(tie = true))
            attempt.fall()
            izzat = izzatAfter(izzat, attempt.deeds)
            attempt = attempt.startOver()
        }
        assertEquals(50, izzat)
        // One night in which he ties him, loses, ties him again and wins.
        attempt.step(quiet.copy(tie = true))
        attempt.fall()
        attempt.retry()
        attempt.step(quiet.copy(tie = true))
        attempt.win()
        assertEquals(listOf(Deed(101, DeedKind.TIE)), attempt.deeds)
        assertEquals(52, izzatAfter(izzat, attempt.deeds))
        assertEquals(emptyList(), attempt.startOver().deeds)
    }

    @Test
    fun `Loss retry · the armoury door is shut again after a retry from before it, and stays open after one from later`() {
        val attempt = FirstNight.attempt(seed = 7)
        val player = Player()
        val shut = { attempt.world.cover.any { it.id == ARMOURY_DOOR } }
        assertTrue(shut())
        // He falls on the doorstep, right after he pushed it open. The next step has not begun.
        while (shut()) attempt.step(player.work(attempt.world))
        assertEquals("reach", attempt.stepId)
        repeat(2) {
            attempt.fall()
            attempt.retry()
            assertTrue(shut(), "It is open before he has been there")
            val again = Player()
            while (shut()) attempt.step(again.work(attempt.world))
        }
        while (attempt.stepId == "reach") attempt.step(player.work(attempt.world))
        repeat(2) {
            attempt.fall()
            attempt.retry()
            assertEquals("plant", attempt.stepId)
            assertFalse(shut(), "It shut behind him")
        }
        attempt.fall()
        assertTrue(attempt.startOver().world.cover.any { it.id == ARMOURY_DOOR }, "A new night has the door shut")
    }

    @Test
    fun `Loss retry · a win in practice pays nothing and leaves the pay for the campaign`() {
        val practice = Attempt(chowki7(), Rules.BASE, seed = 7, slot = SaveSlot.PRACTICE).apply { win() }
        val practised = Profile().after(practice, number = 1)
        assertEquals(Profile(), practised)
        val paid = practised.after(night().apply { win() }, number = 2)
        assertEquals(setOf(Claim(2, "chowki7_won")), paid.claimed)
        assertEquals(paid, paid.after(practice, number = 3))
    }

    @Test
    fun `Loss retry · he can always start over, and on the hardest level that is the only choice`() {
        for (difficulty in Difficulty.entries) {
            val attempt = night(difficulty)
            // The first loss offers the same as the fourth.
            repeat(4) {
                attempt.fall()
                val offered = if (difficulty == Difficulty.SHERDIL) listOf(Word.RESTART) else listOf(Word.RETRY, Word.RESTART)
                assertEquals(offered, attempt.world.lossChoices(), "$difficulty")
                attempt.retry()
            }
        }
    }

    @Test
    fun `Loss retry · starting over gives his full health back where a retry keeps the little he had`() {
        val attempt = night()
        attempt.world.soldier.hp = 7.0
        attempt.playTo("plant")
        attempt.fall()
        attempt.retry()
        assertEquals(7.0, attempt.world.soldier.hp)
        attempt.fall()

        val over = attempt.startOver()
        assertEquals(0L to 0, over.world.tick to over.run)
        assertEquals(chowki7().start(7).soldier.hp, over.world.soldier.hp)
        assertEquals("reach", over.stepId)
    }

    @Test
    fun `Loss retry · after a lost and retried night the same mission starts over like a night nobody has played`() {
        val lost = FirstNight.attempt(seed = 7)
        val player = Player()
        fun lose() {
            repeat(300) { lost.step(player.work(lost.world)) }
            lost.spoil()
            if (lost.world.status == Status.PLAYING) lost.fall()
        }
        lose()
        lost.retry()
        lose()

        val nights = listOf(lost.startOver(), FirstNight.attempt(seed = 7))
        // The careful player holds the trench, so they shoot at him.
        val players = nights.map(::Shelf)
        var shots = 0
        while (players[1].playing) {
            players.forEach { it.step() }
            shots += nights[1].world.events.count { it is Event.Shot && it.target == 0L }
            assertEquals(nights[1].world.fingerprint(), nights[0].world.fingerprint(), "Tick ${nights[1].world.tick}")
        }
        assertTrue(shots > 0, "Nobody shot at him")
        assertTrue(nights[1].world.status != Status.PLAYING, "It never ended")
    }

    @Test
    fun `Loss retry · a mission that was paid pays nothing more after starting over`() {
        val lost = night().apply { playTo("defend"); fall() }
        val won = night().apply { win() }
        val paid = Profile().after(lost, number = 1).after(won, number = 2)
        assertEquals(1, paid.claimed.size)
        val again = won.startOver().apply { fall() }
        val over = again.startOver().apply { win() }
        assertEquals(paid, paid.after(again, number = 3).after(over, number = 4))
    }
}
