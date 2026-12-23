package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReloadTest {
    @Test
    fun `Reload · firing empties the magazine`() {
        val world = duel()
        val gun = world.soldier.gun!!
        world.soldier.ammo.take(Calibre.MM556, 90)
        var shots = 0
        var dry = 0
        repeat(20 * TICKS_PER_SECOND) {
            val events = world.play()
            val fired = events.count { it is Event.Shot }
            shots += fired
            assertEquals(20 - shots, gun.rounds, "Tick ${world.tick}")
            val ranOut = events.count { it is Event.Dry }
            assertEquals(if (fired > 0 && gun.rounds == 0) 1 else 0, ranOut, "Tick ${world.tick}")
            dry += ranOut
        }
        assertEquals(20, shots)
        assertEquals(1, dry)
        assertEquals(1, world.visible.size, "The foe is still there to be shot at")
    }

    @Test
    fun `Reload · a last round is fired once even when two are due`() {
        val world = armed(Weapon.AK, rounds = 1, reserve = 0)
        while (!world.soldier.ready) world.play(Input(holdFire = true))
        val gun = world.soldier.gun!!
        gun.mode = FireMode.AUTO
        // A tenth of a second late, it owes two rounds in this tick.
        gun.cooldown = -0.1
        val events = world.play()
        assertEquals(1, events.count { it is Event.Shot })
        assertEquals(1, events.count { it is Event.Dry })
        assertEquals(0, gun.rounds)
    }

    private val reloading = Input(holdFire = true, reload = true)

    @Test
    fun `Reload · stages and time`() {
        val world = duel()
        val soldier = world.soldier
        val gun = soldier.gun!!
        gun.rounds = 0
        val happened = mutableListOf<Pair<Int, Event>>()
        val stages = mutableListOf<ReloadStage?>()
        for (tick in 1..80) {
            // One press is enough.
            world.play(if (tick == 1) reloading else Input(holdFire = true)).forEach { happened += tick to it }
            stages += (soldier.action as? Action.Reload)?.stage
            assertEquals(if (tick < 72) 0 to 90 else 20 to 70, gun.rounds to soldier.ammo[Calibre.MM556], "Tick $tick")
        }
        val expected = listOf(1 to Event.ReloadStarted(gun.weapon), 22 to Event.ReloadMid(gun.weapon), 72 to Event.ReloadDone(gun.weapon))
        assertEquals(expected, happened)
        // Three tenths of 72 ticks is 21.6 and eight tenths is 57.6.
        val lengths = stages.groupingBy { it }.eachCount()
        assertEquals(mapOf(ReloadStage.START to 21, ReloadStage.MID to 36, ReloadStage.END to 14, null to 9), lengths)
        assertEquals(stages.sortedBy { it?.ordinal ?: 9 }, stages, "The stages come in order")
    }

    @Test
    fun `Reload · every gun takes its authored time`() {
        val authored = Design.table("weapons").asJsonArray.associate { it.asJsonObject.need("id").asString to it.asJsonObject.need("reload").asBigDecimal }
        for (weapon in Weapon.entries - Weapon.KHUKRI) {
            val total = exactTicks(authored.getValue(weapon.id))
            assertEquals(total, reloadTicks(weapon), weapon.id)
            for (done in 0..total) {
                val stage = if (done * 10 >= total * 8) ReloadStage.END else if (done * 10 >= total * 3) ReloadStage.MID else ReloadStage.START
                assertEquals(stage, reloadStage(total, total - done), "${weapon.id} after $done of $total ticks")
            }

            // One round in reserve, so a gun fed round by round is done after one action too.
            val world = armed(weapon, rounds = 0, reserve = 1)
            val took = (1..300).first { Event.ReloadDone(weapon) in world.play(reloading) }
            assertEquals(total, took, weapon.id)
            assertEquals(1 to 0, world.soldier.gun!!.rounds to world.soldier.ammo[weapon.calibre!!], "Only what the reserve holds, ${weapon.id}")
        }
    }

    @Test
    fun `Reload · a needless or impossible reload never starts`() {
        fun refused(why: String, setUp: (World) -> Unit) {
            val world = duel().also(setUp)
            val before = world.soldier.action
            val rounds = world.allRounds(Calibre.MM556)
            assertTrue(world.play(reloading).none { it is Event.ReloadStarted }, why)
            assertEquals(before?.javaClass, world.soldier.action?.javaClass, why)
            assertEquals(rounds, world.allRounds(Calibre.MM556), why)
        }
        refused("The magazine is full") {}
        refused("Nothing in reserve") {
            it.soldier.gun!!.rounds = 0
            it.soldier.ammo.take(Calibre.MM556, 90)
        }
        refused("He is drawing another gun") {
            it.soldier.gun!!.rounds = 0
            it.soldier.action = Action.Swap(Slot.SIDE, 9)
        }
        refused("A khukri has no magazine") { it.soldier.hand = Slot.KHUKRI }
        refused("He is dead") {
            it.soldier.gun!!.rounds = 0
            it.soldier.hp = 0.0
        }
    }

    @Test
    fun `Reload · a dead man fills no gun`() {
        val world = armed(Weapon.INSAS, rounds = 0, reserve = 90)
        repeat(71) { world.play(reloading) }
        world.soldier.hp = 0.0
        assertTrue(world.play(reloading).none { it is Event.ReloadDone })
        assertEquals(0 to 90, world.soldier.gun!!.rounds to world.soldier.ammo[Calibre.MM556])
    }

    @Test
    fun `Reload · one gun's reload never fills another`() {
        val world = armed(Weapon.LMG, rounds = 0, reserve = 150)
        val pistol = world.newGun(Weapon.PISTOL, rounds = 0)
        putGun(world.soldier, pistol)
        world.soldier.ammo.add(Calibre.MM9, 26)
        repeat(100) { world.play(reloading) }
        world.soldier.hand = Slot.SIDE
        world.play(Input(holdFire = true))
        assertNull(world.soldier.action)
        repeat(100) { world.play(Input(holdFire = true)) }
        assertEquals(0, pistol.rounds)
        assertEquals(150 to 26, world.allRounds(Calibre.MM762) to world.allRounds(Calibre.MM9))
    }

    @Test
    fun `Reload · the gun being loaded counts in the fingerprint`() {
        fun loading(serial: Long) = duel().also { it.soldier.action = Action.Reload(serial, ReloadStage.MID, 9) }
        assertEquals(loading(5).fingerprint(), loading(5).fingerprint())
        assertNotEquals(loading(5).fingerprint(), loading(6).fingerprint())
    }

    @Test
    fun `Reload · roll or swap cancels unchanged`() {
        for ((ticks, stage) in listOf(10 to ReloadStage.START, 40 to ReloadStage.MID, 71 to ReloadStage.END)) {
            fun halfway() = duel().also { world ->
                world.soldier.gun!!.rounds = 4
                repeat(ticks) { world.play(reloading) }
                assertEquals(stage, (world.soldier.action as Action.Reload).stage)
            }
            val swapping = halfway()
            val rifle = swapping.soldier.gun!!
            assertEquals(listOf<Event>(Event.ReloadCancelled(Weapon.INSAS)), swapping.play(Input(holdFire = true, swap = Slot.SIDE)))
            repeat(90) { swapping.play(Input(holdFire = true)) }
            assertEquals(Slot.SIDE, swapping.soldier.hand)
            assertEquals(4 to 90, rifle.rounds to swapping.soldier.ammo[Calibre.MM556], "Swap at $stage")

            val rolling = halfway()
            assertEquals(listOf<Event>(Event.ReloadCancelled(Weapon.INSAS)), rolling.play(Input(holdFire = true, roll = true)))
            assertTrue(rolling.soldier.action is Action.Roll)
            repeat(90) { rolling.play(Input(holdFire = true)) }
            assertEquals(4 to 90, rolling.soldier.gun!!.rounds to rolling.soldier.ammo[Calibre.MM556], "Roll at $stage")
        }
    }

    @Test
    fun `Reload · hands are free when idle or done with a reload they could give up`() {
        val world = armed(Weapon.LMG, rounds = 10, reserve = 150)
        assertTrue(freeHands(world))
        assertTrue(world.events.isEmpty())
        world.play(reloading)
        assertTrue(freeHands(world))
        assertNull(world.soldier.action)

        repeat(91) { world.play(if (it == 0) reloading else Input()) }
        val belt = world.soldier.action
        assertFalse(freeHands(world), "A belt past its middle holds even a man who wants to roll")
        assertEquals(belt, world.soldier.action)

        val swap = Action.Swap(Slot.KHUKRI, 5)
        world.soldier.action = swap
        assertFalse(freeHands(world))
        assertEquals<Action?>(swap, world.soldier.action)
    }

    /** What the gun and the reserve hold after one press of reload has run its course. */
    private fun reloaded(weapon: Weapon, rounds: Int, reserve: Int): Pair<Int, Int> {
        val world = armed(weapon, rounds, reserve)
        repeat(200) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
        assertNull(world.soldier.action)
        return world.soldier.gun!!.rounds to world.soldier.ammo[weapon.calibre!!]
    }

    @Test
    fun `Reload · one stays in the chamber`() {
        assertEquals(21 to 70, reloaded(Weapon.INSAS, rounds = 1, reserve = 90), "The extra round leaves the reserve too")
        assertEquals(20 to 70, reloaded(Weapon.INSAS, rounds = 0, reserve = 90))
        assertEquals(20 to 0, reloaded(Weapon.INSAS, rounds = 1, reserve = 19))
        assertEquals(100 to 51, reloaded(Weapon.LMG, rounds = 1, reserve = 150))

        val closedBolt = listOf(Weapon.PISTOL, Weapon.SMG, Weapon.INSAS, Weapon.AK, Weapon.CARBINE, Weapon.DMR)
        for (weapon in Weapon.entries.filter { it.magazine > 1 && it.feed != Feed.PER_ROUND }) {
            val extra = if (weapon in closedBolt) 1 else 0
            assertEquals(weapon.magazine + extra, reloaded(weapon, rounds = 1, weapon.calibre!!.carry).first, weapon.id)
            assertEquals(weapon.magazine, reloaded(weapon, rounds = 0, weapon.calibre.carry).first, weapon.id)
        }
    }

    @Test
    fun `Reload · single rounds allow firing mid-reload`() {
        // Seconds for each round in whole ticks: 0.55 and 0.9.
        for ((weapon, each) in listOf(Weapon.SHOTGUN to 17, Weapon.SNIPER to 27)) {
            val calm = armed(weapon, rounds = 0, reserve = 20)
            val done = mutableListOf<Int>()
            for (tick in 1..each * 6) {
                val events = calm.play(if (tick == 1) reloading else Input(holdFire = true))
                assertEquals(minOf(5, tick / each), calm.soldier.gun!!.rounds, "${weapon.id}, tick $tick")
                if (Event.ReloadDone(weapon) in events) done += tick
            }
            assertEquals(listOf(5 * each), done, "Done once, when it is full")
            assertEquals(15, calm.soldier.ammo[weapon.calibre!!])

            val short = armed(weapon, rounds = 0, reserve = 2)
            repeat(each * 3) { short.play(if (it == 0) reloading else Input(holdFire = true)) }
            assertEquals(2, short.soldier.gun!!.rounds, "The reserve is empty")
            assertNull(short.soldier.action)

            val fight = armed(weapon, rounds = 0, reserve = 20)
            val settled = exactTicks(weapon.settle.toBigDecimal())
            val shot = (1..200).first { tick -> fight.play(Input(reload = tick == 1)).any { it is Event.Shot } }
            // He has been aiming all along, so he fires in the first tick with a round inside and a steady hand.
            assertEquals(maxOf(each + 1, settled), shot, weapon.id)
            assertTrue(Event.ReloadCancelled(weapon) in fight.events)
            assertNull(fight.soldier.action)
            assertEquals(shot / each - 1, fight.soldier.gun!!.rounds)
            assertEquals(20 - shot / each, fight.soldier.ammo[weapon.calibre])
        }
    }

    @Test
    fun `Reload · a full magazine must be finished before the gun fires`() {
        val world = armed(Weapon.INSAS, rounds = 4, reserve = 90)
        repeat(72) { tick -> assertTrue(world.play(Input(reload = tick == 0)).none { it is Event.Shot }) }
        assertEquals(21, world.soldier.gun!!.rounds)
    }

    @Test
    fun `Reload · belt cannot be cancelled after half`() {
        // Three of the six seconds are 90 ticks.
        for ((elapsed, given) in listOf(87 to true, 90 to true, 91 to false, 93 to false)) {
            for (way in listOf("swap", "roll")) {
                val world = armed(Weapon.LMG, rounds = 10, reserve = 150)
                val belt = world.soldier.gun!!
                putGun(world.soldier, world.newGun(Weapon.PISTOL))
                repeat(elapsed) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
                val events = world.play(if (way == "swap") Input(holdFire = true, swap = Slot.SIDE) else Input(holdFire = true, roll = true))
                assertEquals(given, Event.ReloadCancelled(Weapon.LMG) in events, "A $way after $elapsed ticks")
                if (way == "roll") assertEquals(given, world.soldier.action is Action.Roll, "A roll after $elapsed ticks")
                assertEquals(given, world.soldier.action !is Action.Reload, "A $way after $elapsed ticks")
                repeat(180 - elapsed) { world.play(Input(holdFire = true)) }
                assertEquals(if (given) 10 else 100, belt.rounds, "A $way after $elapsed ticks")
                assertEquals(160, world.allRounds(Calibre.MM762))
            }
        }
    }

    @Test
    fun `Reload · a roll between shells keeps the shells already loaded`() {
        val world = armed(Weapon.SHOTGUN, rounds = 0, reserve = 20)
        // Two shells take 17 ticks each, and the third is on its way.
        repeat(40) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
        assertEquals(listOf<Event>(Event.ReloadCancelled(Weapon.SHOTGUN)), world.play(Input(holdFire = true, roll = true)))
        repeat(60) { world.play(Input(holdFire = true)) }
        assertNull(world.soldier.action)
        assertEquals(2 to 18, world.soldier.gun!!.rounds to world.soldier.ammo[Calibre.BORE12])
    }

    @Test
    fun `Reload · a swap held through a locked belt never fires`() {
        val belt = armed(Weapon.LMG, rounds = 10, reserve = 150)
        putGun(belt.soldier, belt.newGun(Weapon.PISTOL))
        repeat(91) { belt.play(if (it == 0) reloading else Input(holdFire = true)) }
        val swap = Input(holdFire = true, swap = Slot.SIDE)
        repeat(150) { belt.play(swap) }
        assertEquals(Slot.LONG0, belt.soldier.hand, "A refused swap does not wait for the belt")
        belt.play(Input(holdFire = true))
        repeat(12) { belt.play(swap) }
        assertEquals(Slot.SIDE, belt.soldier.hand, "A new press does")
    }

    @Test
    fun `Reload · auto reload follows the setting`() {
        val chosen = Difficulty.entries.associateWith { Options(it).autoReload }
        assertEquals(mapOf(Difficulty.RANGROOT to true, Difficulty.JAWAN to true, Difficulty.COMMANDO to false, Difficulty.SHERDIL to false), chosen)
        assertEquals(Difficulty.JAWAN, duel().options.difficulty)

        fun dry(options: Options) = duel(options).also { world ->
            world.soldier.gun!!.rounds = 2
            while (world.play().none { it is Event.Dry }) assertTrue(world.tick < 100, "It never ran dry")
        }
        for (options in listOf(Options(Difficulty.RANGROOT), Options(Difficulty.COMMANDO, autoReload = true))) {
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), dry(options).play(), "The tick after the last round")
        }
        for (options in listOf(Options(Difficulty.COMMANDO), Options(Difficulty.RANGROOT, autoReload = false))) {
            val world = dry(options)
            repeat(90) { assertTrue(world.play().isEmpty()) }
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), world.play(Input(reload = true)))
        }
    }

    @Test
    fun `Reload · auto reload fills every kind of gun, but only once it is empty`() {
        val feeds = mapOf(Weapon.SHOTGUN to Feed.PER_ROUND, Weapon.SNIPER to Feed.PER_ROUND, Weapon.LMG to Feed.BELT, Weapon.DMR to Feed.CLOSED_BOLT)
        // The ticks until it is full: five rounds of 0.55 or 0.9 seconds, a belt of 6 and a magazine of 2.8.
        val times = mapOf(Weapon.SHOTGUN to 5 * 17, Weapon.SNIPER to 5 * 27, Weapon.LMG to 180, Weapon.DMR to 84)
        for ((weapon, feed) in feeds) for (auto in listOf(true, false)) {
            val why = "${weapon.id}, auto reload $auto"
            assertEquals(feed, weapon.feed)
            val reserve = weapon.calibre!!.carry
            val world = armed(weapon, rounds = 2, reserve, Options(autoReload = auto))
            val gun = world.soldier.gun!!
            while (gun.rounds == 2) world.play().also { assertTrue(world.tick < 200, "$why never fired") }
            assertEquals(1, gun.rounds, why)
            repeat(200) { assertTrue(world.play(Input(holdFire = true)).none { it is Event.ReloadStarted }, "$why with one round left") }
            assertEquals(1 to reserve, gun.rounds to world.soldier.ammo[weapon.calibre], why)
            assertNull(world.soldier.action, why)

            while (world.play().none { it is Event.Dry }) assertTrue(world.tick < 400, "$why never ran dry")
            val events = (1..times.getValue(weapon)).map { world.play(Input(holdFire = true)) }
            if (auto) {
                assertEquals(listOf<Event>(Event.ReloadStarted(weapon)), events.first(), "$why, the tick after the last round")
                assertTrue(events.dropLast(1).none { Event.ReloadDone(weapon) in it } && Event.ReloadDone(weapon) in events.last(), why)
                assertEquals(weapon.magazine to reserve - weapon.magazine, gun.rounds to world.soldier.ammo[weapon.calibre], why)
            } else {
                assertTrue(events.all { it.isEmpty() }, why)
                assertEquals(0 to reserve, gun.rounds to world.soldier.ammo[weapon.calibre], why)
            }
        }
    }

    private fun List<Event>.warnings() = filterIsInstance<Event.LowMagazine>()

    @Test
    fun `Reload · low magazine warns once`() {
        val world = armed(Weapon.INSAS, rounds = 20, reserve = 40)
        val gun = world.soldier.gun!!
        for (magazine in 1..2) {
            while (gun.rounds > 0) {
                val before = gun.rounds
                val expected = if (before == 6) listOf(Event.LowMagazine(Weapon.INSAS, 5)) else emptyList()
                val warned = world.play().warnings()
                if (gun.rounds < before) assertEquals(expected, warned, "Magazine $magazine, from $before") else assertTrue(warned.isEmpty())
            }
            repeat(72) { world.play(if (it == 0) reloading else Input()) }
            assertEquals(20, gun.rounds)
        }

        val late = armed(Weapon.INSAS, rounds = 5, reserve = 0)
        repeat(90) { assertTrue(late.play().warnings().isEmpty(), "He starts at the line and never crosses it") }
        assertEquals(0, late.soldier.gun!!.rounds)
    }

    @Test
    fun `Reload · shells fired as they are loaded do not repeat the warning`() {
        val world = armed(Weapon.SHOTGUN, rounds = 2, reserve = 30)
        val gun = world.soldier.gun!!
        fun shoot() = buildList {
            do addAll(world.play()) while (none { it is Event.Shot })
        }
        assertEquals(listOf(Event.LowMagazine(Weapon.SHOTGUN, 1)), shoot().warnings())
        repeat(4) {
            world.play(reloading)
            while (gun.rounds < 2) world.play(Input(holdFire = true))
            val events = shoot()
            assertTrue(Event.ReloadCancelled(Weapon.SHOTGUN) in events)
            assertEquals(1, gun.rounds)
            assertTrue(events.warnings().isEmpty())
        }
        world.play(reloading)
        while (world.soldier.action != null) world.play(Input(holdFire = true))
        assertEquals(5, gun.rounds)
        val last = buildList { while (gun.rounds > 0) addAll(world.play()) }
        assertEquals(1, last.warnings().size, "A finished reload renews it")
    }

    @Test
    fun `Reload · a quarter of the magazine is low, but one round alone is not`() {
        val lines = Weapon.entries.filter { it.firstMode != null }.associateWith { weapon -> (0..weapon.magazine).lastOrNull { Gun(1, weapon, it).low } }
        val expected = mapOf(
            Weapon.PISTOL to 3, Weapon.SMG to 8, Weapon.SHOTGUN to 1, Weapon.INSAS to 5, Weapon.AK to 7, Weapon.CARBINE to 7,
            Weapon.LMG to 25, Weapon.DMR to 2, Weapon.SNIPER to 1, Weapon.UBGL to null, Weapon.ROCKET to null,
        )
        assertEquals(expected, lines)
        assertTrue(Gun(1, Weapon.INSAS, 0).low)
    }

    @Test
    fun `Reload · a reload left over from another gun is given up in silence`() {
        val world = armed(Weapon.LMG, rounds = 10, reserve = 150)
        world.soldier.action = Action.Reload(gun = 999, ReloadStage.END, ticksLeft = 1)
        assertTrue(freeHands(world), "It is not this belt that is past its middle")
        assertNull(world.soldier.action)
        assertTrue(world.events.isEmpty())
    }

    @Test
    fun `Reload · a reload ends at once when its rounds are gone, even a belt past half`() {
        for ((weapon, elapsed) in listOf(Weapon.INSAS to 10, Weapon.INSAS to 70, Weapon.LMG to 100, Weapon.LMG to 178)) {
            fun loading(left: Int) = armed(weapon, rounds = 4, reserve = 50).also { world ->
                world.soldier.gun!!.warned = true
                repeat(elapsed) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
                world.soldier.ammo.take(weapon.calibre!!, 50 - left)
            }
            val name = "${weapon.id} after $elapsed ticks"
            val empty = loading(left = 0)
            assertEquals(listOf<Event>(Event.ReloadCancelled(weapon)), empty.play(Input(holdFire = true)), name)
            assertNull(empty.soldier.action, name)
            assertEquals(4, empty.soldier.gun!!.rounds, name)
            assertTrue(empty.soldier.gun!!.warned, "$name: nothing was loaded, so the warning is not due again")

            val one = loading(left = 1)
            repeat(180) { one.play(Input(holdFire = true)) }
            assertEquals(5, one.soldier.gun!!.rounds, "$name: a single round is still worth loading")
        }
    }

    @Test
    fun `Reload · rounds gone before the last tick leave nothing to finish`() {
        for (weapon in listOf(Weapon.INSAS, Weapon.LMG, Weapon.SHOTGUN)) {
            val world = armed(weapon, rounds = 1, reserve = 30)
            repeat(reloadTicks(weapon) - 1) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
            world.soldier.ammo.take(weapon.calibre!!, 30)
            assertEquals(listOf<Event>(Event.ReloadCancelled(weapon)), world.play(Input(holdFire = true)), weapon.id)
            assertNull(world.soldier.action, weapon.id)
            assertEquals(1, world.soldier.gun!!.rounds, weapon.id)
        }
    }

    @Test
    fun `Reload · rounds he walks over in the tick his last ones fall keep the reload going`() {
        val world = armed(Weapon.INSAS, rounds = 4, reserve = 50)
        val pile = "ammo_5.56_ball"
        val spill = Rules.BASE.with(Stage.FIRE) {
            it.soldier.ammo.take(Calibre.MM556, 50)
            putDown(it, pile, 50)
            it.addItem(pile, it.soldier.pos, 30)
        }
        repeat(10) { world.play(if (it == 0) reloading else Input(holdFire = true)) }
        spill.step(world, Input(holdFire = true))
        assertEquals(listOf<Event>(Event.Dropped(pile, 50), Event.Picked(pile, 30)), world.events)
        repeat(reloadTicks(Weapon.INSAS) - 11) { world.play(Input(holdFire = true)) }
        assertEquals(listOf<Event>(Event.ReloadDone(Weapon.INSAS)), world.events)
        assertEquals(21 to 13, world.soldier.gun!!.rounds to world.soldier.ammo[Calibre.MM556])
    }

    @Test
    fun `Reload · an overfull gun finishes with the rounds it has`() {
        for (weapon in listOf(Weapon.SHOTGUN, Weapon.SNIPER, Weapon.INSAS, Weapon.LMG)) {
            val world = armed(weapon, rounds = weapon.magazine + 2, reserve = 10)
            world.soldier.action = Action.Reload(world.soldier.gun!!.serial, ReloadStage.END, ticksLeft = 1)
            assertEquals(listOf<Event>(Event.ReloadDone(weapon)), world.play(Input(holdFire = true)), weapon.id)
            assertNull(world.soldier.action, weapon.id)
            assertEquals(weapon.magazine + 2 to 10, world.soldier.gun!!.rounds to world.soldier.ammo[weapon.calibre!!], weapon.id)
        }
    }
}
