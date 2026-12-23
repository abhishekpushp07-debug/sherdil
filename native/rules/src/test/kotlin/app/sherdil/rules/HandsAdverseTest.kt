package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Tries to lose, copy or invent a round or a gun, and to catch busy hands doing two things at once. */
class HandsAdverseTest {
    private val rules = Rules.BASE
    private val range = SCENARIOS.getValue("range")()
    private val longs = listOf(Slot.LONG0, Slot.LONG1)
    private val guns = Weapon.entries.filter { it.firstMode != null }

    // A small world with bare hands, full pouches and no one to shoot.

    private fun field(options: Options = Options(autoReload = false), vararg foes: Vec2): World {
        val world = range.copy(cover = emptyList(), items = emptyList(), foes = emptyList(), soldier = Vec2(30.0, 60.0)).world(7, options)
        world.soldier[Slot.LONG0] = null
        world.soldier[Slot.SIDE] = null
        world.soldier.hand = Slot.KHUKRI
        for (calibre in Calibre.entries) world.soldier.ammo.add(calibre, calibre.carry)
        for (foe in foes) world.addFoe(FoeKind.BHAARI, foe)
        return world
    }

    private fun World.hold(slot: Slot, weapon: Weapon, rounds: Int = weapon.magazine): Gun {
        val gun = newGun(weapon, rounds)
        soldier[slot] = gun
        soldier.hand = slot
        return gun
    }

    private fun World.lay(weapon: Weapon, rounds: Int = weapon.magazine, away: Double = 1.0) =
        newGun(weapon, rounds).also { addItem(weapon.id, Vec2(soldier.pos.x + away, soldier.pos.y), gun = it) }

    private fun World.itemOf(gun: Gun) = items.single { it.gun?.serial == gun.serial }.id

    /** Holds one input for some ticks and answers with everything that happened. */
    private fun World.play(ticks: Int, input: Input = Input()): List<Event> = buildList {
        repeat(ticks) {
            rules.step(this@play, input)
            addAll(events)
        }
    }

    private fun World.reserveAt(calibre: Calibre, rounds: Int) {
        soldier.ammo.take(calibre, calibre.carry)
        soldier.ammo.add(calibre, rounds)
    }

    // Everything that must stay true from one tick to the next.

    private fun World.allGuns() = Slot.entries.mapNotNull { soldier[it] } + items.mapNotNull { it.gun }

    private fun World.rounds() = Calibre.entries.map { calibre ->
        // The random player also puts loose rounds on the ground.
        soldier.ammo[calibre] + items.filter { itemRow(it.itemId)?.calibre == calibre }.sumOf { it.count } + allGuns().filter { it.weapon.calibre == calibre }.sumOf { it.rounds }
    }

    private fun World.illegalHands(): String? {
        for (gun in allGuns()) {
            val most = gun.weapon.magazine + if (gun.weapon.feed == Feed.CLOSED_BOLT) 1 else 0
            if (gun.rounds !in 0..most) return "${gun.weapon} holds ${gun.rounds} of $most rounds"
        }
        for (calibre in Calibre.entries) if (soldier.ammo[calibre] !in 0..calibre.carry) return "$calibre holds ${soldier.ammo[calibre]}"
        for (slot in longs) if (soldier[slot]?.weapon?.type == WeaponClass.PISTOL) return "A pistol is in $slot"
        soldier[Slot.SIDE]?.let { if (it.weapon.type != WeaponClass.PISTOL) return "${it.weapon} is in the sidearm's place" }
        if (soldier.hand != Slot.KHUKRI && soldier.gun == null) return "The hand holds the empty ${soldier.hand}"
        when (val action = soldier.action) {
            is Action.Swap -> {
                val drawn = if (action.to == Slot.KHUKRI) Weapon.KHUKRI else soldier[action.to]?.weapon ?: return "He draws from the empty ${action.to}"
                if (action.to == soldier.hand) return "He swaps to the gun he holds"
                if (action.ticksLeft !in 1..swapTicks(drawn)) return "A swap to $drawn has ${action.ticksLeft} ticks left"
            }
            is Action.Reload -> {
                val gun = soldier.gun ?: return "He reloads bare hands"
                val calibre = gun.weapon.calibre ?: return "He reloads a blade"
                val total = reloadTicks(gun.weapon)
                if (action.ticksLeft !in 1..total) return "A reload of ${gun.weapon} has ${action.ticksLeft} of $total ticks left"
                if (action.stage != reloadStage(total, action.ticksLeft)) return "A reload is at ${action.stage} with ${action.ticksLeft} of $total left"
                if (gun.rounds >= gun.weapon.magazine) return "He reloads a full ${gun.weapon}"
                if (soldier.ammo[calibre] == 0) return "He reloads ${gun.weapon} from nothing"
            }
            is Action.Roll -> if (action.ticksLeft !in 1..ROLL_TICKS) return "A roll has ${action.ticksLeft} ticks left"
            is Action.Recover -> if (action.ticksLeft !in 1..RECOVER_TICKS) return "He gets up for ${action.ticksLeft} more ticks"
            is Action.Climb -> if (action.way == null || action.ticksLeft !in 1..CLIMB_TICKS) return "Nothing here starts $action"
            null -> Unit
        }
        return problem()
    }

    private class Tally {
        var shots = 0
        var drops = 0
        var takes = 0
        var trades = 0
        var swaps = 0
        var done = 0
        var cancelled = 0
        val fired = mutableSetOf<Weapon>()
        val taken = mutableSetOf<Weapon>()
    }

    private fun audit(world: World, pilot: Pilot, ticks: Int, tally: Tally, name: String) {
        val serials = world.allGuns().map { it.serial }.sorted()
        assertEquals(serials.distinct(), serials, "$name starts with a copied gun")
        repeat(ticks) {
            val before = world.rounds()
            val carried = Slot.entries.mapNotNull { world.soldier[it]?.serial }.toSet()
            val hand = world.soldier.hand
            val input = pilot(world)
            rules.step(world, input)
            fun at() = "$name, tick ${world.tick}, $input, hand $hand to ${world.soldier.hand}, ${world.events}"

            val spent = world.events.filterIsInstance<Event.Shot>().filter { it.who == world.soldier.id }
            val expected = Calibre.entries.map { calibre -> before[calibre.ordinal] - spent.count { it.weapon.calibre == calibre } }
            assertEquals(expected, world.rounds(), "Rounds by calibre in ${at()}")
            assertEquals(serials, world.allGuns().map { it.serial }.sorted(), "Gun serials in ${at()}")
            world.illegalHands()?.let { throw AssertionError("$it in ${at()}") }

            val now = Slot.entries.mapNotNull { world.soldier[it]?.serial }.toSet()
            val left = (carried - now).size
            val came = now - carried
            tally.shots += spent.size
            tally.fired += spent.map { it.weapon }
            tally.taken += came.map { serial -> world.allGuns().first { it.serial == serial }.weapon }
            tally.takes += came.size
            if (left > 0 && came.isEmpty()) tally.drops++
            if (left > 0 && came.isNotEmpty()) tally.trades++
            if (hand != world.soldier.hand) tally.swaps++
            tally.done += world.events.count { it is Event.ReloadDone }
            tally.cancelled += world.events.count { it is Event.ReloadCancelled }
        }
    }

