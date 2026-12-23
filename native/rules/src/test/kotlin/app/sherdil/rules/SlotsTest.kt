package app.sherdil.rules

import app.sherdil.rules.scenarios.range
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class SlotsTest {
    private fun World.carried() = Slot.entries.map { soldier[it]?.weapon }

    @Test
    fun `Slots · two long, one sidearm, one khukri`() {
        val world = range().world(seed = 7)
        val soldier = world.soldier
        assertEquals(Slot.LONG0, soldier.hand)
        assertEquals(listOf(Weapon.INSAS, null, Weapon.PISTOL, null), world.carried())
        assertEquals(listOf(20, 13), listOf(Slot.LONG0, Slot.SIDE).map { soldier[it]?.rounds })
        assertFalse(soldier.heavyGun)

        assertFalse(putGun(soldier, world.newGun(Weapon.PISTOL)), "A second pistol has no place, even beside an empty long one")
        assertFalse(putGun(soldier, soldier.gun!!), "The gun he holds cannot be in two places")
        val machineGun = world.newGun(Weapon.LMG, rounds = 7)
        assertTrue(putGun(soldier, machineGun))
        assertSame(machineGun, soldier[Slot.LONG1])
        assertEquals(7, machineGun.rounds)
        assertTrue(soldier.heavyGun, "A machine gun is heavy on his back too")
        assertFalse(putGun(soldier, world.newGun(Weapon.AK)), "A third long gun is refused")
        assertEquals(listOf(Weapon.INSAS, Weapon.LMG, Weapon.PISTOL, null), world.carried())

        repeat(swapTicks(Weapon.KHUKRI)) { Rules.BASE.step(world, Input(swap = Slot.KHUKRI)) }
        assertEquals(Slot.KHUKRI, soldier.hand)
        assertNull(soldier.gun)
        assertEquals(listOf(Weapon.INSAS, Weapon.LMG, Weapon.PISTOL, null), world.carried())
    }

    @Test
    fun `Slots · every weapon goes only where it fits`() {
        val authored = Design.table("weapons").asJsonArray.associate { it.asJsonObject.need("id").asString to it.asJsonObject.need("cls").asString }
        for (weapon in Weapon.entries - Weapon.KHUKRI) {
            val places = if (authored[weapon.id] == "pistol") listOf(Slot.SIDE) else listOf(Slot.LONG0, Slot.LONG1)
            for (slot in Slot.entries) {
                val world = range().world(seed = 7)
                val put = { world.soldier[slot] = world.newGun(weapon) }
                if (slot in places) put() else assertFailsWith<IllegalArgumentException>("${weapon.id} in $slot") { put() }
            }

            val empty = range().world(seed = 7).also { for (slot in listOf(Slot.LONG0, Slot.SIDE)) it.soldier[slot] = null }
            assertTrue(putGun(empty.soldier, empty.newGun(weapon)))
            assertEquals(weapon, empty.soldier[places.first()]?.weapon)

            val finder = range().world(seed = 7)
            val found = finder.newGun(weapon, rounds = 0)
            val item = finder.addItem(weapon.id, finder.soldier.pos, gun = found)
            assertTrue(takeGun(finder, finder.items.first { it.id == item }))
            assertSame(found, finder.soldier[places.last()], "The ground obeys the same places")
        }
    }

    @Test
    fun `Slots · swap time follows weight`() {
        val swap = Design.table("player").asJsonObject.need("swap").asJsonArray.map { it.asBigDecimal }
        val weights = Design.table("weapons").asJsonArray.associate { it.asJsonObject.need("id").asString to it.asJsonObject.need("weight").asBigDecimal }
        val light = weights.getValue("pistol")
        val span = weights.getValue("rocket") - light
        for (weapon in Weapon.entries) {
            // Multiplied through by the span of weights, so nothing is divided before the last step.
            val over = (weights.getValue(weapon.id) - light).max(BigDecimal.ZERO)
            val ticks = (swap[0] * span + (swap[1] - swap[0]) * over) * TICKS_PER_SECOND.toBigDecimal()
            assertEquals(ticks.divide(span, 0, RoundingMode.CEILING).toInt(), swapTicks(weapon), weapon.id)
        }
        val named = listOf(Weapon.PISTOL, Weapon.KHUKRI, Weapon.INSAS, Weapon.LMG, Weapon.ROCKET)
        assertEquals(listOf(12, 12, 18, 26, 27), named.map(::swapTicks))

        // The gun he draws sets the time, not the one he puts away.
        val world = duel()
        putGun(world.soldier, world.newGun(Weapon.LMG))
        for ((slot, ticks) in listOf(Slot.LONG1 to 26, Slot.SIDE to 12, Slot.LONG0 to 18, Slot.KHUKRI to 12)) {
            val took = (1..60).first {
                world.play(Input(holdFire = true, swap = slot.takeIf { _ -> it == 1 }))
                world.soldier.hand == slot
            }
            assertEquals(ticks, took, "$slot")
        }
    }

    @Test
    fun `Slots · swapping blocks fire until done`() {
        val world = duel()
        val soldier = world.soldier
        while (world.play().none { it is Event.Shot }) assertTrue(world.tick < 60, "The rifle never fired")
        val rifle = soldier.gun!!
        val rounds = rifle.rounds
        val pistol = soldier[Slot.SIDE]!!

        for (tick in 1..12) {
            assertSame(rifle, soldier.gun, "Still the rifle before tick $tick")
            // One tap is enough.
            val input = if (tick == 1) Input(swap = Slot.SIDE) else Input()
            assertTrue(world.play(input).none { it is Event.Shot }, "A shot in tick $tick of the swap")
        }
        assertSame(pistol, soldier.gun)
        assertNull(soldier.action)
        assertEquals(rounds, rifle.rounds)

        // Its 0.2 seconds of settling start only now that it is in his hand.
        val first = (1..60).first { world.play().any { event -> event is Event.Shot } }
        assertEquals(6, first)
        assertEquals(Weapon.PISTOL, world.events.filterIsInstance<Event.Shot>().single().weapon)
        assertEquals(12, pistol.rounds)
    }

    @Test
    fun `Slots · asking for an empty place changes nothing`() {
        val asking = duel()
        val plain = duel()
        repeat(60) {
            assertEquals(plain.play(), asking.play(Input(swap = Slot.LONG1)))
            assertNull(asking.soldier.action)
        }
        assertTrue(asking.soldier.gun!!.rounds < 20, "He fires all the while")
    }

    @Test
    fun `Slots · a dead man changes no gun`() {
        val fallen = duel().also { it.soldier.hp = 0.0 }
        fallen.play(Input(swap = Slot.SIDE))
        assertNull(fallen.soldier.action)

        val halfway = duel()
        repeat(11) { halfway.play(Input(swap = Slot.SIDE)) }
        halfway.soldier.hp = 0.0
        halfway.play(Input(swap = Slot.SIDE))
        assertEquals(Slot.LONG0, halfway.soldier.hand)
    }

    @Test
    fun `Slots · sidearm draw beats every long reload`() {
        // One reload action, which for the shotgun is one shell.
        val reloads = Design.table("weapons").asJsonArray.associate { it.asJsonObject.need("id").asString to it.asJsonObject.need("reload").asBigDecimal }
        val long = Weapon.entries.filter(Slot.LONG0::fits)
        assertEquals(10, long.size, "Launchers count too")
        val draw = swapTicks(Weapon.PISTOL)
        for (gun in long) {
            assertTrue(draw < exactTicks(reloads.getValue(gun.id)), "${gun.id} by the table")
            assertTrue(draw < reloadTicks(gun), "${gun.id} in play")
        }
    }

    /** Plays to the tick in which the rifle fires its last round. Both options are on unless said otherwise. */
    private fun ranDry(input: Input = Input(), options: Options = Options(autoSidearm = true), setUp: (World) -> Unit = {}): World {
        val world = duel(options).also(setUp)
        world.soldier.gun!!.rounds = 1
        do world.play(input) while (world.events.none { it is Event.Dry } && world.tick < 200)
        assertTrue(world.events.any { it is Event.Dry })
        return world
    }

    /** The same, when that last round kills the foe ahead. */
    private fun lastRoundKills(setUp: (World) -> Unit = {}): World = (0..20).firstNotNullOf { skipped ->
        ranDry { world ->
            world.foes[0].hp = 1.0
            repeat(skipped) { world.rng.next() }
            setUp(world)
        }.takeIf { world -> world.events.any { it is Event.Kill } }
    }

    private fun World.assertDraws(why: String) {
        assertEquals<Action?>(Action.Swap(Slot.SIDE, 12), soldier.action, why)
        assertTrue((1..12).flatMap { play() }.none { it is Event.ReloadStarted }, "The pistol comes before the reload")
        assertEquals(Slot.SIDE, soldier.hand, why)
    }

    private fun World.assertStays(why: String) {
        assertNull(soldier.action, why)
        repeat(30) { play() }
        assertEquals(Slot.LONG0, soldier.hand, why)
    }

    @Test
    fun `Slots · dry gun draws the sidearm only by rule`() {
        val drawn = ranDry()
        drawn.assertDraws("A foe is in sight")
        repeat(200) { drawn.play() }
        assertEquals(Slot.SIDE, drawn.soldier.hand, "It never goes back by itself")

        lastRoundKills { it.addFoe(FoeKind.BANDOOKCHI, Vec2(33.0, 25.0)) }.assertDraws("The last round killed one foe and another is in sight")
        ranDry(Input(swap = Slot.LONG0)).assertDraws("He asks for the gun he already holds")
        ranDry(Input(swap = Slot.LONG1)).assertDraws("A held button that swaps nothing is no choice")
        // Only a gun loaded round by round can fire while he asks for more.
        ranDry(Input(reload = true)) {
            it.soldier[Slot.LONG0] = it.newGun(Weapon.SHOTGUN)
            it.soldier.ammo.add(Weapon.SHOTGUN.calibre!!, 10)
            it.ahead(8.0)
            it.foes[0].hp = 1e6
        }.let {
            assertNull(it.soldier.action, "He asks for a reload")
            assertTrue(it.play(Input(reload = true)).any { event -> event is Event.ReloadStarted }, "He asks for a reload")
        }
        ranDry(Input(reload = true)) { it.soldier.ammo.take(Calibre.MM556, 90) }.assertDraws("He asks for a reload that he has no rounds for")

        ranDry(options = Options(autoSidearm = false)).assertStays("The setting is off")
        lastRoundKills().assertStays("The last round killed the only foe")
        lastRoundKills { world ->
            world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(33.0, 25.0)))!!.surrendered = true
        }.assertStays("The only man left has given up")
        ranDry { it.soldier[Slot.SIDE]!!.rounds = 0 }.assertStays("The pistol is empty")
        ranDry { it.soldier[Slot.SIDE] = null }.assertStays("There is no pistol")
    }

    /** The foe stands this far ahead. The pistol is good enough up to 23.87 metres, by its own numbers. */
    private fun World.ahead(metres: Double) {
        foes[0].pos = Vec2(30.0, 40.0 - metres)
    }

    @Test
    fun `Slots · he draws the pistol only at a man it can reach`() {
        fun World.assertDrawsAndFires(why: String, at: Long = 1) {
            assertDraws(why)
            val shots = (1..60).flatMap { play() }.filterIsInstance<Event.Shot>()
            assertTrue(shots.isNotEmpty() && shots.all { it.weapon == Weapon.PISTOL && it.target == at }, "$why, and he fires: $shots")
        }
        ranDry { it.ahead(23.8) }.assertDrawsAndFires("Just near enough")
        ranDry {
            it.ahead(20.0)
            it.foes[0].posture = Posture.PEEK
        }.assertDrawsAndFires("A man who peeks is worth a shot")

        for (metres in listOf(23.9, 33.0, 39.0)) {
            val far = ranDry { it.ahead(metres) }
            assertNull(far.soldier.action)
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), far.play(), "At $metres metres he loads the rifle instead")
            far.assertReloads()
        }

        // He has the far man in his sights when another steps out twenty metres away.
        // At 39 metres no pistol round can hit, so he passes the far man over, unless the player chose him.
        for (metres in listOf(33.0, 39.0)) for (why in listOf("seen first", "aiming at him", "tapped")) {
            val two = duel(Options(autoSidearm = true)).also { it.ahead(metres) }
            two.foes[0].aiming = why == "aiming at him"
            repeat(30) { two.play(Input(holdFire = true, tap = if (why == "tapped" && it == 0) 1 else null)) }
            val near = two.addFoe(FoeKind.BANDOOKCHI, Vec2(33.0, 20.2)).also { two.foe(it)!!.hp = 1e6 }
            two.soldier.gun!!.rounds = 1
            assertTrue(two.play().any { it is Event.Shot && it.target == 1L }, "The last rifle round goes to the far man")
            val name = "A near man beside one $metres metres away, $why"
            if (why == "seen first" || why == "aiming at him" && metres == 39.0) two.assertDrawsAndFires(name, at = near)
            else {
                assertNull(two.soldier.action, name)
                two.assertReloads()
            }
        }
    }

    /** The far man takes his last rifle round, and nobody is in reach of the pistol then. */
    private fun leftDry(options: Options = Options(autoSidearm = true), setUp: (World) -> Unit = {}) = ranDry(options = options) {
        it.ahead(33.0)
        it.foes[0].hp = 1e6
        it.soldier.ammo.take(Calibre.MM556, 1000)
        setUp(it)
    }.also { world ->
        repeat(40) { world.play() }
        assertNull(world.soldier.action, "Nobody is in reach")
        assertEquals(Slot.LONG0, world.soldier.hand, "Nobody is in reach")
    }

    @Test
    fun `Slots · with nothing left to load he draws as soon as a man comes in reach`() {
        fun World.comesNear(input: Input = Input(), ticks: Int = 2) = apply {
            ahead(20.0)
            repeat(ticks) { play(input) }
        }
        val near = leftDry().comesNear()
        assertTrue(near.soldier.action is Action.Swap || near.soldier.hand == Slot.SIDE, "He draws at once")
        val shots = (1..60).flatMap { near.play() }.filterIsInstance<Event.Shot>()
        assertTrue(shots.isNotEmpty() && shots.all { it.weapon == Weapon.PISTOL }, "And fires: $shots")

        // An empty rifle that he takes in his hand again is no better.
        repeat(2) { near.play(Input(swap = Slot.LONG0)) }
        repeat(60) { near.play() }
        assertEquals(Slot.SIDE, near.soldier.hand)

        leftDry().comesNear(Input(holdFire = true), ticks = 30).assertRifle("He holds his fire")
        leftDry(Options(autoSidearm = false)).comesNear(ticks = 30).assertRifle("The setting is off")
        leftDry { it.soldier[Slot.SIDE]!!.rounds = 0 }.comesNear(ticks = 30).assertRifle("The pistol is empty")
        val given = leftDry()
        given.foes[0].surrendered = true
        given.comesNear(ticks = 30).assertRifle("He has given up")

        // With rounds in reserve it is the player who loads, as before.
        val loads = leftDry(Options(autoSidearm = true, autoReload = false)) { it.soldier.ammo.add(Calibre.MM556, 1) }
        loads.comesNear(ticks = 30).assertRifle("He can still load")
        val loading = leftDry(Options(autoSidearm = true, autoReload = false)) { it.soldier.ammo.add(Calibre.MM556, 1) }
        loading.play(Input(reload = true))
        loading.comesNear(ticks = 5)
        assertTrue(loading.soldier.action is Action.Reload, "A man in reach does not make him give up a reload")
        // The very last of them fall away.
        loads.soldier.ammo.take(Calibre.MM556, 1000)
        repeat(20) { loads.play() }
        assertEquals(Slot.SIDE, loads.soldier.hand)

        // He never draws for a man he does not see, even one the player has tapped.
        val hidden = leftDry()
        hidden.play(Input(tap = 1))
        hidden.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(20.0, 30.0, 20.0, 1.0))
        hidden.ahead(20.0)
        repeat(3) { hidden.play() }
        assertTrue(1L !in hidden.visible)
        assertEquals(1L, hidden.soldier.aim.tapped)
        hidden.assertRifle("Nobody sees him")

        // A busy man finishes what he does.
        val rolls = leftDry()
        rolls.ahead(20.0)
        rolls.play(Input(mx = 1.0, roll = true))
        assertTrue(rolls.soldier.action is Action.Roll)
        repeat(90) { rolls.play() }
        assertEquals(Slot.SIDE, rolls.soldier.hand)
    }

    @Test
    fun `Slots · with any empty long gun he draws only when he has no rounds that fit it`() {
        for (weapon in Weapon.entries.filter(Slot.LONG0::fits)) for (canLoad in listOf(true, false)) {
            val world = duel(Options(autoReload = false, autoSidearm = true))
            val soldier = world.soldier
            soldier[Slot.LONG0] = world.newGun(weapon, 0)
            // He has rounds for this gun and no others, or for every gun but this one.
            for (calibre in Calibre.entries) {
                soldier.ammo.take(calibre, calibre.carry)
                if ((calibre == weapon.calibre) == canLoad) soldier.ammo.add(calibre, 1)
            }
            repeat(30) { world.play() }
            assertEquals(if (canLoad) Slot.LONG0 else Slot.SIDE, soldier.hand, "${weapon.id}, he can load it: $canLoad")
        }
    }

    private fun World.assertRifle(why: String) {
        assertNull(soldier.action, why)
        assertEquals(Slot.LONG0, soldier.hand, why)
    }

    @Test
    fun `Slots · a walking man draws only what he can fire as he walks`() {
        val walk = Input(mx = 0.4)
        val near = ranDry(walk) { it.ahead(20.0) }
        assertEquals<Action?>(Action.Swap(Slot.SIDE, 12), near.soldier.action)
        val shots = (1..60).flatMap {
            near.play(walk).also { assertEquals(Gait.WALK, near.soldier.gait) }
        }.filterIsInstance<Event.Shot>()
        assertTrue(shots.isNotEmpty() && shots.all { it.weapon == Weapon.PISTOL }, "He fires without stopping: $shots")

        // Standing still he would reach this man. As he walks the pistol would stay silent.
        val far = ranDry(walk) { it.ahead(22.0) }
        assertNull(far.soldier.action)
        assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), far.play(walk))
        repeat(reloadTicks(Weapon.INSAS)) { far.play(walk.copy(holdFire = true)) }
        assertEquals(Slot.LONG0 to 20, far.soldier.hand to far.soldier.gun!!.rounds)
    }

    private val blind = Input(aad = true, blind = true)

    /** He ducks behind a low wall with one rifle round and fires it blind. The foe is 15 metres away. */
    private fun firedBlind(options: Options = Options(autoReload = false, autoSidearm = true), setUp: (World) -> Unit = {}): World {
        val world = Scenario(
            "wall", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0),
            cover = listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(45.0, 49.0, 10.0, 0.4), id = 1)),
            foes = listOf(ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(50.0, 35.0))),
        ).world(seed = 7, options).also { it.foes[0].hp = 1e6 }.also(setUp)
        world.soldier.gun!!.rounds = 1
        repeat(5) { world.play(Input(aad = true)) }
        do world.play(blind) while (world.events.none { it is Event.Dry } && world.tick < 125)
        assertTrue(world.events.any { it is Event.Dry }, "He never fired his last round")
        assertEquals(Guard.DUCKED, world.soldier.guard)
        return world
    }

    /** The same, when that round kills the first man. */
    private fun blindKill(setUp: (World) -> Unit = {}): World = (0..60).firstNotNullOf { skipped ->
        firedBlind { world ->
            world.foes[0].hp = 1.0
            repeat(skipped) { world.rng.next() }
            setUp(world)
        }.takeIf { world -> world.events.any { it is Event.Kill } }
    }

    private fun World.second(pos: Vec2) = foe(addFoe(FoeKind.BANDOOKCHI, pos))!!.also { it.hp = 1e6 }

    @Test
    fun `Slots · his last blind round draws the pistol`() {
        fun World.shots(input: Input) = (1..90).flatMap { play(input) }.filterIsInstance<Event.Shot>().map { it.weapon to it.target }.toSet()
        fun World.assertDrawsBlind(why: String, at: Long = 2) {
            assertEquals<Action?>(Action.Swap(Slot.SIDE, 12), soldier.action, why)
            assertEquals(setOf(Weapon.PISTOL to at), shots(blind), "$why, and he fires it blind")
            assertEquals(Slot.SIDE to Guard.DUCKED, soldier.hand to soldier.guard, why)
        }
        fun World.assertStaysBlind(why: String) {
            assertNull(soldier.action, why)
            assertEquals(emptySet(), shots(blind), why)
            assertEquals(Slot.LONG0, soldier.hand, why)
        }
        firedBlind().assertDrawsBlind("A man in reach")
        firedBlind { it.foes[0].pos = Vec2(50.0, 26.2) }.assertDrawsBlind("Just near enough")
        firedBlind { it.foes[0].pos = Vec2(50.0, 26.1) }.assertStaysBlind("The pistol cannot reach him")
        firedBlind(Options(autoReload = false, autoSidearm = false)).assertStaysBlind("The setting is off")

        blindKill().assertStaysBlind("The round killed the only man")
        blindKill { it.second(Vec2(53.0, 33.0)) }.let { it.assertDrawsBlind("Another man is in reach", at = it.foes.last().id) }
        blindKill { it.second(Vec2(53.0, 33.0)).surrendered = true }.assertStaysBlind("The only man left has given up")

        // Crouched he could aim that far, but blind fire has no such help. This man stands in the open on his own side of the wall.
        firedBlind { it.foes[0].pos = Vec2(62.0, 72.0) }.let {
            assertTrue(2L in it.visible)
            it.assertStaysBlind("A man in sight, too far for a blind pistol")
        }

        // He draws although a civilian is in the way, and waits with the pistol ready until the line is clear.
        val crowded = blindKill {
            it.second(Vec2(56.0, 33.0))
            it.civilians += Civilian(90, Vec2(53.0, 41.5))
        }
        assertEquals(emptySet(), crowded.shots(blind))
        assertEquals(Slot.SIDE to Holding.CIVILIAN, crowded.soldier.hand to crowded.soldier.holding)
        crowded.civilians.clear()
        assertEquals(setOf(Weapon.PISTOL to crowded.foes.last().id), crowded.shots(blind))

        // He lets go of blind fire in the very next tick.
        assertEquals(setOf(Weapon.PISTOL to 2L), firedBlind().shots(Input()), "He rises and fires as usual")
        assertEquals(emptySet(), firedBlind().shots(Input(aad = true)), "He stays down and fires nothing")
    }

    @Test
    fun `Slots · down behind cover with nothing left to load, he draws when a man comes in blind reach later`() {
        fun later(input: Input = blind, reserve: Int = 0) = firedBlind {
            it.foes[0].pos = Vec2(50.0, 26.1)
            it.soldier.ammo.take(Calibre.MM556, 1000)
            if (reserve > 0) it.soldier.ammo.add(Calibre.MM556, reserve)
        }.also { world ->
            repeat(30) { world.play(blind) }
            world.assertRifle("Nobody is in reach")
            world.foes[0].pos = Vec2(50.0, 26.2)
            repeat(2) { world.play(input) }
        }
        val drawn = later()
        assertEquals(Guard.DUCKED, drawn.soldier.guard)
        assertTrue((drawn.soldier.action as? Action.Swap)?.to == Slot.SIDE, "He draws at once")
        val shots = (1..90).flatMap { drawn.play(blind) }.filterIsInstance<Event.Shot>()
        assertTrue(shots.isNotEmpty() && shots.all { it.weapon == Weapon.PISTOL }, "And fires it blind: $shots")
        later(reserve = 1).assertRifle("He can still load")
        later(Input(aad = true)).assertRifle("He only stays down")
    }

    private fun World.assertReloads() {
        repeat(reloadTicks(Weapon.INSAS) + 1) { play(Input(holdFire = true)) }
        assertEquals(Slot.LONG0 to 20, soldier.hand to soldier.gun!!.rounds)
    }

    @Test
    fun `Slots · the last kill of the only foe reloads the rifle`() {
        val world = lastRoundKills()
        assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), world.play())
    }

    @Test
    fun `Slots · an empty rifle he chose stays in his hand`() {
        val world = duel(Options(autoReload = false, autoSidearm = true))
        world.soldier.gun!!.rounds = 0
        repeat(60) { world.play() }
        assertEquals(Slot.LONG0, world.soldier.hand)
    }

    private val drop = Input(holdFire = true, drop = true)
    private val calm = Input(holdFire = true)

    @Test
    fun `Slots · a dropped gun keeps its rounds`() {
        val world = duel()
        val soldier = world.soldier
        val rifle = soldier.gun!!
        rifle.rounds = 7
        repeat(20) { world.play(drop) }
        val item = world.items.single()
        assertSame(rifle, item.gun)
        assertEquals(listOf("insas", 7, soldier.pos), listOf(item.itemId, rifle.rounds, item.pos))
        assertNull(soldier[Slot.LONG0])
        assertEquals(Slot.SIDE, soldier.hand, "The pistol is next, and one press drops one gun")

        repeat(2) {
            world.play(calm)
            world.play(drop)
            assertEquals(Slot.KHUKRI, soldier.hand)
        }
        assertEquals(listOf(Weapon.INSAS, Weapon.PISTOL), world.items.map { it.gun?.weapon }, "The khukri cannot be dropped")
        assertFalse(dropGun(world))
        assertEquals(97 to 39, world.allRounds(Calibre.MM556) to world.allRounds(Calibre.MM9))
    }

    @Test
    fun `Slots · a drop gives up a reload but never a swap or a locked belt`() {
        val reloading = duel().also { it.soldier.gun!!.rounds = 7 }
        repeat(40) { reloading.play(Input(holdFire = true, reload = true)) }
        assertEquals(listOf(Event.ReloadCancelled(Weapon.INSAS), Event.Dropped("insas", 1)), reloading.play(drop))
        assertEquals(7 to 90, reloading.items.single().gun!!.rounds to reloading.soldier.ammo[Calibre.MM556])

        val swapping = duel()
        swapping.play(Input(holdFire = true, swap = Slot.SIDE))
        assertFalse(dropGun(swapping))

        val belt = armed(Weapon.LMG, rounds = 7, reserve = 150)
        repeat(91) { belt.play(Input(holdFire = true, reload = true)) }
        assertFalse(dropGun(belt))
        assertTrue(belt.soldier.action is Action.Reload)
        assertTrue(swapping.items.isEmpty() && belt.items.isEmpty())
    }

    @Test
    fun `Slots · a dead man drops nothing`() {
        val world = duel().also { it.soldier.hp = 0.0 }
        assertFalse(dropGun(world))
        assertEquals(Weapon.INSAS, world.soldier.gun?.weapon)
        assertTrue(world.items.isEmpty())
    }

    /** Lays a gun this many metres to the east of him. */
    private fun World.lay(weapon: Weapon, rounds: Int, away: Double = 1.5): Item {
        val id = addItem(weapon.id, Vec2(soldier.pos.x + away, soldier.pos.y), gun = newGun(weapon, rounds))
        return items.first { it.id == id }
    }

    @Test
    fun `Slots · take a gun mid-fight`() {
        // Whichever long gun he holds is the one he gives up. With another weapon in hand it is the first.
        for ((hand, given) in listOf(Slot.LONG0 to Slot.LONG0, Slot.LONG1 to Slot.LONG1, Slot.SIDE to Slot.LONG0, Slot.KHUKRI to Slot.LONG0)) {
            val world = duel()
            val soldier = world.soldier
            putGun(soldier, world.newGun(Weapon.CARBINE, rounds = 9))
            soldier.hand = hand
            val old = soldier[given]!!
            old.rounds = 4
            val item = world.lay(Weapon.AK, rounds = 11)

            world.play(calm.copy(take = item.id))
            assertSame(item.gun, soldier[given], "With $hand in hand")
            assertEquals(11, soldier[given]!!.rounds)
            assertEquals(hand, soldier.hand)
            assertNull(soldier.action, "It takes one tick")
            val dropped = world.items.single()
            assertSame(old, dropped.gun)
            assertEquals(listOf("insas".takeIf { given == Slot.LONG0 } ?: "carbine", 4, soldier.pos), listOf(dropped.itemId, old.rounds, dropped.pos))
        }
    }

    @Test
    fun `Slots · a gun is taken only from the ground within two metres`() {
        val world = duel()
        val soldier = world.soldier
        val far = world.lay(Weapon.AK, 11, away = 3.0)
        world.play(calm.copy(take = far.id))
        assertNull(soldier[Slot.LONG1])

        val near = world.lay(Weapon.AK, 11, away = 2.0)
        world.play(calm)
        world.play(calm.copy(take = near.id))
        assertSame(near.gun, soldier[Slot.LONG1], "An empty place takes it and he gives nothing up")
        assertEquals(listOf(far), world.items)

        val before = world.fingerprint()
        assertFalse(takeGun(world, near), "It is already his")
        assertFalse(takeGun(world, Item(99, "ak", soldier.pos, 1, world.soldier[Slot.LONG1])), "It was never there")
        assertEquals(before, world.fingerprint())
        world.addItem("bandage", soldier.pos)
        assertFalse(takeGun(world, world.items.last()), "A bandage is no gun")
    }

    @Test
    fun `Slots · a refused take keeps a reload, and only a trade of that gun gives it up`() {
        fun reloading(weapon: Weapon, ticks: Int) = armed(weapon, rounds = 7, reserve = 150).also { world ->
            putGun(world.soldier, world.newGun(Weapon.CARBINE))
            repeat(ticks) { world.play(Input(holdFire = true, reload = true)) }
        }
        val refused = reloading(Weapon.INSAS, 40)
        assertFalse(takeGun(refused, refused.lay(Weapon.AK, 11, away = 3.0)))
        assertTrue(refused.soldier.action is Action.Reload)
        assertTrue(takeGun(refused, refused.lay(Weapon.PISTOL, 5)))
        assertTrue(refused.soldier.action is Action.Reload, "A pistol goes to his side and the rifle loads on")
        assertTrue(takeGun(refused, refused.lay(Weapon.AK, 11)))
        assertNull(refused.soldier.action)
        assertEquals(157, refused.allRounds(Calibre.MM556) - 30, "The carbine's 30 come on top")

        val belt = reloading(Weapon.LMG, 91)
        assertFalse(takeGun(belt, belt.lay(Weapon.AK, 11)))
        assertEquals(1, belt.items.size)
        val swapping = duel()
        swapping.play(calm.copy(swap = Slot.SIDE))
        assertFalse(takeGun(swapping, swapping.lay(Weapon.AK, 11)))
    }

    @Test
    fun `Slots · a man who rolls, climbs or gets up neither takes nor drops a gun`() {
        val roll = calm.copy(roll = true)
        val climb = calm.copy(climb = true)
        // With both places for long guns full he would have to trade, and with one empty he would not.
        for ((start, kinds) in listOf(roll to setOf("Roll", "Recover"), climb to setOf("Climb"))) for (full in listOf(true, false)) {
            val world = Scenario(
                "wall", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0),
                cover = listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(45.0, 49.0, 10.0, 0.4), id = 1)),
            ).world(seed = 7)
            val soldier = world.soldier
            if (full) putGun(soldier, world.newGun(Weapon.CARBINE, rounds = 9))
            soldier.gun!!.rounds = 4
            val item = world.lay(Weapon.AK, rounds = 11, away = 0.0)
            val seen = mutableSetOf<String>()
            for (tick in 0..60) {
                // The gun moves with him, so that only his hands can be the reason.
                item.pos = soldier.pos
                item.raised = soldier.raised
                val busy = soldier.action
                if (tick > 0 && busy == null) break
                val why = "${busy ?: start}, both places full: $full"
                if (busy != null) {
                    seen += busy::class.simpleName!!
                    val before = world.fingerprint()
                    assertTrue(soldier.near(item, REACH), why)
                    assertFalse(takeGun(world, item), why)
                    assertFalse(dropGun(world), why)
                    assertEquals(before, world.fingerprint(), why)
                }
                // Three men play the same tick. One presses nothing, one drops and one takes.
                val input = if (tick == 0) start else calm
                val idle = world.copy().also { it.play(input) }
                for (press in listOf(input.copy(drop = true), input.copy(take = item.id))) {
                    val pressed = world.copy()
                    assertEquals(idle.events, pressed.apply { play(press) }.events, why)
                    // One more tick without the button, and nothing at all is left of the press.
                    pressed.play(calm)
                    assertEquals(idle.copy().apply { play(calm) }.fingerprint(), pressed.fingerprint(), why)
                }
                world.play(input)
            }
            assertEquals(kinds, seen)
            assertNull(soldier.action)
            // Now his hands are free, and the same two presses work.
            val dropped = world.copy()
            dropped.play(calm.copy(drop = true))
            assertEquals(4, dropped.items.single { it.itemId == "insas" }.gun?.rounds)
            world.play(calm.copy(take = item.id))
            assertSame(item.gun, soldier[if (full) Slot.LONG0 else Slot.LONG1])
        }
    }

    @Test
    fun `Slots · a dead man takes nothing`() {
        val world = duel().also { it.soldier.hp = 0.0 }
        assertFalse(takeGun(world, world.lay(Weapon.AK, 11)))
        assertEquals(1, world.items.size)
    }

    @Test
    fun `Slots · another man's dry gun draws no pistol`() {
        // A foe with the same model fires his last round in every tick.
        val rules = Rules.BASE.with(Stage.AI) {
            it.events += Event.Shot(1, Weapon.INSAS, it.foes[0].pos, it.soldier.pos, it.soldier.id)
            it.events += Event.Dry(Weapon.INSAS)
        }
        for (rounds in listOf(20, 0)) {
            val world = duel(Options(autoReload = false, autoSidearm = true))
            world.soldier.gun!!.rounds = rounds
            repeat(20) { rules.step(world, Input()) }
            assertNull(world.soldier.action, "With $rounds rounds in his own rifle")
            assertEquals(Slot.LONG0, world.soldier.hand)
        }
    }

    @Test
    fun `Slots · his last round from a peek draws the pistol`() {
        /** He rises over a low wall, or steps out past a high one, and fires his last round at the foe ahead. */
        fun peeked(high: Boolean, metres: Double, options: Options = Options(autoSidearm = true), pistol: Int = 13): World {
            val wall = if (high) CoverKind.STONE_WALL_HIGH to Shape.Box(45.0, 49.0, 5.2, 0.4) else CoverKind.STONE_WALL_LOW to Shape.Box(45.0, 49.0, 10.0, 0.4)
            val world = Scenario(
                "wall", Size(100.0, 100.0), soldier = Vec2(50.0, 50.0), cover = listOf(ScenarioCover(wall.first, wall.second, id = 1)),
                foes = listOf(ScenarioFoe(2, FoeKind.BANDOOKCHI, Vec2(50.0, 50.0 - metres))),
            ).world(seed = 7, options).also { it.foes[0].hp = 1e6 }
            world.soldier.gun!!.rounds = 1
            world.soldier[Slot.SIDE]!!.rounds = pistol
            repeat(5) { world.play(Input(aad = true)) }
            assertEquals(Guard.DUCKED, world.soldier.guard)
            do world.play() while (world.events.none { it is Event.Dry } && world.tick < 200)
            assertTrue(world.events.any { it is Event.Dry }, "He never fired his last round")
            assertEquals(Guard.PEEKING, world.soldier.guard)
            return world
        }
        for (high in listOf(false, true)) {
            val why = "High wall: $high"
            val world = peeked(high, metres = 20.0)
            world.assertDraws(why)
            val shots = (1..60).flatMap { world.play() }.filterIsInstance<Event.Shot>()
            assertTrue(shots.isNotEmpty() && shots.all { it.weapon == Weapon.PISTOL && it.target == 2L }, "$why, and he fires: $shots")
            assertEquals(Guard.PEEKING, world.soldier.guard, "$why, still from his peek")

            val far = peeked(high, metres = 33.0)
            assertNull(far.soldier.action, "$why, too far for a pistol")
            assertEquals(listOf<Event>(Event.ReloadStarted(Weapon.INSAS)), far.play(), "$why, so he loads the rifle")
            peeked(high, 20.0, Options(autoReload = false, autoSidearm = false)).assertStays("$why, the setting is off")
            peeked(high, 20.0, Options(autoReload = false, autoSidearm = true), pistol = 0).assertStays("$why, the pistol is empty")
        }
    }
}
