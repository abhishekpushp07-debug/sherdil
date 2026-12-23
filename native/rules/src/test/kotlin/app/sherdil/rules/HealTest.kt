package app.sherdil.rules

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HealTest {
    private val press = Input(heal = true, holdFire = true)
    private val quiet = Input(holdFire = true)

    /** The duel with a low wall between him and his foe. */
    private fun behindSandbags(options: Options) = Scenario(
        id = "sandbags", size = Size(60.0, 60.0), soldier = Vec2(30.0, 40.0), foes = listOf(ScenarioFoe(1, FoeKind.BANDOOKCHI, Vec2(30.0, 30.0))),
        cover = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 39.0, 4.0, 0.4), id = 900)),
    ).world(seed = 7, options).also { it.foes[0].hp = 1e6 }

    private fun hurt(health: Double, vararg bag: Pair<String, Int>, options: Options = Options(), wall: Boolean = false) = (if (wall) behindSandbags(options) else duel(options)).also {
        it.soldier.hp = health
        it.soldier.lowestHp = health
        for ((item, count) in bag) addToBag(it.soldier, item, count)
    }

    private fun World.count(item: String) = soldier.bag.filter { it.itemId == item }.sumOf { it.count }
    private val World.healing get() = soldier.action as? Action.Heal
    private fun assertNear(expected: Double, actual: Double, message: String = "") = assertTrue(abs(expected - actual) < 1e-9, "$message: $actual and not $expected")

    /** A bandage in a game that has gone on for a second. */
    private fun bandaging(health: Double = 40.0, options: Options = Options(), wall: Boolean = false) = hurt(health, "bandage" to 2, options = options, wall = wall).also { world ->
        world.play(press)
        repeat(29) { world.play(quiet) }
        assertEquals(90, assertNotNull(world.healing).ticksLeft)
    }

    @Test
    fun `Heal · what each thing gives, how far and in what time is the design's`() {
        val rows = Design.table("gear").asJsonObject.need("health").asJsonArray.map { it.asJsonObject }.associate { it.need("id").asString to it.need("effect").asString }
        fun numbers(id: String) = Regex("\\d+").findAll(rows.getValue(id)).map { it.value.toInt() }.toList()
        val (more, bandageSeconds, bandageLimit) = numbers("bandage")
        assertEquals(Triple(more.toDouble(), bandageLimit.toDouble(), bandageSeconds * TICKS_PER_SECOND), Remedy.BANDAGE.run { Triple(gives, limit, ticks) })
        for (remedy in listOf(Remedy.FIRST_AID, Remedy.MEDKIT)) {
            val (limit, seconds) = numbers(remedy.id)
            assertEquals(Triple(limit.toDouble(), limit.toDouble(), seconds * TICKS_PER_SECOND), Triple(remedy.gives, remedy.limit, remedy.ticks), remedy.id)
        }
        assertTrue(Remedy.entries.all { itemRow(it.id)?.kind == ItemKind.HEALTH })
    }

    @Test
    fun `Heal · one press takes what suits his health, or says why nothing helps`() {
        val all = listOf("bandage", "firstaid", "medkit")
        val useless = listOf("chai", "painkiller", "adrenaline", "heatpack")
        val cases = listOf(
            Triple(59.0, all, "firstaid"), Triple(60.0, all, "bandage"), Triple(74.0, all, "bandage"), Triple(75.0, all, "medkit"), Triple(99.0, all, "medkit"),
            Triple(30.0, listOf("bandage", "medkit"), "bandage"), Triple(30.0, listOf("medkit"), "medkit"), Triple(60.0, listOf("firstaid", "medkit"), "firstaid"),
            Triple(60.0, listOf("medkit"), "medkit"),
            // Sums of small steps end a hair away from the whole number.
            Triple(60.0 - 1e-12, all, "bandage"), Triple(75.0 - 1e-12, all, "medkit"), Triple(100.0 - 1e-12, all, NoHealing.HEALTHY),
            Triple(100.0, all, NoHealing.HEALTHY), Triple(75.0, listOf("bandage", "firstaid"), NoHealing.NOTHING_THAT_HELPS),
            Triple(30.0, useless, NoHealing.NOTHING_THAT_HELPS), Triple(30.0, emptyList(), NoHealing.NOTHING_THAT_HELPS),
        )
        for ((health, bag, answer) in cases) {
            val world = hurt(health, *bag.map { it to 1 }.toTypedArray())
            val events = world.play(press)
            val name = "At $health with $bag"
            assertEquals(1, events.size, "$name: $events")
            when (val event = events.single()) {
                is Event.HealStarted -> assertEquals(answer, event.itemId, name)
                else -> assertEquals(Event.HealRefused(assertIs(answer)), event, name)
            }
            assertEquals(bag - answer, world.soldier.bag.map { it.itemId }, name)
        }
    }

    @Test
    fun `Heal · it comes evenly, ends on the last tick, and stops at the limit`() {
        for ((item, from, to, ticks) in listOf(Case("bandage", 40.0, 55.0, 120), Case("bandage", 70.0, 75.0, 120), Case("firstaid", 12.5, 75.0, 180), Case("medkit", 75.0, 100.0, 240))) {
            val world = hurt(from, item to 1)
            for (tick in 1..ticks) {
                // One press uses one thing, however long the finger stays.
                val events = world.play(press)
                assertNear(from + (to - from) * tick / ticks, world.soldier.hp, "$item, tick $tick")
                val told = listOfNotNull(Event.HealStarted(item, ticks).takeIf { tick == 1 }, Event.HealEnded(item, done = true).takeIf { tick == ticks })
                assertEquals(told, events, "$item, tick $tick")
            }
            assertNull(world.soldier.action)
            assertEquals(emptyList(), world.soldier.bag, "An empty stack leaves its place free")
            assertEquals(from, world.soldier.lowestHp, "Healing cannot hide a close call")
            repeat(60) { assertEquals(emptyList(), world.play(press)) }
            assertNear(to, world.soldier.hp)
        }
    }

    private data class Case(val item: String, val from: Double, val to: Double, val ticks: Int)

    /** Plays with one bandage or first aid from the first tick on, and hits him just before the healing of this tick. */
    private fun hitWhileHealing(world: World, at: Long, hit: (Soldier) -> Hit): List<Event> {
        val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == at) applyHit(it, hit(it.soldier)) }
        val told = ArrayList<Event>()
        var tick = 0
        while (tick++ < 180 && world.status == Status.PLAYING) {
            rules.step(world, if (tick == 1) press else quiet)
            told += world.events.filter { it is Event.HealEnded }
        }
        return told
    }

    @Test
    fun `Heal · every hit on him breaks it off before that tick heals, and he keeps the rest of what he gained`() {
        val gained = 45.0 * 50 / 180
        val hits = mapOf<String, (Soldier) -> Hit>(
            "a fall" to { Hit(it.id, 20.0, Cause.FALL, it.pos, by = null) },
            "a blast" to { Hit(it.id, 20.0, Cause.BLAST, it.pos, by = null) },
            "a bullet" to { Hit(it.id, 20.0, Cause.BULLET, it.pos, by = null) },
        )
        for ((name, hit) in hits) {
            val world = hurt(30.0, "firstaid" to 1)
            assertEquals(listOf<Event>(Event.HealEnded("firstaid", done = false)), hitWhileHealing(world, at = 50, hit), name)
            assertNear(30.0 + gained - 20.0, world.soldier.hp, name)
            assertEquals(0, world.count("firstaid"), name)
        }
        val worn = hurt(30.0, "firstaid" to 1).also { it.soldier.vest = ArmourLevel.THREE.newVest() }
        assertEquals(listOf<Event>(Event.HealEnded("firstaid", done = false)), hitWhileHealing(worn, at = 50, hits.getValue("a blast")), "A vest takes most of it")
        assertTrue(worn.soldier.vest!!.left < ArmourLevel.THREE.vestDurability)
    }

    @Test
    fun `Heal · what does him no harm breaks nothing off`() {
        for (hit in listOf<(Soldier) -> Hit>(
            { Hit(it.id, 0.0, Cause.BLAST, it.pos, by = null) },
            { Hit(it.id, 20.0, Cause.BULLET, it.pos, by = 77, scale = 0.0) },
            { Hit(1, 5.0, Cause.BULLET, it.pos, by = it.id) },
        )) {
            val world = hurt(30.0, "firstaid" to 1)
            assertEquals(listOf<Event>(Event.HealEnded("firstaid", done = true)), hitWhileHealing(world, at = 50, hit))
            assertNear(75.0, world.soldier.hp)
        }
    }

    @Test
    fun `Heal · a deadly hit in the last tick kills him, although the healing would have saved him`() {
        val world = hurt(1.0, "bandage" to 1)
        assertEquals(listOf<Event>(Event.HealEnded("bandage", done = false)), hitWhileHealing(world, at = 119) { Hit(it.id, 15.9, Cause.FALL, it.pos, by = null) })
        assertEquals(Status.LOST to 0.0, world.status to world.soldier.hp)
    }

    @Test
    fun `Heal · the ring shows at any tick how much is done`() {
        val world = hurt(40.0, "bandage" to 1)
        for (tick in 1..119) {
            world.play(if (tick == 1) press else quiet)
            assertNear(tick / 120.0, assertNotNull(world.copy().healing).share)
        }
        assertEquals(0.0, Action.Heal("bandage", 75.0, 15.0, ticksLeft = 120).share)
    }

    /** He holds his fire here, so only the tap can break it off. */
    @Test
    fun `Heal · a tap on a man he can shoot breaks it off, and a tap on anybody else does not`() {
        val foe = duel().foes.single().id
        val taps = mapOf<String, Pair<Boolean, (World) -> Long>>(
            "a man in sight" to Pair(true) { foe },
            "nobody" to Pair(false) { 9_999 },
            "a man behind a wall" to Pair(false) { it.addCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 34.0, 20.0, 1.0)); foe },
            "one who gave up" to Pair(false) { it.foes.single().surrendered = true; foe },
            "a civilian" to Pair(false) { it.civilians += Civilian(901, it.soldier.pos + Vec2(1.0, -3.0)); 901 },
        )
        for ((name, case) in taps) {
            val (breaks, who) = case
            val world = bandaging()
            val id = who(world)
            // A finger that stays on him says it only once.
            repeat(3) { world.play(quiet.copy(tap = id)) }
            assertEquals(!breaks, world.healing != null, name)
        }
        // He was tapped before the healing began, and the finger is still there.
        val world = hurt(40.0, "bandage" to 1)
        repeat(3) { world.play(quiet.copy(tap = foe)) }
        repeat(119) { world.play(press.copy(tap = foe)) }
        assertNotNull(world.healing)
    }

    @Test
    fun `Heal · only a new press of blind fire that has somebody to shoot at breaks it off`() {
        fun behind(health: Double = 40.0) = hurt(health, "bandage" to 1, wall = true).also { repeat(20) { _ -> it.play(quiet.copy(aad = true)) } }
        val hidden = Input(aad = true)

        val fires = behind().also { it.play(hidden.copy(heal = true)) }
        assertEquals(Guard.DUCKED, fires.soldier.guard)
        repeat(20) { fires.play(hidden) }
        assertNotNull(fires.healing)
        assertTrue(Event.HealEnded("bandage", done = false) in fires.play(hidden.copy(blind = true)))
        assertTrue((1..20).any { fires.play(hidden.copy(blind = true)).any { it is Event.Shot } })

        val held = behind().also { it.play(hidden.copy(heal = true, blind = true)) }
        for (tick in 2..119) {
            assertTrue(held.play(hidden.copy(blind = true)).none { it is Event.Shot })
            assertNotNull(held.healing, "The button was down before, tick $tick")
        }
        val nothing = mapOf<String, (World) -> Unit>(
            "nobody there" to { it.foes.clear() },
            "an empty gun" to { it.soldier.gun!!.rounds = 0; it.soldier.ammo.take(Calibre.MM556, 999) },
            "a man who gave up" to { it.foes.single().surrendered = true },
            "a civilian in the line" to { it.civilians += Civilian(901, it.foes.single().pos + Vec2(0.0, 2.0)) },
        )
        for ((name, change) in nothing) {
            val world = behind().also { it.play(hidden.copy(heal = true)) }.also(change)
            world.play(hidden.copy(blind = true))
            assertNotNull(world.healing, name)
        }
    }

    @Test
    fun `Heal · walking, turning and another stance do not break it, and he never runs`() {
        val world = bandaging()
        val from = world.soldier.pos
        repeat(40) { world.play(quiet.copy(my = 1.0)) }
        assertEquals(Gait.WALK, world.soldier.gait)
        assertNear(Player.WALK * 40 * DT, distance(from, world.soldier.pos))
        for (tick in 1..50) {
            val events = world.play(quiet.copy(mx = -0.5, stance = Stance.CROUCH))
            assertEquals(tick == 50, Event.HealEnded("bandage", done = true) in events)
        }
        assertEquals(Stance.CROUCH, world.soldier.stance)
        assertNear(55.0, world.soldier.hp)
    }

    @Test
    fun `Heal · whatever really begins breaks it off, and he keeps what he has gained`() {
        val begins = listOf<Triple<String, (World) -> Unit, Input>>(
            Triple("sprint", {}, quiet.copy(my = 1.0, sprint = true)),
            Triple("roll", {}, quiet.copy(roll = true)),
            Triple("climb", {}, quiet.copy(climb = true)),
            Triple("swap", {}, quiet.copy(swap = Slot.SIDE)),
            Triple("reload", { it.soldier.gun!!.rounds = 5 }, quiet.copy(reload = true)),
            Triple("drop", {}, quiet.copy(drop = true)),
            Triple("take a gun", { it.addItem("ak", it.soldier.pos, 1, it.newGun(Weapon.AK, 30)) }, quiet.copy(take = -1)),
            Triple("take a thing", { it.addItem("chai", it.soldier.pos, 1) }, quiet.copy(take = -1)),
            Triple("put on a vest", { it.addItem("vest2", it.soldier.pos, 1) }, quiet.copy(take = -1)),
            Triple("fit a part to a gun", { it.soldier[Slot.SIDE] = it.newGun(Weapon.PISTOL, 5); it.addItem(SUPPRESSOR, it.soldier.pos, 1) }, quiet.copy(take = -1)),
        )
        for ((name, setUp, input) in begins) {
            val world = bandaging(wall = true).also(setUp)
            val events = world.play(if (input.take == null) input else input.copy(take = world.items.last().id))
            assertEquals(1, events.count { it == Event.HealEnded("bandage", done = false) }, "$name: $events")
            assertNull(world.healing, name)
            val gained = world.soldier.hp
            assertTrue(gained in 43.7..43.9, "$name: $gained")
            repeat(150) { world.play(quiet) }
            assertEquals(gained to 1, world.soldier.hp to world.count("bandage"), name)
        }
    }

    @Test
    fun `Heal · a press that begins nothing breaks nothing off, and a button that was down before does not count`() {
        val nothing = listOf<Triple<String, (World) -> Unit, Input>>(
            Triple("sprint without a push", {}, quiet.copy(sprint = true)),
            Triple("sprint out of breath", { it.soldier.lockTicks = 200 }, quiet.copy(my = 1.0, sprint = true)),
            Triple("roll out of breath", { it.soldier.lockTicks = 200 }, quiet.copy(roll = true)),
            Triple("climb with nothing there", {}, quiet.copy(climb = true)),
            Triple("swap to the gun in his hand", {}, quiet.copy(swap = Slot.LONG0)),
            Triple("swap to an empty place", { it.soldier[Slot.LONG1] = null }, quiet.copy(swap = Slot.LONG1)),
            Triple("reload a full gun", { it.soldier.gun!!.rounds = it.soldier.gun!!.weapon.magazine }, quiet.copy(reload = true)),
            Triple("reload without rounds", { it.soldier.gun!!.rounds = 5; for (calibre in Calibre.entries) it.soldier.ammo.take(calibre, calibre.carry) }, quiet.copy(reload = true)),
            Triple("take what is not there", {}, quiet.copy(take = 9_999)),
            Triple("take what is too heavy", { it.addItem("chai", it.soldier.pos, 1); addToBag(it.soldier, "medkit", 20) }, quiet.copy(take = -1)),
            Triple("a pack thing put down", {}, quiet.copy(dropPack = DropPack("bandage", 1))),
        )
        for ((name, setUp, input) in nothing) {
            val world = bandaging().also(setUp)
            world.play(if (input.take != -1L) input else input.copy(take = world.items.last().id))
            assertEquals(89, world.healing?.ticksLeft, name)
        }
        // Reload is a level: while it stays down he loads whenever he can. Sprint is one too.
        val held = quiet.copy(reload = true, sprint = true, my = 1.0)
        val world = hurt(40.0, "bandage" to 1).also { it.soldier.gun!!.rounds = 5 }
        repeat(20) { world.play(held) }
        world.play(held.copy(heal = true))
        for (tick in 2..120) {
            assertNotNull(world.healing, "Tick $tick")
            world.play(held)
            if (tick < 120) assertEquals(Gait.WALK, world.soldier.gait)
        }
        assertNear(55.0, world.soldier.hp)
        world.play(held)
        assertEquals(Gait.SPRINT, world.soldier.gait)
        assertIs<Action.Reload>(world.soldier.action)
    }

    @Test
    fun `Heal · with the sprint button held he runs away as soon as the stick is pushed out`() {
        val world = bandaging()
        for (push in listOf(0.0, 0.2, 0.4)) {
            world.play(quiet.copy(my = push, sprint = true))
            assertNotNull(world.healing, "Push $push")
        }
        world.play(quiet.copy(my = 1.0, sprint = true))
        assertNull(world.healing)
        assertEquals(Gait.SPRINT, world.soldier.gait)
    }

    @Test
    fun `Heal · begun in a sprint from two quick pushes, it goes on while the stick stays out`() {
        val world = hurt(40.0, "bandage" to 1)
        val push = quiet.copy(my = 1.0)
        for (input in listOf(push, quiet, push)) world.play(input)
        assertEquals(Gait.SPRINT, world.soldier.gait)
        world.play(push.copy(heal = true))
        repeat(20) {
            world.play(push)
            assertNotNull(world.healing)
            assertEquals(Gait.WALK, world.soldier.gait)
        }
    }

    @Test
    fun `Heal · two quick pushes of the stick are a sprint and break it off, and one long push is not`() {
        val world = bandaging()
        val push = quiet.copy(my = 1.0)
        repeat(10) { world.play(push) }
        assertNotNull(world.healing)
        repeat(3) { world.play(quiet) }
        world.play(push)
        assertNull(world.healing)
        assertEquals(Gait.SPRINT, world.soldier.gait)
    }

    @Test
    fun `Heal · a second press while he heals spends nothing more`() {
        val world = bandaging()
        assertEquals(listOf<Event>(Event.HealRefused(NoHealing.BUSY)), world.play(press))
        assertEquals(89 to 1, world.healing?.ticksLeft to world.count("bandage"))
    }

    @Test
    fun `Heal · whatever ends it, pressing again in that same tick does not use a second one`() {
        for ((name, other) in listOf(
            "reload" to press.copy(reload = true), "tap" to press.copy(tap = duel().foes.single().id), "drop" to press.copy(drop = true),
            "sprint" to press.copy(my = 1.0, sprint = true), "swap" to press.copy(swap = Slot.SIDE), "roll" to press.copy(roll = true),
        )) {
            val world = bandaging().also { it.soldier.gun!!.rounds = 5 }
            val events = world.play(other)
            assertTrue(Event.HealEnded("bandage", done = false) in events && Event.HealRefused(NoHealing.BUSY) in events, "$name: $events")
            assertEquals(1, world.count("bandage"), name)
        }
    }

    @Test
    fun `Heal · with take in the same tick he heals, and the thing stays where it is until he asks again`() {
        for (item in listOf("chai", "vest2")) {
            val world = hurt(40.0, "bandage" to 3).also { it.addItem(item, it.soldier.pos, 1) }
            val both = press.copy(take = world.items.last().id)
            assertEquals(listOf<Event>(Event.HealStarted("bandage", 120)), world.play(both), item)
            repeat(119) { world.play(both) }
            assertNear(55.0, world.soldier.hp, item)
            assertEquals(2, world.count("bandage"), item)
            world.play(quiet)
            assertTrue(Event.Picked(item, 1) in world.play(quiet.copy(take = both.take)), item)
        }
    }

    @Test
    fun `Heal · whatever he presses together, nothing that heals is ever used for nothing`() {
        var used = 0
        for (seed in 1L..60L) {
            val world = (if (seed % 2 == 0L) behindSandbags(Options()) else duel()).also { for (item in listOf("bandage", "chai", "medkit", "vest1")) it.addItem(item, it.soldier.pos, 2) }
            val pilot = randomPilot(seed)
            val rng = Rng(seed)
            for (tick in 1..900) {
                if (world.healing == null) world.soldier.hp = 40.0
                if (world.count("bandage") == 0) addToBag(world.soldier, "bandage", 3)
                fun things() = Remedy.entries.sumOf { world.count(it.id) } + world.items.filter { item -> Remedy.entries.any { it.id == item.itemId } }.sumOf { it.count }
                val before = things()
                val events = world.play(pilot(world).copy(heal = rng.next() < 0.2)).toList()
                val started = events.count { it is Event.HealStarted }
                assertEquals(started, before - things(), "Seed $seed, tick $tick: $events")
                if (started == 0) continue
                used++
                val struck = events.any { it is Event.Hit && it.target == world.soldier.id }
                assertTrue(world.healing != null || struck, "Seed $seed, tick $tick: $events")
                assertTrue(events.none { it is Event.HealEnded } || struck, "Seed $seed, tick $tick: $events")
            }
        }
        assertTrue(used > 500, "He healed only $used times")
    }

    @Test
    fun `Heal · a press that is refused does not give up his reload`() {
        for ((health, bag) in listOf(100.0 to "bandage", 40.0 to "chai")) {
            val world = hurt(health, bag to 1).also { it.soldier.gun!!.rounds = 5 }
            repeat(10) { world.play(quiet.copy(reload = true)) }
            assertIs<Event.HealRefused>(world.play(press).single())
            assertIs<Action.Reload>(world.soldier.action)
        }
    }

    @Test
    fun `Heal · it gives up a reload with every round, but never a swap, a roll or a belt that is nearly in`() {
        val loading = hurt(40.0, "bandage" to 1).also { it.soldier.gun!!.rounds = 5 }
        val rounds = loading.allRounds(Calibre.MM556)
        repeat(10) { loading.play(quiet.copy(reload = true)) }
        val weapon = loading.soldier.gun!!.weapon
        assertEquals(listOf(Event.ReloadCancelled(weapon), Event.HealStarted("bandage", 120)), loading.play(press))
        assertEquals(rounds, loading.allRounds(Calibre.MM556))

        val swapping = hurt(40.0, "bandage" to 1).also { it.play(quiet.copy(swap = Slot.SIDE)) }
        val rolling = hurt(40.0, "bandage" to 1).also { it.play(quiet.copy(roll = true)) }
        val gettingUp = hurt(40.0, "bandage" to 1).also { it.soldier.action = Action.Recover(5) }
        val climbing = hurt(40.0, "bandage" to 1, wall = true).also { it.play(quiet.copy(climb = true)) }
        val belt = armed(Weapon.LMG, rounds = 0, reserve = 100).also {
            it.soldier.hp = 40.0
            addToBag(it.soldier, "bandage", 1)
            it.play(quiet.copy(reload = true))
            while (!it.soldier.beltIsLate) it.play(quiet)
        }
        for (world in listOf(swapping, rolling, gettingUp, climbing, belt)) {
            val busy = assertNotNull(world.soldier.action)
            assertTrue(Event.HealRefused(NoHealing.BUSY) in world.play(press), "$busy")
            assertEquals(1, world.count("bandage"), "$busy")
        }
    }

    @Test
    fun `Heal · with an empty gun he heals first and loads after it, and draws no pistol`() {
        val world = bandaging(options = Options(autoReload = true, autoSidearm = true))
        world.soldier.gun!!.rounds = 0
        for (tick in 1..90) {
            assertNotNull(world.healing, "Tick $tick")
            world.play()
        }
        assertEquals(Slot.LONG0, world.soldier.hand)
        world.play()
        assertIs<Action.Reload>(world.soldier.action)
    }

    /** He fires until his last round leaves, and presses this many ticks later. */
    private fun afterTheLastRound(wait: Int): World {
        val world = duel(Options(autoReload = false, autoSidearm = true)).also { addToBag(it.soldier, "bandage", 1) }
        world.soldier.gun!!.rounds = 1
        val copy = world.copy()
        var ticks = 0
        while (copy.play().none { it is Event.Dry }) ticks++
        repeat(ticks + wait) { world.play() }
        world.soldier.hp = 40.0
        world.play(Input(heal = true))
        return world
    }

    @Test
    fun `Heal · in the tick of his last round he heals and does not shoot, and one tick later the pistol is on its way`() {
        val now = afterTheLastRound(wait = 0)
        assertEquals(1, now.soldier.gun!!.rounds)
        repeat(119) {
            assertNotNull(now.healing)
            assertTrue(now.play().none { it is Event.Shot })
        }
        assertEquals(Slot.LONG0, now.soldier.hand)
        val late = afterTheLastRound(wait = 1)
        assertEquals(listOf<Event>(Event.HealRefused(NoHealing.BUSY)), late.events)
        assertIs<Action.Swap>(late.soldier.action)
    }

    @Test
    fun `Heal · nothing is fired from the tick in which it begins to its end, and then he aims anew and goes on`() {
        val world = duel().also { addToBag(it.soldier, "bandage", 1) }
        while (world.play().none { it is Event.Shot }) Unit
        world.soldier.hp = 40.0
        val foe = world.foes.single()
        // The man he fought walks round him. He keeps facing him.
        repeat(120) { tick ->
            assertTrue(world.play(Input(heal = tick == 0)).none { it is Event.Shot }, "Tick $tick")
            foe.pos = world.soldier.pos + forward(tick * 0.01) * 10.0
            if (tick > 1) assertTrue(abs(turn(world.soldier.heading, headingOf(foe.pos - world.soldier.pos))) < 0.02, "Tick $tick")
        }
        assertNull(world.healing)
        var pause = 0
        while (world.play().none { it is Event.Shot }) pause++
        assertTrue(pause > 3, "He aimed for only $pause ticks")
    }

    @Test
    fun `Heal · a man who gave up, a civilian or a tied man beside him changes nothing`() {
        val world = hurt(40.0, "bandage" to 1)
        world.foes[0].surrendered = true
        world.foes[0].pos = world.soldier.pos + Vec2(0.0, -1.0)
        world.civilians += Civilian(901, world.soldier.pos + Vec2(1.0, 0.0))
        world.tied += world.soldier.pos + Vec2(-1.0, 0.0)
        repeat(120) { world.play(if (it == 0) press.copy(holdFire = false) else Input()) }
        assertEquals(listOf<Event>(Event.HealEnded("bandage", done = true)), world.events.filter { it is Event.HealEnded })
        assertNear(55.0, world.soldier.hp)
    }

    @Test
    fun `Heal · he goes down behind cover and up again, and it goes on all the time`() {
        val world = hurt(40.0, "bandage" to 1, wall = true)
        val guards = HashSet<Guard>()
        repeat(120) { tick ->
            assertTrue(world.play(Input(heal = tick == 0, aad = tick in 10..70)).none { it is Event.Shot }, "Tick $tick")
            guards += world.soldier.guard
        }
        assertEquals(setOf(Guard.OPEN, Guard.DUCKED, Guard.PEEKING), guards)
        assertEquals(Event.HealEnded("bandage", done = true), world.events.single { it is Event.HealEnded })
        assertNear(55.0, world.soldier.hp)
    }

    @Test
    fun `Heal · the dead begin nothing`() {
        val world = hurt(0.0, "bandage" to 1)
        assertTrue(world.play(press).none { it is Event.HealStarted })
        assertEquals(1, world.count("bandage"))
    }
}