    /** Every kind of gun lies near him, with odd counts, and foes that take a long time to fall stand around. */
    private fun armoury(seed: Long, options: Options): World {
        val rng = Rng(seed * 31 + 5)
        val world = range.copy(cover = emptyList()).world(seed, options)
        world.addFoe(FoeKind.BHAARI, Vec2(24.0, 104.0))
        for (foe in world.foes) foe.hp = 1e6
        for (calibre in Calibre.entries) world.soldier.ammo.add(calibre, (rng.next() * (calibre.carry + 1)).toInt())
        for (weapon in guns + guns) {
            val most = weapon.magazine + if (weapon.feed == Feed.CLOSED_BOLT) 1 else 0
            world.addItem(weapon.id, Vec2(rng.between(28.8, 31.2), rng.between(108.8, 111.2)), gun = world.newGun(weapon, (rng.next() * (most + 1)).toInt()))
        }
        return world
    }

    /** Changes its mind at random moments: sometimes every tick, sometimes after long enough to finish a belt. */
    private fun roughPilot(seed: Long): Pilot {
        val rng = Rng(seed)
        var until = 0L
        var input = Input()
        return { world ->
            if (world.tick >= until) {
                until = world.tick + rng.pick(listOf(1L, 1L, 1L, 2L, 5L, 20L, 45L, 100L))
                val near = world.items.filter { it.gun != null }.map { it.id }
                input = Input(
                    holdFire = rng.next() < 0.2,
                    mode = rng.pick(listOf(null) + FireMode.entries),
                    swap = if (rng.next() < 0.35) rng.pick(Slot.entries) else null,
                    reload = rng.next() < 0.45,
                    drop = rng.next() < 0.12,
                    take = if (near.isNotEmpty() && rng.next() < 0.35) rng.pick(near) else null,
                )
            }
            input
        }
    }

    @Test
    fun `Conservation · a random player never makes or loses a round or a gun`() {
        val tally = Tally()
        for (seed in 1L..40L) audit(armoury(seed, Options()), randomPilot(seed), 900, tally, "Random seed $seed")
        println("Random: shots ${tally.shots}, drops ${tally.drops}, takes ${tally.takes}, trades ${tally.trades}, swaps ${tally.swaps}, done ${tally.done}, cancelled ${tally.cancelled}")
        assertTrue(tally.shots >= 100, "Shots: ${tally.shots}")
        assertTrue(tally.drops >= 20, "Drops: ${tally.drops}")
        assertTrue(tally.takes >= 20, "Takes: ${tally.takes}")
        assertTrue(tally.done >= 20, "Finished reloads: ${tally.done}")
        assertTrue(tally.cancelled >= 20, "Cancelled reloads: ${tally.cancelled}")
    }

    @Test
    fun `Conservation · rough hands never make or lose a round or a gun`() {
        val tally = Tally()
        for (seed in 1L..80L) {
            val options = Options(autoReload = seed % 2 == 0L, autoSidearm = seed % 4 < 2)
            audit(armoury(seed, options), roughPilot(seed), 1_500, tally, "Rough seed $seed")
        }
        println("Rough: shots ${tally.shots}, drops ${tally.drops}, takes ${tally.takes}, trades ${tally.trades}, swaps ${tally.swaps}, done ${tally.done}, cancelled ${tally.cancelled}, fired ${tally.fired}")
        assertTrue(tally.shots >= 2_000, "Shots: ${tally.shots}")
        assertTrue(tally.drops >= 150, "Drops: ${tally.drops}")
        assertTrue(tally.takes >= 500, "Takes: ${tally.takes}")
        assertTrue(tally.trades >= 200, "Trades: ${tally.trades}")
        assertTrue(tally.swaps >= 500, "Swaps: ${tally.swaps}")
        assertTrue(tally.done >= 200, "Finished reloads: ${tally.done}")
        assertTrue(tally.cancelled >= 500, "Cancelled reloads: ${tally.cancelled}")
        assertEquals(guns.toSet(), tally.taken, "Every gun was taken")
        assertEquals(guns.filter { it.rpm > 0.0 }.toSet(), tally.fired, "Every gun that can fire did")
    }

    @Test
    fun `Replay · rough hands replay to the same end from the log and from any copy`() {
        val shop = range.copy(id = "shop", cover = emptyList(), items = guns.mapIndexed { index, weapon ->
            ScenarioItem(100L + index, weapon.id, Vec2(29.0 + index * 0.2, 110.5))
        })
        var busy = 0
        for (seed in 1L..12L) {
            val options = Options(autoReload = seed % 2 == 0L, autoSidearm = seed % 3 == 0L)
            val world = shop.world(seed, options)
            val log = InputLog("shop", seed, options = options)
            val pilot = roughPilot(seed)
            var twin: World? = null
            repeat(900) { tick ->
                val input = pilot(world)
                log.record(world, input)
                rules.step(world, input)
                twin?.let {
                    rules.step(it, input)
                    assertEquals(world.fingerprint(), it.fingerprint(), "Seed $seed, the copy parts at tick ${world.tick}")
                }
                // A copy from the middle of a busy moment, so an unfinished swap or reload is in it.
                if (twin == null && tick > 200 && world.soldier.action != null) {
                    twin = world.copy()
                    busy++
                }
            }
            assertEquals(world.fingerprint(), log.play(shop, rules).fingerprint(), "Seed $seed")
        }
        assertTrue(busy >= 10, "Copies from busy moments: $busy")
    }

    @Test
    fun `Replay · one round, one place or one gun out of order changes the fingerprint`() {
        fun world() = field().also {
            it.hold(Slot.SIDE, Weapon.PISTOL, 5)
            it.hold(Slot.LONG1, Weapon.INSAS, 6)
            it.hold(Slot.LONG0, Weapon.INSAS, 7)
            it.lay(Weapon.INSAS, 8)
            it.soldier.ammo.take(Calibre.MM556, 50)
        }
        val changes: List<Pair<String, (World) -> Unit>> = listOf(
            "one round moved to the other gun" to { it.soldier[Slot.LONG0]!!.rounds--; it.soldier[Slot.LONG1]!!.rounds++ },
            "one round moved to the pouch" to { it.soldier.gun!!.rounds--; it.soldier.ammo.add(Calibre.MM556, 1) },
            "one round moved to the ground" to { it.soldier.gun!!.rounds--; it.items.single().gun!!.rounds++ },
            "one round of another calibre" to { it.soldier.ammo.take(Calibre.MM9, 1) },
            "guns in each other's places" to { val gun = it.soldier[Slot.LONG0]; it.soldier[Slot.LONG0] = it.soldier[Slot.LONG1]; it.soldier[Slot.LONG1] = gun },
            "another hand" to { it.soldier.hand = Slot.LONG1 },
            "a held drop" to { it.lastControls = Input(drop = true) },
            "a held take" to { it.lastControls = Input(take = it.items.single().id) },
            "a held swap" to { it.lastControls = Input(swap = Slot.SIDE) },
            "a held reload" to { it.lastControls = Input(reload = true) },
            "one more tick of reload" to { it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.MID, 9) },
            "a swap instead" to { it.soldier.action = Action.Swap(Slot.SIDE, 9) },
        )
        val prints = changes.map { (name, change) -> name to world().also(change).fingerprint() } + ("nothing" to world().fingerprint())
        assertEquals(emptyList(), prints.groupBy({ it.second }, { it.first }).values.filter { it.size > 1 })
    }

    // Rounds and reloads

    @Test
    fun `Ammo · impossible counts and full pouches never invent a round`() {
        for (calibre in Calibre.entries) {
            val pouch = Reserve(calibre to calibre.carry)
            val copy = pouch.copy()
            assertEquals(Int.MAX_VALUE, pouch.add(calibre, Int.MAX_VALUE))
            assertEquals(calibre.carry, pouch.take(calibre, Int.MAX_VALUE))
            assertEquals(0, pouch.take(calibre, 1))
            assertEquals(calibre.carry, copy[calibre], "A copy has its own rounds")
            assertEquals(Int.MAX_VALUE - calibre.carry, pouch.add(calibre, Int.MAX_VALUE))
        }
    }

    @Test
    fun `Ammo · a reload makes the load lighter by the rounds that left the pouch, and a cancelled one by nothing`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        val gun = world.hold(Slot.LONG0, Weapon.AK, 0)
        val full = world.soldier.load
        world.play(1, Input(reload = true))
        world.play(60)
        world.play(20, Input(swap = Slot.SIDE))
        assertEquals(full, world.soldier.load, 0.0)
        world.play(40, Input(swap = Slot.LONG0))
        world.play(1, Input(reload = true))
        world.play(reloadTicks(Weapon.AK))
        assertEquals(30, gun.rounds)
        assertEquals(full - 30 * 0.6 / 75, world.soldier.load, 1e-9)
    }

    @Test
    fun `Reload · a nearly empty reserve gives only what it has and never fills the chamber from nothing`() {
        for (weapon in guns) for (inside in 0 until weapon.magazine) for (reserve in 0..2) {
            val world = field()
            val gun = world.hold(Slot.LONG0.takeIf { weapon.type != WeaponClass.PISTOL } ?: Slot.SIDE, weapon, inside)
            world.reserveAt(weapon.calibre!!, reserve)
            val chambered = if (weapon.feed == Feed.CLOSED_BOLT && inside > 0) 1 else 0
            world.play(1, Input(reload = true))
            val events = world.play(reloadTicks(weapon) * (reserve + 1) + 2)
            val room = weapon.magazine + chambered - inside
            val moved = minOf(room, reserve)
            assertEquals(inside + moved, gun.rounds, "$weapon from $inside with $reserve in reserve")
            assertEquals(reserve - moved, world.soldier.ammo[weapon.calibre], "$weapon reserve from $inside with $reserve")
            assertEquals(if (reserve > 0) 1 else 0, events.count { it is Event.ReloadDone }, "$weapon from $inside with $reserve")
            assertNull(world.soldier.action)
        }
    }

    @Test
    fun `Reload · a chambered gun with a full magazine or more never starts one`() {
        for (extra in 0..1) {
            val world = field()
            val gun = world.hold(Slot.LONG0, Weapon.INSAS, 20 + extra)
            assertTrue(world.play(100, Input(reload = true)).none { it is Event.ReloadStarted })
            assertEquals(20 + extra, gun.rounds)
            assertEquals(150, world.soldier.ammo[Calibre.MM556])
        }
    }

    @Test
    fun `Reload · a held button reloads once and stays quiet while the gun is full`() {
        for (weapon in guns) {
            val world = field()
            world.hold(if (weapon.type == WeaponClass.PISTOL) Slot.SIDE else Slot.LONG0, weapon, 0)
            val events = world.play(reloadTicks(weapon) * (weapon.magazine.takeIf { weapon.feed == Feed.PER_ROUND } ?: 1) + 60, Input(reload = true))
            assertEquals(1, events.count { it is Event.ReloadStarted }, "$weapon started")
            assertEquals(1, events.count { it is Event.ReloadDone }, "$weapon done")
        }
    }

    @Test
    fun `Reload · every tick of a reload keeps its rounds outside the gun until the last`() {
        for (weapon in guns.filter { it.feed != Feed.PER_ROUND }) {
            val world = field()
            val gun = world.hold(if (weapon.type == WeaponClass.PISTOL) Slot.SIDE else Slot.LONG0, weapon, 0)
            world.play(1, Input(reload = true))
            repeat(reloadTicks(weapon) - 2) {
                world.play(1)
                assertEquals(0, gun.rounds, "$weapon at tick ${world.tick}")
                assertIs<Action.Reload>(world.soldier.action)
            }
            world.play(1)
            assertEquals(weapon.magazine, gun.rounds, "$weapon")
        }
    }

    @Test
    fun `Reload · two rounds in one tick each cost one and warn and run dry once`() {
        // A gun this late owes several rounds at once.
        for (inside in 1..8) {
            val world = field(foes = arrayOf(Vec2(30.0, 50.0)))
            val gun = world.hold(Slot.LONG0, Weapon.AK, inside + 7)
            gun.mode = FireMode.AUTO
            while (!world.soldier.ready || gun.rounds > inside) {
                gun.cooldown = 1.0
                gun.rounds = inside
                world.play(1)
            }
            gun.cooldown = -0.11
            val calm = world.rounds()[Calibre.MM762.ordinal]
            val events = world.play(1)
            val shots = events.count { it is Event.Shot }
            assertEquals(minOf(2, inside), shots, "From $inside")
            assertEquals(inside - shots, gun.rounds, "From $inside")
            assertEquals(calm - shots, world.rounds()[Calibre.MM762.ordinal])
            assertEquals(if (gun.rounds == 0) 1 else 0, events.count { it is Event.Dry }, "From $inside")
            assertEquals(if (inside > 7 && gun.rounds <= 7) 1 else 0, events.count { it is Event.LowMagazine }, "From $inside")
        }
    }

    @Test
    fun `Reload · one full magazine warns once and runs dry once for every gun`() {
        for (weapon in guns.filter { it.rpm > 0.0 }) {
            val world = field(foes = arrayOf(Vec2(30.0, 54.0)))
            world.foes.single().hp = 1e6
            val gun = world.hold(if (weapon.type == WeaponClass.PISTOL) Slot.SIDE else Slot.LONG0, weapon)
            val events = world.play(1_500)
            assertEquals(0, gun.rounds, "$weapon")
            assertEquals(weapon.magazine, events.count { it is Event.Shot }, "$weapon")
            assertEquals(1, events.count { it is Event.Dry }, "$weapon")
            assertEquals(listOf(Event.LowMagazine(weapon, weapon.magazine / 4)), events.filterIsInstance<Event.LowMagazine>())
        }
    }

    // Swaps

    @Test
    fun `Slots · asking for an empty place changes nothing and does not stop a reload`() {
        val world = field()
        val gun = world.hold(Slot.LONG0, Weapon.INSAS, 4)
        world.play(1, Input(reload = true))
        for (empty in listOf(Slot.LONG1, Slot.SIDE)) assertTrue(world.play(5, Input(swap = empty)).isEmpty(), "$empty")
        assertIs<Action.Reload>(world.soldier.action)
        world.play(72)
        assertEquals(21, gun.rounds)
        assertEquals(Slot.LONG0, world.soldier.hand)
        for (empty in listOf(Slot.LONG1, Slot.SIDE)) {
            world.play(40, Input(swap = empty))
            assertNull(world.soldier.action)
            assertEquals(Slot.LONG0, world.soldier.hand)
        }
    }

    @Test
    fun `Reload · a foe who appears between rounds is shot at once and the next round waits`() {
        for (weapon in listOf(Weapon.SHOTGUN, Weapon.SNIPER)) {
            val world = field(foes = arrayOf(Vec2(30.0, 55.0)))
            world.foes.single().hp = 1e6
            val gun = world.hold(Slot.LONG0, weapon, 0)
            val calibre = weapon.calibre!!
            val before = world.soldier.ammo[calibre]
            world.play(1, Input(reload = true, holdFire = true))
            val each = reloadTicks(weapon)
            for (tick in 2..2 * each) {
                assertTrue(world.play(1, Input(holdFire = true)).none { it is Event.Shot })
                assertEquals(tick / each, gun.rounds, "$weapon at tick $tick")
            }
            // Part of the third round is lost with the shot, but the round itself is not.
            world.play(each / 2, Input(holdFire = true))
            val events = world.play(2)
            assertEquals(1, events.count { it is Event.Shot }, "$weapon")
            assertEquals(1, events.count { it is Event.ReloadCancelled }, "$weapon")
            assertNull(world.soldier.action)
            assertEquals(1, gun.rounds, "$weapon")
            assertEquals(before - 2, world.soldier.ammo[calibre], "$weapon")
        }
    }

    @Test
    fun `Reload · a belt can be given up at exactly half and never one tick later`() {
        for ((done, given) in listOf(90 to true, 91 to false, 179 to false)) {
            val world = field()
            val lmg = world.hold(Slot.LONG0, Weapon.LMG, 10)
            world.play(1, Input(reload = true))
            world.play(done - 1)
            assertEquals(180 - done, assertNotNull(world.soldier.action).ticksLeft)
            assertEquals(given, cancelReload(world), "After $done ticks")
            world.play(180 - done)
            assertEquals(if (given) 10 else 100, lmg.rounds, "After $done ticks")
        }
    }

    @Test
    fun `Slots · a held swap happens once and a second wish waits for the first`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        world.hold(Slot.LONG1, Weapon.LMG)
        world.hold(Slot.LONG0, Weapon.INSAS)
        world.play(1, Input(swap = Slot.SIDE))
        // The heavy gun he now asks for neither redirects nor restarts the draw.
        repeat(10) {
            world.play(1, Input(swap = Slot.LONG1))
            assertEquals(Slot.SIDE, assertIs<Action.Swap>(world.soldier.action).to)
        }
        world.play(1)
        assertEquals(Slot.SIDE, world.soldier.hand)
        world.play(60, Input(swap = Slot.SIDE))
        assertEquals(Slot.SIDE, world.soldier.hand)
        assertNull(world.soldier.action)
    }

    @Test
    fun `Slots · the drawn gun settles from the start after the swap and never fires during it`() {
        for (weapon in guns.filter { it.rpm > 0.0 && it.type != WeaponClass.PISTOL }) {
            val world = field(foes = arrayOf(Vec2(30.0, 54.0)))
            world.hold(Slot.LONG0, weapon)
            world.hold(Slot.SIDE, Weapon.PISTOL)
            world.play(60, Input(holdFire = true))
            assertTrue(world.soldier.ready)
            val quiet = world.play(swapTicks(weapon), Input(swap = Slot.LONG0))
            assertTrue(quiet.none { it is Event.Shot }, "$weapon")
            assertEquals(Slot.LONG0, world.soldier.hand)
            val settle = kotlin.math.ceil(weapon.settle / DT).toInt()
            assertTrue(world.play(settle - 1).none { it is Event.Shot }, "$weapon fired before it settled")
            assertTrue(world.play(1).any { it is Event.Shot }, "$weapon never settled")
        }
    }

    // The ground

    @Test
    fun `Slots · a locked belt cannot be dropped, traded or swapped away, and a free place still fills`() {
        for (hands in listOf(2, 3)) {
            val world = field()
            if (hands == 3) world.hold(Slot.LONG1, Weapon.AK, 6)
            world.hold(Slot.SIDE, Weapon.PISTOL)
            val lmg = world.hold(Slot.LONG0, Weapon.LMG, 10)
            val lying = world.lay(Weapon.DMR, 4)
            val total = world.rounds()
            world.play(1, Input(reload = true))
            world.play(95)
            val left = assertNotNull(world.soldier.action).ticksLeft
            val events = world.play(1, Input(drop = true, take = world.itemOf(lying), swap = Slot.SIDE))
            assertEquals(left - 1, assertIs<Action.Reload>(world.soldier.action).ticksLeft)
            assertEquals(if (hands == 3) emptyList() else listOf<Event>(Event.Picked("dmr", 1)), events)
            assertEquals(lmg.serial, world.soldier.gun?.serial)
            // With both long places full, the trade would take the busy gun, so the floor keeps its own.
            assertEquals(if (hands == 3) Weapon.AK else Weapon.DMR, world.soldier[Slot.LONG1]?.weapon)
            world.play(left)
            assertEquals(100, lmg.rounds)
            assertEquals(total, world.rounds())
        }
    }

    @Test
    fun `Slots · nothing is taken or dropped while a swap is under way`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        val insas = world.hold(Slot.LONG0, Weapon.INSAS, 9)
        val lying = world.lay(Weapon.AK, 3)
        world.play(1, Input(swap = Slot.SIDE))
        val ask = Input(drop = true, take = world.itemOf(lying))
        world.play(40, ask)
        assertEquals(Slot.SIDE, world.soldier.hand)
        assertEquals(insas.serial, world.soldier[Slot.LONG0]?.serial)
        assertNull(world.soldier[Slot.LONG1], "The held take waited for the swap")
        assertEquals(Weapon.PISTOL, world.soldier.gun?.weapon, "The held drop waited for the swap")
        assertEquals(1, world.items.size)
    }

    @Test
    fun `Slots · a held drop lets go of one gun and a held take trades once`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        world.hold(Slot.LONG1, Weapon.AK)
        world.hold(Slot.LONG0, Weapon.INSAS)
        world.play(30, Input(drop = true))
        assertEquals(1, world.items.size)
        assertEquals(Slot.LONG1, world.soldier.hand)
        world.play(1)
        world.play(30, Input(drop = true))
        assertEquals(2, world.items.size)

        val first = world.items.first { it.gun?.weapon == Weapon.INSAS }.id
        world.play(30, Input(take = first))
        assertEquals(Weapon.INSAS, world.soldier[Slot.LONG0]?.weapon)
        assertEquals(1, world.items.size)
    }

    @Test
    fun `Slots · he drops one gun and takes another on the same tick`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        world.hold(Slot.LONG1, Weapon.AK, 11)
        val insas = world.hold(Slot.LONG0, Weapon.INSAS, 7)
        val lying = world.lay(Weapon.SHOTGUN, 2)
        world.play(1, Input(drop = true, take = world.itemOf(lying)))
        assertEquals(lying.serial, world.soldier[Slot.LONG0]?.serial)
        assertEquals(2, world.soldier[Slot.LONG0]?.rounds)
        assertEquals(Weapon.AK, world.soldier.gun?.weapon)
        assertEquals(insas.serial, world.items.single().gun?.serial)
        assertEquals(7, world.items.single().gun?.rounds)
    }

    @Test
    fun `Slots · a trade gives up the held gun, or the first that fits when he holds something else`() {
        for ((hand, given) in listOf(Slot.LONG0 to Slot.LONG0, Slot.LONG1 to Slot.LONG1, Slot.SIDE to Slot.LONG0, Slot.KHUKRI to Slot.LONG0)) {
            val world = field()
            world.hold(Slot.SIDE, Weapon.PISTOL, 5)
            world.hold(Slot.LONG0, Weapon.INSAS, 3)
            world.hold(Slot.LONG1, Weapon.AK, 8)
            world.soldier.hand = hand
            val gone = assertNotNull(world.soldier[given])
            val count = gone.rounds
            val lying = world.lay(Weapon.DMR, 6)
            world.play(1, Input(take = world.itemOf(lying)))
            assertEquals(hand, world.soldier.hand)
            assertEquals(lying.serial, world.soldier[given]?.serial, "From $hand")
            assertEquals(6, world.soldier[given]?.rounds)
            assertEquals(gone.serial, world.items.single().gun?.serial, "From $hand")
            assertEquals(count, world.items.single().gun?.rounds)
        }
    }

    @Test
    fun `Slots · a second pistol trades only with the first, even from the hand of a rifle`() {
        val world = field()
        val old = world.hold(Slot.SIDE, Weapon.PISTOL, 5)
        world.hold(Slot.LONG0, Weapon.INSAS, 3)
        val lying = world.lay(Weapon.PISTOL, 9)
        world.play(1, Input(take = world.itemOf(lying)))
        assertEquals(lying.serial, world.soldier[Slot.SIDE]?.serial)
        assertEquals(old.serial, world.items.single().gun?.serial)
        assertNull(world.soldier[Slot.LONG1])
        assertEquals(Slot.LONG0, world.soldier.hand)
    }

    @Test
    fun `Slots · a twin of the held gun keeps its own rounds, stays one gun and settles again`() {
        val world = field(foes = arrayOf(Vec2(30.0, 50.0)))
        world.hold(Slot.LONG1, Weapon.AK)
        val old = world.hold(Slot.LONG0, Weapon.INSAS, 3)
        val twin = world.lay(Weapon.INSAS, 17)
        world.play(60, Input(holdFire = true))
        assertTrue(world.soldier.ready)
        assertTrue(world.play(1, Input(take = world.itemOf(twin))).none { it is Event.Shot })
        assertEquals(twin.serial, world.soldier.gun?.serial)
        assertEquals(17, world.soldier.gun?.rounds)
        assertEquals(3, world.items.single { it.gun?.serial == old.serial }.gun?.rounds)
        assertTrue(world.play(9).none { it is Event.Shot }, "The new gun fired before it settled")
        assertTrue(world.play(1).any { it is Event.Shot })
    }

    @Test
    fun `Slots · letting go of the last gun leaves the khukri, which never drops, reloads or fires`() {
        val world = field(foes = arrayOf(Vec2(30.0, 50.0)))
        world.hold(Slot.LONG0, Weapon.INSAS, 7)
        world.play(1, Input(drop = true))
        assertEquals(Slot.KHUKRI, world.soldier.hand)
        world.play(1)
        assertTrue(world.play(60, Input(drop = true, reload = true)).isEmpty())
        assertEquals(1, world.items.size)
        assertNull(world.soldier.action)
        // Taking it back fills the place and leaves the hand alone.
        world.play(1, Input(take = world.items.single().id))
        assertEquals(Slot.KHUKRI, world.soldier.hand)
        assertEquals(7, world.soldier[Slot.LONG0]?.rounds)
    }

    @Test
    fun `Slots · taking something that is not there harms nothing`() {
        val world = field()
        val gun = world.hold(Slot.LONG0, Weapon.INSAS, 3)
        world.play(1, Input(reload = true))
        for (id in listOf(99_999L, -1L, world.soldier.id)) assertTrue(world.play(1, Input(take = id)).isEmpty())
        assertIs<Action.Reload>(world.soldier.action)
        assertEquals(gun.serial, world.soldier.gun?.serial)
    }

    // The sidearm

    private fun dryDuel(second: Vec2?, first: Double, options: Options = Options(autoReload = true, autoSidearm = true)): World {
        val world = field(options, *listOfNotNull(Vec2(30.0, 52.0), second).toTypedArray())
        world.foes[0].hp = first
        world.hold(Slot.SIDE, Weapon.PISTOL)
        world.hold(Slot.LONG0, Weapon.INSAS, 1)
        return world
    }

    /** Plays until the rifle runs dry, reloading its one round whenever the shot missed its mark. */
    private fun World.untilDry(): List<Event> {
        repeat(300) {
            val events = play(1)
            if (events.any { it is Event.Dry }) return events
        }
        error("The rifle never ran dry")
    }

    @Test
    fun `Slots · the last round that kills the last foe reloads and keeps the rifle`() {
        var kills = 0
        for (seed in 0..9) {
            val world = dryDuel(second = null, first = 1.0)
            repeat(seed) { world.rng.next() }
            if (world.untilDry().none { it is Event.Kill }) continue
            kills++
            world.play(1)
            assertIs<Action.Reload>(world.soldier.action)
            world.play(80)
            assertEquals(Slot.LONG0, world.soldier.hand)
        }
        assertTrue(kills >= 3, "Kills: $kills")
    }

    @Test
    fun `Slots · a dry rifle draws the pistol once and never puts it back by itself`() {
        val world = dryDuel(second = null, first = 1e6)
        val events = world.untilDry()
        assertTrue(events.none { it is Event.Kill })
        assertEquals(Slot.SIDE, assertIs<Action.Swap>(world.soldier.action).to)
        world.play(swapTicks(Weapon.PISTOL))
        assertEquals(Slot.SIDE, world.soldier.hand)
        repeat(400) {
            world.play(1)
            assertEquals(Slot.SIDE, world.soldier.hand)
        }
        assertEquals(0, world.soldier[Slot.LONG0]?.rounds)
    }

    @Test
    fun `Slots · without the option a dry rifle stays in his hand, reloading or not`() {
        for (autoReload in listOf(true, false)) {
            val world = dryDuel(second = Vec2(33.0, 52.0), first = 1e6, Options(autoReload = autoReload, autoSidearm = false))
            world.untilDry()
            repeat(100) {
                assertFalse(world.soldier.action is Action.Swap)
                world.play(1)
            }
            assertEquals(Slot.LONG0, world.soldier.hand)
            assertEquals(autoReload, world.soldier.ammo[Calibre.MM556] < 150)
        }
    }

    @Test
    fun `Slots · an unloaded pistol stays at his side when the rifle runs dry`() {
        val world = dryDuel(second = null, first = 1e6)
        world.soldier[Slot.SIDE]!!.rounds = 0
        world.untilDry()
        assertNull(world.soldier.action)
        world.play(1)
        assertIs<Action.Reload>(world.soldier.action)
        assertNotEquals(Slot.SIDE, world.soldier.hand)
    }

    @Test
    fun `Reload · dying in the middle moves no round and finishes nothing`() {
        for (weapon in guns) for (left in listOf(1, 2, reloadTicks(weapon) / 2)) {
            val world = field()
            val gun = world.hold(if (weapon.type == WeaponClass.PISTOL) Slot.SIDE else Slot.LONG0, weapon, 0)
            val reserve = world.soldier.ammo[weapon.calibre!!]
            world.play(1, Input(reload = true))
            world.play(reloadTicks(weapon) - 1 - left)
            assertEquals(left, assertNotNull(world.soldier.action).ticksLeft)
            world.soldier.hp = 0.0
            val events = world.play(3)
            assertEquals(Status.LOST, world.status)
            assertEquals(0, gun.rounds, "$weapon killed with $left ticks left")
            assertEquals(reserve, world.soldier.ammo[weapon.calibre])
            assertTrue(events.none { it is Event.ReloadDone }, "$weapon killed with $left ticks left")
        }
    }

    @Test
    fun `Slots · the last round that kills still draws the sidearm when another foe is in view`() {
        var kills = 0
        for (seed in 0..9) {
            val world = dryDuel(second = Vec2(33.0, 52.0), first = 1.0)
            repeat(seed) { world.rng.next() }
            val events = world.untilDry()
            if (events.none { it is Event.Kill }) continue
            kills++
            assertEquals(1, world.visible.size)
            assertTrue(world.play(14).none { it is Event.ReloadStarted }, "He reloads a rifle in front of a foe with a loaded pistol at his side")
            assertEquals(Slot.SIDE, world.soldier.hand)
        }
        assertTrue(kills >= 3, "Kills: $kills")
    }

    @Test
    fun `Slots · a dead soldier drops, takes, draws and reloads nothing`() {
        val asks = listOf(Input(drop = true), Input(swap = Slot.SIDE), Input(reload = true), Input(take = 0))
        for (ask in asks) for (reloading in listOf(false, true)) {
            val world = field()
            val gun = world.hold(Slot.SIDE, Weapon.PISTOL)
            world.hold(Slot.LONG0, Weapon.INSAS, 3)
            val lying = world.lay(Weapon.AK, 5)
            if (reloading) world.play(1, Input(reload = true))
            val before = world.soldier.action
            world.soldier.hp = 0.0
            val input = if (ask.take != null) Input(take = world.itemOf(lying)) else ask
            val events = world.play(1, input)
            assertEquals(Slot.LONG0, world.soldier.hand, "$ask")
            assertEquals(gun.serial, world.soldier[Slot.SIDE]?.serial)
            assertNull(world.soldier[Slot.LONG1])
            assertEquals(1, world.items.size)
            assertFalse(world.soldier.action is Action.Swap, "A dead man began to draw after $ask")
            if (before == null) assertNull(world.soldier.action, "A dead man began to ${world.soldier.action} after $ask")
            assertTrue(events.none { it is Event.ReloadStarted || it is Event.ReloadCancelled }, "$ask gave $events")
        }
    }

    // Rulings on held buttons, borrowed reloads and the warning

    @Test
    fun `Reload · a reload dies when another gun, even a twin, is suddenly in his hand`() {
        for (weapon in listOf(Weapon.INSAS, Weapon.AK, Weapon.LMG, Weapon.SHOTGUN)) for (left in listOf(1, 5)) {
            val world = field()
            val old = world.hold(Slot.LONG0, Weapon.INSAS.takeIf { weapon.feed == Feed.CLOSED_BOLT } ?: weapon, 0)
            world.play(1, Input(reload = true))
            world.play(reloadTicks(old.weapon) - 1 - left)
            val other = world.newGun(weapon, 0)
            world.soldier[Slot.LONG0] = other
            val calm = Calibre.entries.map { world.soldier.ammo[it] }
            val events = world.play(left + 1)
            assertEquals(listOf(0, 0), listOf(old.rounds, other.rounds), "$weapon with $left ticks left")
            assertEquals(calm, Calibre.entries.map { world.soldier.ammo[it] })
            assertNull(world.soldier.action, "$weapon")
            assertTrue(events.none { it is Event.ReloadDone }, "$weapon")
        }
    }

    @Test
    fun `Slots · a second wish held through a swap is not queued`() {
        val world = field()
        world.hold(Slot.SIDE, Weapon.PISTOL)
        world.hold(Slot.LONG0, Weapon.INSAS)
        world.play(1, Input(swap = Slot.SIDE))
        world.play(60, Input(swap = Slot.KHUKRI))
        assertEquals(Slot.SIDE, world.soldier.hand)
        assertNull(world.soldier.action)
    }

    @Test
    fun `Reload · a shell loaded and fired again does not repeat the warning until a reload is done`() {
        val world = field(foes = arrayOf(Vec2(30.0, 55.0)))
        world.foes.single().hp = 1e6
        val gun = world.hold(Slot.LONG0, Weapon.SHOTGUN, 2)
        fun warnings(events: List<Event>) = events.count { it is Event.LowMagazine }
        fun shoot(): List<Event> = buildList {
            repeat(120) {
                addAll(world.play(1))
                if (any { it is Event.Shot }) return@buildList
            }
            error("No shot")
        }
        assertEquals(1, warnings(shoot()))
        repeat(3) { round ->
            world.play(1, Input(holdFire = true, reload = true))
            while (gun.rounds < 2) world.play(1, Input(holdFire = true))
            assertIs<Action.Reload>(world.soldier.action)
            val events = shoot()
            assertTrue(events.any { it is Event.ReloadCancelled })
            assertEquals(1, gun.rounds)
            assertEquals(0, warnings(events), "Warned again on interrupted reload $round")
        }
        // The warning belongs to the gun, so dropping it and taking it back does not renew it.
        world.play(1, Input(holdFire = true, reload = true))
        while (gun.rounds < 2) world.play(1, Input(holdFire = true))
        world.play(1, Input(drop = true))
        world.play(1, Input(take = world.items.single().id))
        world.play(9, Input(swap = Slot.LONG0))
        assertEquals(0, warnings(world.play(12) + shoot()))

        world.play(1, Input(holdFire = true, reload = true))
        world.play(200, Input(holdFire = true))
        assertEquals(5, gun.rounds)
        var again = 0
        while (gun.rounds > 0) again += warnings(world.play(1))
        assertEquals(1, again, "A finished reload renews the warning")
    }

    @Test
    fun `Slots · the last kill draws no pistol for a foe who gave up or is out of sight`() {
        for (hidden in listOf(true, false)) {
            var kills = 0
            for (seed in 0..9) {
                val world = dryDuel(second = Vec2(33.0, 52.0), first = 1.0)
                if (hidden) world.addCover(CoverKind.HUT_WALL, Shape.Box(32.2, 54.0, 3.0, 0.3)) else world.foes[1].surrendered = true
                repeat(seed) { world.rng.next() }
                if (world.untilDry().none { it is Event.Kill }) continue
                kills++
                assertNull(world.soldier.action, "Hidden $hidden")
                world.play(1)
                assertIs<Action.Reload>(world.soldier.action)
            }
            assertTrue(kills >= 3, "Kills: $kills")
        }
    }

    @Test
    fun `Slots · an exchanged gun lands at his feet, not where the new one lay`() {
        val world = field()
        val old = world.hold(Slot.LONG0, Weapon.INSAS, 3)
        world.hold(Slot.LONG1, Weapon.AK, 8)
        world.soldier.hand = Slot.LONG0
        val lying = world.lay(Weapon.DMR, 6, away = 1.9)
        world.play(1, Input(take = world.itemOf(lying)))
        assertEquals(old.serial, world.items.single().gun?.serial)
        assertEquals(world.soldier.pos, world.items.single().pos)
    }

    // The ground, called directly

    @Test
    fun `Slots · a refused take answers no and leaves the reload, the hands and the ground alone`() {
        val world = field()
        world.hold(Slot.LONG1, Weapon.AK, 8)
        world.hold(Slot.LONG0, Weapon.INSAS, 3)
        world.play(1, Input(reload = true))
        val far = world.itemOf(world.lay(Weapon.DMR, away = REACH + 1e-6))
        val bandage = world.addItem("bandage", world.soldier.pos)
        val gone = Item(9_999, Weapon.DMR.id, world.soldier.pos, 1, world.newGun(Weapon.DMR))
        val twinId = Item(bandage, Weapon.DMR.id, world.soldier.pos, 1, world.newGun(Weapon.DMR))
        val calm = world.fingerprint()
        for (item in world.items.toList() + gone + twinId) assertFalse(takeGun(world, item), "Item ${item.id}, far $far")
        assertEquals(calm, world.fingerprint())
        assertTrue(world.events.none { it is Event.ReloadCancelled })

        val exact = world.itemOf(world.lay(Weapon.DMR, away = REACH))
        world.soldier.hp = 0.0
        assertFalse(takeGun(world, world.items.first { it.id == exact }))
        assertFalse(dropGun(world))
        assertIs<Action.Reload>(world.soldier.action)
        world.soldier.hp = 1.0
        assertTrue(takeGun(world, world.items.first { it.id == exact }), "Exactly within reach")
        assertNull(world.soldier.action)
        assertEquals(1, world.events.count { it is Event.ReloadCancelled })
    }

    @Test
    fun `Slots · a second take of one item and a drop from bare hands do nothing`() {
        val world = field()
        val item = world.items.apply { world.lay(Weapon.AK, 4) }.single()
        assertTrue(takeGun(world, item))
        val calm = world.fingerprint()
        assertFalse(takeGun(world, item), "He took one gun twice")
        assertFalse(dropGun(world), "He dropped the khukri")
        assertEquals(calm, world.fingerprint())

        world.soldier.hand = Slot.LONG0
        world.hold(Slot.SIDE, Weapon.PISTOL, 2)
        world.soldier.hand = Slot.LONG0
        assertTrue(dropGun(world))
        assertEquals(Slot.SIDE, world.soldier.hand)
        assertTrue(dropGun(world))
        assertFalse(dropGun(world))
        assertEquals(Slot.KHUKRI, world.soldier.hand)
        assertEquals(listOf(4, 2), world.items.map { it.gun?.rounds })
        assertEquals(2, world.items.map { it.id }.distinct().size)
    }

    @Test
    fun `Slots · a direct drop or trade is refused during a swap and on a locked belt`() {
        for (locked in listOf(true, false)) {
            val world = field()
            world.hold(Slot.SIDE, Weapon.PISTOL)
            world.hold(Slot.LONG1, Weapon.AK)
            world.hold(Slot.LONG0, Weapon.LMG, 10)
            val lying = world.itemOf(world.lay(Weapon.DMR))
            if (locked) {
                world.play(1, Input(reload = true))
                world.play(91)
            } else world.play(3, Input(swap = Slot.SIDE))
            val calm = world.fingerprint()
            assertFalse(dropGun(world), "Locked $locked")
            assertFalse(takeGun(world, world.items.first { it.id == lying }), "Locked $locked")
            assertEquals(calm, world.fingerprint())
        }
    }

    @Test
    fun `Slots · a full trade keeps every loaded and reserve round`() {
        for (held in guns.filter { Slot.LONG0.fits(it) }) for (found in guns.filter { Slot.LONG0.fits(it) }) for (reloading in listOf(false, true)) {
            val world = field()
            world.hold(Slot.SIDE, Weapon.PISTOL, 5)
            val other = world.hold(Slot.LONG1, Weapon.CARBINE, 8)
            val old = world.hold(Slot.LONG0, held, held.magazine / 2)
            val new = world.lay(found, found.magazine / 3)
            val name = "${held.id} for ${found.id}, reloading $reloading"
            val total = world.rounds()
            val reserve = Calibre.entries.map { world.soldier.ammo[it] }
            if (reloading) {
                world.play(5, Input(reload = true))
                assertIs<Action.Reload>(world.soldier.action, name)
            }

            val events = world.play(1, Input(take = world.itemOf(new)))
            val given = listOfNotNull(Event.ReloadCancelled(held).takeIf { reloading }, Event.Dropped(held.id, 1), Event.Picked(found.id, 1))
            assertEquals(given, events, name)
            assertEquals(new.serial, world.soldier.gun?.serial, name)
            assertEquals(listOf(old.serial), world.items.map { it.gun?.serial }, name)
            assertEquals(listOf(held.magazine / 2, found.magazine / 3, 8, 5), listOf(old, new, other, world.soldier[Slot.SIDE]!!).map { it.rounds }, name)
            assertEquals(reserve, Calibre.entries.map { world.soldier.ammo[it] }, name)

            // The old gun's reload does not arrive later, and trading back restores the start.
            world.play(200)
            world.play(1, Input(take = world.itemOf(old)))
            assertEquals(old.serial, world.soldier.gun?.serial, name)
            assertEquals(total, world.rounds(), name)
            assertEquals(held.magazine / 2, old.rounds, name)
        }
    }

    @Test
    fun `Slots · walking into range with the same held take never picks up the gun`() {
        val world = field()
        val lying = world.lay(Weapon.AK, 4, away = 4.0)
        val take = world.itemOf(lying)
        var near = 0
        while (world.soldier.pos.x < 35.0) {
            world.play(1, Input(mx = 0.5, take = take))
            if (distance(world.soldier.pos, world.items.single().pos) <= REACH) near++
        }
        assertTrue(near >= 30, "Ticks within reach: $near")
        assertEquals(lying.serial, world.items.single().gun?.serial)
        assertNull(world.soldier[Slot.LONG0])

        world.play(1)
        world.play(1, Input(take = take))
        assertEquals(lying.serial, world.soldier[Slot.LONG0]?.serial, "A new press takes it")
    }

    @Test
    fun `Slots · a late swap on a locked belt, tapped or held, never moves its reload to the new gun`() {
        for (held in listOf(false, true)) for (late in listOf(91, 135, 178, 179)) {
            val world = field()
            // Both guns take 7.62, so rounds could go to the wrong one without a trace in the totals.
            val rifle = world.hold(Slot.LONG1, Weapon.AK, 0)
            val belt = world.hold(Slot.LONG0, Weapon.LMG, 10)
            val name = "Held $held after $late ticks"
            world.play(1, Input(reload = true))
            world.play(late - 1)
            assertTrue(world.play(1, Input(swap = Slot.LONG1)).none { it is Event.ReloadCancelled }, name)
            val swap = if (held) Input(swap = Slot.LONG1) else Input()
            world.play(180 - late - 1, swap)
            assertEquals(listOf(100, 0), listOf(belt.rounds, rifle.rounds), name)
            assertEquals(60, world.soldier.ammo[Calibre.MM762], name)

            // Nor does the refused swap wait for the belt.
            assertTrue(world.play(60, swap).isEmpty(), name)
            assertEquals(belt.serial, world.soldier.gun?.serial, name)
            world.play(1)
            world.play(1, Input(swap = Slot.LONG1))
            world.play(60)
            assertEquals(rifle.serial, world.soldier.gun?.serial, "A new press works. $name")
            assertEquals(listOf(100, 0), listOf(belt.rounds, rifle.rounds), name)
        }
    }

    @Test
    fun `Replay · one round or one assistance setting more gives another digest from the same inputs`() {
        val plan = script(0L to Input(), 60L to Input(swap = Slot.SIDE), 61L to Input(), 90L to Input(swap = Slot.LONG0), 91L to Input())
        fun digest(options: Options = Options(autoReload = false), change: (World) -> Unit = {}): String {
            val world = range.world(seed = 7, options).also(change)
            repeat(300) { rules.step(world, plan(world)) }
            return world.fingerprint()
        }
        assertEquals(digest(), digest(), "The same start gives the same end")
        val digests = mapOf(
            "as it was" to digest(),
            "a round less in the rifle" to digest { it.soldier.gun!!.rounds-- },
            "a round less in the pistol" to digest { it.soldier[Slot.SIDE]!!.rounds-- },
            "a round more in reserve" to digest { it.soldier.ammo.add(Calibre.MM556, 1) },
            "auto reload" to digest(Options(autoReload = true)),
            "auto sidearm" to digest(Options(autoReload = false, autoSidearm = true)),
            "both" to digest(Options(autoReload = true, autoSidearm = true)),
        )
        assertEquals(emptyList(), digests.entries.groupBy({ it.value }, { it.key }).values.filter { it.size > 1 })
    }

    @Test
    fun `Replay · a log keeps its assistance settings and refuses a world with others`() {
        val options = Options(autoReload = false, autoSidearm = true)
        val log = InputLog(range.id, seed = 7, options = options)
        val world = range.world(seed = 7, options)
        repeat(300) {
            log.record(world, Input())
            rules.step(world, Input())
        }
        assertEquals(world.fingerprint(), log.play(range, rules).fingerprint())
        for (other in listOf(options.copy(autoReload = true), options.copy(autoSidearm = false))) {
            assertFailsWith<IllegalArgumentException> { InputLog(range.id, seed = 7, options = options).record(range.world(seed = 7, other), Input()) }
        }
    }
}
