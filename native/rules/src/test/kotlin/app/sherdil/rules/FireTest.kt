package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.nextUp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FireTest {
    /** A soldier with one foe to the north of him who outlives any burst. */
    private fun lane(metres: Double = 10.0, seed: Long = 7): World {
        val foe = ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 300.0 - metres))
        val scenario = Scenario("lane", Size(60.0, 310.0), soldier = Vec2(20.0, 300.0), foes = listOf(foe))
        return scenario.world(seed).apply { foes[0].hp = 1e9 }
    }

    /** Plays on and answers with the ticks at which the soldier fired, counting from 1. */
    private fun World.shots(ticks: Int, controls: (Int) -> Input = { Input() }) = (1..ticks).flatMap { tick ->
        Rules.BASE.step(this, controls(tick))
        List(events.count { it is Event.Shot }) { tick }
    }

    private class Busy(val name: String, val start: (Soldier) -> Unit = {}, val controls: (Int) -> Input = { Input() })

    @Test
    fun `Fire · busy hands cannot fire`() {
        val fresh = checkNotNull(lane().soldier.gun)
        assertEquals(listOf(Weapon.INSAS, FireMode.BURST, 0.0, 0.0, 20), listOf(fresh.weapon, fresh.mode, fresh.bloom, fresh.cooldown, fresh.rounds))

        for (busy in listOf(
            Busy("a sprint") { Input(mx = 1.0, sprint = true) },
            Busy("changing stance") { tick -> Input(stance = if (tick <= PRONE_TICKS) Stance.PRONE else Stance.STAND) },
            Busy("changing guns") { tick -> Input(swap = if (tick <= 12) Slot.SIDE else Slot.LONG0) },
            Busy("a roll", start = { it.action = Action.Roll(0.0, 99) }),
            Busy("a climb", start = { it.action = Action.Climb(99) }),
            Busy("a new magazine", start = { it.gun?.rounds = 9 }) { Input(reload = true) },
        )) {
            val world = lane().apply { busy.start(soldier) }
            assertEquals(emptyList(), world.shots(30, busy.controls), "Shots during ${busy.name}")
            // The same man with free hands fires, so the silence above came from his hands.
            world.soldier.action = null
            world.soldier.change = null
            world.soldier.hand = Slot.LONG0
            assertEquals(11, world.shots(30).firstOrNull(), "First shot after ${busy.name}")
        }
    }

    @Test
    fun `Fire · a steady aim is not ready while his hands are busy`() {
        for (busy in listOf(
            Busy("a sprint", { it.gait = Gait.SPRINT }),
            Busy("a stance", { it.change = StanceChange(Stance.CROUCH, 5) }),
            Busy("a swap", { it.action = Action.Swap(Slot.SIDE, 5) }),
            Busy("a roll", { it.action = Action.Roll(0.0, 5) }),
            Busy("a climb", { it.action = Action.Climb(5) }),
            Busy("a new magazine", { it.action = Action.Reload(checkNotNull(it.gun).serial, ReloadStage.START, 5) }),
            Busy("a khukri", { it.hand = Slot.KHUKRI }),
        )) {
            val world = lane()
            world.shots(11)
            assertTrue(world.soldier.ready, busy.name)
            busy.start(world.soldier)
            assertFalse(world.soldier.ready, busy.name)
        }
    }

    private fun World.chance() = with(checkNotNull(soldier.gun)) { hitChance(this@chance, soldier, foes[0], weapon, bloom) }

    @Test
    fun `Fire · he answers a man who peeks, at half the chance`() {
        fun peeking(metres: Double, seed: Long = 7) = lane(metres, seed).apply { foes[0].posture = Posture.PEEK }
        assertEquals(0.37, peeking(30.0).chance(), 1e-12)
        var saved = 0
        for (seed in 1L..100L) {
            val world = peeking(30.0, seed)
            assertEquals(listOf(11), world.shots(11), "Seed $seed")
            val draw = Rng(seed).next()
            assertEquals(draw < 0.37, world.events.any { it is Event.Hit }, "Seed $seed drew $draw")
            if (draw in 0.37..0.74) saved++
        }
        assertTrue(saved > 10, "Peeking saved him only $saved times, so the half chance is hardly tested")
    }

    @Test
    fun `Fire · a peeking man too far, too low or too quick gets no shot`() {
        fun shots(metres: Double, hand: Slot = Slot.LONG0, change: (Foe) -> Unit = {}) = lane(metres).apply {
            soldier.hand = hand
            foes[0].posture = Posture.PEEK
            change(foes[0])
        }.shots(30).size
        val prone: (Foe) -> Unit = { it.stance = Stance.PRONE }
        val crossing: (Foe) -> Unit = { it.velocity = Vec2(2.0, 0.0) }

        assertTrue(shots(20.0, Slot.SIDE) > 0, "A pistol reaches 20 m")
        assertEquals(0, shots(25.0, Slot.SIDE), "A pistol has 0.37 at 25 m even in the open")
        assertTrue(shots(78.0) > 0)
        assertTrue(shots(60.0, change = prone) > 0)
        assertEquals(0, shots(70.0, change = prone))
        assertTrue(shots(70.0, change = crossing) > 0)
        assertEquals(0, shots(78.0, change = crossing))
    }

    @Test
    fun `Fire · he watches from behind a wall and fires when he rises`() {
        val world = lane()
        world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(19.0, 299.0, 2.0, 0.4))
        world.soldier.stance = Stance.CROUCH
        assertEquals(emptyList(), world.shots(40))
        assertEquals(listOf(5L), world.visible)
        val shots = world.shots(40) { Input(stance = Stance.STAND) }
        assertEquals(CROUCH_TICKS + 10, shots.firstOrNull())
    }

    /** Holds or releases the trigger for some ticks and answers with the ticks at which rounds left, counting from 0. */
    private fun Gun.pull(ticks: Int, held: Boolean = true) = (0 until ticks).flatMap { tick -> List(trigger(this, held)) { tick } }

    private fun gun(weapon: Weapon, mode: FireMode) = Gun(1, weapon).also { it.mode = mode }

    @Test
    fun `Fire · auto fire waits for the threshold`() {
        val world = lane(metres = 75.0)
        val walk = Input(mx = 0.5)
        assertEquals(emptyList(), world.shots(60) { walk }, "Walking sideways at 75 m")
        assertTrue(world.soldier.ready, "He is steady, so only the chance holds him back")
        assertEquals(0.36, world.chance(), 0.01)
        assertEquals(1, world.shots(30).first(), "He stops, and fires at once")
        assertEquals(0.52, lane(metres = 75.0).chance(), 0.01)

        // Every gun, each third metre of the way: a shot exactly where the authored number is reached.
        for (weapon in Weapon.entries.filter { it.rpm > 0.0 }) {
            var near = 0
            var far = 0
            for (metres in 1..220 step 3) {
                val lane = lane(metres.toDouble())
                lane.soldier.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
                lane.soldier[lane.soldier.hand] = lane.newGun(weapon)
                val due = metres <= weapon.sight.limit && aimChance(lane, lane.soldier, lane.foes[0], weapon) >= weapon.fireAt
                assertEquals(due, lane.shots(60).isNotEmpty(), "${weapon.id} at $metres m")
                if (due) near++ else far++
            }
            assertTrue(near > 0 && far > 0, weapon.id)
        }
        for (launcher in listOf(Weapon.UBGL, Weapon.ROCKET)) {
            val lane = lane(metres = 30.0)
            lane.soldier[Slot.LONG0] = lane.newGun(launcher)
            assertEquals(emptyList(), lane.shots(200), launcher.id)
        }
    }

    @Test
    fun `Fire · a raised shield stops him, even when the player taps the man`() {
        val world = lane()
        world.foes[0].posture = Posture.SHIELD
        world.foes[0].heading = PI
        assertEquals(0.0, aimChance(world, world.soldier, world.foes[0], Weapon.INSAS))
        assertEquals(emptyList(), world.shots(40) { Input(tap = 5) })
        world.foes[0].posture = Posture.OPEN
        assertEquals(1, world.shots(1).size, "He was steady, so only the shield held him back")
    }

    @Test
    fun `Fire · he does not fire in the tick he dies`() {
        fun lastTick(hp: Double): Int {
            val world = lane()
            world.shots(20) { Input(tap = 5, holdFire = true) }
            Rules.BASE.with(Stage.AI) { it.soldier.hp = hp }.step(world, Input(tap = 5))
            return world.events.count { it is Event.Shot }
        }
        assertEquals(1, lastTick(hp = 1.0))
        assertEquals(0, lastTick(hp = 0.0))
    }

    @Test
    fun `Fire · an unsteady gun waits, and its rounds go wide`() {
        val waiting = lane(metres = 30.0)
        waiting.shots(11) { Input(holdFire = true) }
        waiting.soldier.gun?.bloom = 0.5
        assertEquals(emptyList(), waiting.shots(1), "0.37 is less than he waits for")

        // The round at a man who peeks has a chance of its own, and that one loses to bloom as well.
        var wide = 0
        for (seed in 1L..100L) {
            val world = lane(metres = 30.0, seed = seed)
            world.soldier[Slot.LONG0] = world.newGun(Weapon.AK)
            world.foes[0].posture = Posture.PEEK
            world.shots(11) { Input(holdFire = true) }
            world.soldier.gun?.bloom = 0.3
            assertEquals(1, world.shots(1).size)
            val draw = Rng(seed).next()
            val chance = 0.66 * 0.7 * 0.5
            assertEquals(draw < chance, world.events.any { it is Event.Hit }, "Seed $seed")
            if (draw in chance..0.33) wide++
        }
        assertTrue(wide > 3, "Only $wide rounds went wide through bloom alone")
    }

    @Test
    fun `Fire · another gun of the same model settles from the beginning`() {
        for (before in listOf(6, 20)) {
            val world = lane()
            world.shots(before) { Input(holdFire = true) }
            world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
            assertEquals(11, world.shots(20).first(), "After $before ticks with the old one")
        }
    }

    @Test
    fun `Fire · an empty shotgun is not ready while the first round goes in`() {
        val world = lane()
        world.soldier[Slot.LONG0] = world.newGun(Weapon.SHOTGUN)
        world.shots(20) { Input(holdFire = true) }
        val gun = checkNotNull(world.soldier.gun)
        world.soldier.action = Action.Reload(gun.serial, ReloadStage.START, 9)
        assertTrue(world.soldier.ready)
        gun.rounds = 0
        assertFalse(world.soldier.ready)
    }

    @Test
    fun `Fire · letting go of hold fire sends nothing through a wall`() {
        fun wall(world: World) = world.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(15.0, 295.0, 10.0, 1.0))
        val world = lane()
        world.shots(20) { Input(tap = 5, holdFire = true) }
        val stone = wall(world)
        assertEquals(emptyList(), world.shots(1) { Input(holdFire = true) })
        assertTrue(world.soldier.ready && world.soldier.aim.target == 5L, "Steady on the man he was told to shoot")
        assertEquals(emptyList(), world.shots(30), "Let go behind the wall")
        world.removeCover(stone)
        assertEquals(listOf(1), world.shots(1), "Only the wall was in the way")

        // The man steps behind it after the soldier looked around, so he still counts as in view.
        val late = lane()
        late.shots(20) { Input(tap = 5, holdFire = true) }
        val steps = Rules.BASE.with(Stage.AI) { wall(it) }
        steps.step(late, Input())
        assertTrue(5L in late.visible)
        assertEquals(0, late.events.count { it is Event.Shot })
    }

    @Test
    fun `Fire · no round is meant for a man who fell in the middle of the burst`() {
        for (fall in listOf<(Foe) -> Unit>({ it.hp = 0.0 }, { it.surrendered = true })) {
            val world = lane().apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(22.0, 285.0), 1e9, Routine.Stand) }
            assertEquals(listOf(11), world.shots(11), "The first round of a burst")
            val targets = mutableListOf<Pair<Int, Long>>()
            for (tick in 1..30) {
                Rules.BASE.with(Stage.AI) { fall(it.foes[0]) }.step(world, Input())
                targets += world.events.filterIsInstance<Event.Shot>().map { tick to it.target }
            }
            assertEquals(setOf(6L), targets.map { it.second }.toSet())
            assertTrue(targets.first().first >= 11, "He settles on the next man first, and fired on tick ${targets.first().first}")
        }

        // Several rounds can be due in one tick. The one that kills is the last.
        val late = gun(Weapon.CARBINE, FireMode.AUTO).also { it.cooldown = -1.0 }
        assertEquals(1, trigger(late, held = true) { false })
        late.cooldown = -1.0
        assertTrue(trigger(late, held = true) > 1)
    }

    @Test
    fun `Fire · a trial asks for another chance and distance and nothing else changes`() {
        fun trial(metres: Double, fireAt: Double, limit: Double, input: Input = Input(), change: (World) -> Unit = {}): Int {
            val world = lane(metres)
            lookAround(world)
            world.soldier.aim.target = 5
            change(world)
            return (1..60).sumOf {
                world.events.clear()
                world.controls = input
                fireWhen(world, fireAt, limit)
                world.events.count { it is Event.Shot }
            }
        }
        val far = Double.MAX_VALUE
        assertEquals(0, trial(100.0, Weapon.INSAS.fireAt, Weapon.INSAS.sight.limit), "Too far for him by himself")
        assertEquals(0, trial(100.0, 0.0, Weapon.INSAS.sight.limit))
        assertEquals(0, trial(100.0, Weapon.INSAS.fireAt, far))
        assertTrue(trial(100.0, 0.0, far) > 0)
        assertEquals(0, trial(200.0, 0.0, far), "A round that cannot hit is never fired")
        assertEquals(lane().shots(60).size, trial(10.0, 0.0, far), "As fast as in play")

        assertEquals(0, trial(10.0, 0.0, far, Input(holdFire = true)))
        assertEquals(0, trial(10.0, 0.0, far) { it.foes[0].surrendered = true })
        assertEquals(0, trial(10.0, 0.0, far) { it.foes[0].hp = 0.0 })
        assertEquals(0, trial(10.0, 0.0, far) { it.civilians += Civilian(90, Vec2(20.0, 295.0)) })
        assertEquals(0, trial(10.0, 0.0, far) { it.soldier.gait = Gait.SPRINT })

        // A sniper reaches farther than he sees. Nobody shoots at a man he cannot see.
        val long = Scenario("long", Size(60.0, 400.0), Vec2(20.0, 390.0), foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 40.0)))).world(seed = 7)
        long.soldier[Slot.LONG0] = long.newGun(Weapon.SNIPER)
        lookAround(long)
        long.soldier.aim.target = 5
        repeat(120) { fireWhen(long, 0.0, far) }
        assertTrue(long.soldier.ready && aimChance(long, long.soldier, long.foes[0], Weapon.SNIPER) > 0.3)
        assertEquals(0, long.events.count { it is Event.Shot }, "At 350 m, past his sight of 340 m")
        long.visible += 5L
        fireWhen(long, 0.0, far)
        assertEquals(1, long.events.count { it is Event.Shot }, "Being seen is all that was missing")
    }

    @Test
    fun `Fire · a chance exactly at the threshold is enough`() {
        fun steady() = lane(metres = 1.0).also { it.shots(11) { Input(holdFire = true) } }
        fun chance(bloom: Double) = steady().let { aimChance(it, it.soldier, it.foes[0], Weapon.INSAS, bloom) }
        val exact = 0.4594594594594594
        val below = generateSequence(exact) { it.nextUp() }.first { chance(it) != chance(exact) }
        assertEquals(Weapon.INSAS.fireAt, chance(exact))
        assertTrue(chance(below) < chance(exact) && chance(exact) - chance(below) < 1e-15, "The next chance down")
        for ((bloom, shots) in listOf(exact to 1, below to 0)) {
            val world = steady()
            world.soldier.gun?.bloom = bloom
            assertEquals(shots, world.shots(1).size, "Chance ${chance(bloom)}")
        }
        // The same edge from the other side: his chance stays and the threshold moves.
        for ((up, shots) in listOf(false to 1, true to 0)) {
            val world = steady()
            val aim = aimChance(world, world.soldier, world.foes[0], Weapon.INSAS)
            world.events.clear()
            world.controls = Input()
            fireWhen(world, if (up) aim.nextUp() else aim, Double.MAX_VALUE)
            assertEquals(shots, world.events.count { it is Event.Shot })
        }
    }

    @Test
    fun `Fire · goli roko stops all fire`() {
        val world = lane()
        assertEquals(emptyList(), world.shots(120) { Input(holdFire = true) })
        assertTrue(world.soldier.ready, "He settles while he waits")
        assertEquals(listOf(1), world.shots(1), "He fires on the tick of the release")
        assertEquals(emptyList(), world.shots(120) { Input(holdFire = true) }, "Held in the middle of a burst")
    }

    @Test
    fun `Fire · seeded dice hit, miss and kill`() {
        val world = lane()
        val foe = world.foes[0]
        val landed = mutableListOf<Double>()
        repeat(2000) { round ->
            // A copy of the dice shows what each draw must be, and how many a round takes.
            val dice = Rng(world.rng.state.toLong())
            world.events.clear()
            val before = foe.hp
            shootAt(world, world.soldier, Weapon.INSAS, foe, chance = 0.3)
            val hit = dice.next() < 0.3
            repeat(if (hit) 1 else 2) { dice.next() }
            assertEquals(dice.state, world.rng.state, "Draws of round $round")
            assertEquals(hit, foe.hp < before, "Round $round")
            assertEquals(if (hit) 0 else 1, world.events.count { it is Event.Miss })
            world.events.filterIsInstance<Event.Miss>().forEach {
                landed += distance(it.at, foe.pos)
                assertEquals(it.at, world.events.filterIsInstance<Event.Impact>().single().at)
            }
        }
        assertTrue(landed.min() in 0.5..0.55 && landed.max() in 1.95..2.0, "${landed.min()} to ${landed.max()}")

        fun fight(seed: Long) = lane(metres = 30.0, seed = seed).let { fight ->
            fight.foes[0].hp = 100.0
            val events = (1..300).flatMap { tick -> Rules.BASE.step(fight, Input()); fight.events.map { tick to it } }
            assertEquals(0.0, fight.foes[0].hp)
            val death = events.single { it.second is Event.Kill }.first
            assertEquals(death, events.last { it.second is Event.Shot }.first, "No round after his death")
            assertEquals(null, fight.soldier.aim.target)
            events
        }
        assertEquals(fight(7), fight(7), "The same dice, the same fight")
        assertTrue((1L..5L).map(::fight).distinct().size > 1)

        val late = lane().also { it.foes[0].hp = 0.0 }
        shootAt(late, late.soldier, Weapon.INSAS, late.foes[0], chance = 1.0)
        assertEquals(emptyList(), late.events.filter { it is Event.Hit || it is Event.Kill }, "Nobody dies twice")
    }

    @Test
    fun `Fire · cover blocks and weakens a round`() {
        /** Ten metres to the man, with this piece halfway, and a round that is sure to hit or sure to go wide. */
        fun shoot(kind: CoverKind?, chance: Double, seed: Long = 7, weapon: Weapon = Weapon.INSAS): World {
            val world = lane(seed = seed)
            world.soldier.stance = Stance.CROUCH
            world.foes[0].stance = Stance.CROUCH
            if (kind != null) world.addCover(kind, Shape.Box(10.0, 294.0, 20.0, 1.0))
            shootAt(world, world.soldier, weapon, world.foes[0], chance)
            return world
        }
        fun World.end() = events.filterIsInstance<Event.Impact>().single().also { assertEquals(it.at, events.filterIsInstance<Event.Miss>().single().at) }
        fun World.damage() = events.filterIsInstance<Event.Hit>().single().damage

        val stone = shoot(CoverKind.STONE_WALL_HIGH, chance = 1.0)
        assertEquals(Event.Impact(Vec2(20.0, 295.0), CoverMaterial.STONE), stone.end(), "It stops at the near face")
        assertEquals(1e9, stone.foes[0].hp)
        assertEquals(shoot(null, chance = 1.0).damage() / 2, shoot(CoverKind.CRATE, chance = 1.0).damage(), 1e-6)
        assertEquals(CoverMaterial.WOOD, shoot(CoverKind.CRATE, chance = 1.0, weapon = Weapon.PISTOL).end().material, "A pistol does not get through")

        for (seed in 1L..50L) {
            val open = shoot(null, chance = 0.0, seed)
            val walled = shoot(CoverKind.STONE_WALL_HIGH, chance = 0.0, seed)
            assertEquals(null, open.end().material)
            assertEquals(CoverMaterial.STONE, walled.end().material, "A round that goes wide does not fly through a wall")
            assertEquals(295.0, walled.end().at.y, 1e-9)
            val crate = shoot(CoverKind.CRATE, chance = 0.0, seed)
            assertEquals(open.end().at, crate.end().at, "It flies on through wood")
            assertEquals(CoverKind.CRATE.hp - Weapon.INSAS.damage, crate.cover.single().hp, "and wears it like any other round")
            assertEquals(CoverKind.STONE_WALL_HIGH.hp, walled.cover.single().hp, "Stone never breaks")
            assertEquals(open.rng.state, walled.rng.state, "The wall takes no draw")
            // A piece behind the one that stops the round is not struck.
            val covered = lane(seed = seed)
            covered.addCover(CoverKind.STONE_WALL_HIGH, Shape.Box(10.0, 294.0, 20.0, 1.0))
            covered.addCover(CoverKind.CRATE, Shape.Box(10.0, 292.0, 20.0, 1.0))
            shootAt(covered, covered.soldier, Weapon.INSAS, covered.foes[0], chance = 0.0)
            assertEquals(CoverKind.CRATE.hp, covered.cover.last().hp)
        }
    }

    @Test
    fun `Fire · a wide round wears every piece up to the one that stops it, whoever fired`() {
        for (seed in 1L..50L) for (foeFires in listOf(false, true)) {
            val world = lane(seed = seed)
            val soldier = world.soldier
            val foe = world.foes[0]
            soldier.stance = Stance.CROUCH
            foe.stance = Stance.CROUCH
            val (shooter, target) = if (foeFires) foe to soldier else soldier to foe
            // The rifle goes through wood and stops in the thin wall. The last crate is behind that.
            val kinds = listOf(CoverKind.CRATE, CoverKind.LOG_PILE, CoverKind.HUT_WALL, CoverKind.CRATE)
            for ((place, kind) in kinds.withIndex()) {
                val metres = 2.0 + place * 1.5
                world.addCover(kind, Shape.Box(10.0, if (foeFires) 290.0 + metres else 299.5 - metres, 20.0, 0.5))
            }
            shootAt(world, shooter, Weapon.INSAS, target, chance = 0.0)
            assertEquals(CoverMaterial.THINWALL, world.events.filterIsInstance<Event.Impact>().single().material)
            assertEquals(listOf(27.0, 27.0, 27.0, 0.0), kinds.zip(world.cover) { kind, piece -> kind.hp - piece.hp }, "Seed $seed, the foe fires: $foeFires")
        }
    }

    @Test
    fun `Fire · a shot makes noise`() {
        for (row in Design.table("weapons").asJsonArray.map { it.asJsonObject }) {
            val weapon = Weapon.entries.first { it.id == row["id"].asString }
            for (chance in listOf(0.0, 1.0)) {
                val world = lane()
                shootAt(world, world.soldier, weapon, world.foes[0], chance)
                val noise = world.events.filterIsInstance<Event.Noise>().single()
                assertEquals(Event.Noise(0, Vec2(20.0, 300.0), row["noise"].asDouble, height = 1.6), noise, "${weapon.id} at chance $chance")
            }
        }

        // Tick by tick in play: walking, holding his fire, and pulling on an empty gun.
        val world = lane().also { it.soldier.gun?.rounds = 7 }
        world.soldier.ammo.take(Calibre.MM556, Calibre.MM556.carry)
        var rounds = 0
        for (tick in 1..200) {
            Rules.BASE.step(world, Input(mx = 0.5, holdFire = tick in 20..40))
            val shots = world.events.filterIsInstance<Event.Shot>()
            assertEquals(shots.map { it.who to it.from }, world.events.filterIsInstance<Event.Noise>().map { it.who to it.at }, "Tick $tick")
            assertTrue(shots.all { it.from == world.soldier.pos }, "From where he stands now")
            rounds += shots.size
        }
        assertEquals(7, rounds)
        assertEquals(0, world.soldier.gun?.rounds)
    }

    @Test
    fun `Fire · the ground stops a round`() {
        val ridge = Scenario(
            "ridge", Size(60.0, 60.0), soldier = Vec2(20.0, 50.0), foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 20.0))),
            zones = listOf(Zone(Shape.Box(0.0, 30.0, 60.0, 10.0), Surface.GROUND, ground = 5.0)),
        ).world(seed = 7)
        // The second time a hut stands in front of the ridge. The round goes through its wall and still ends in the ground.
        for (hut in listOf(false, true)) for (chance in listOf(1.0, 0.0)) {
            if (hut && ridge.cover.isEmpty()) ridge.addCover(CoverKind.HUT_WALL, Shape.Box(0.0, 45.0, 60.0, 0.5))
            ridge.events.clear()
            shootAt(ridge, ridge.soldier, Weapon.DMR, ridge.foes[0], chance)
            val end = ridge.events.filterIsInstance<Event.Impact>().single()
            assertEquals(null, end.material)
            assertEquals(40.0, end.at.y, 1e-9, "At the foot of the ridge")
        }

        // Hills everywhere: men who shoot straight at each other, and a ducked soldier who holds his gun out of cover.
        val rng = Rng(3)
        var stopped = 0
        var blind = 0
        repeat(5_000) { index ->
            fun place() = Vec2(rng.between(2.0, 58.0), rng.between(2.0, 28.0))
            val hills = List(3) { place().let { Zone(Shape.Circle(it.x, it.y, rng.between(1.0, 12.0)), Surface.GROUND, ground = rng.between(-2.0, 4.0)) } }
            val soldier = Soldier(0, Vec2(30.0, 30.0), 100.0).apply { this[Slot.LONG0] = Gun(100, Weapon.DMR) }
            val foe = Foe(5, FoeKind.BANDOOKCHI, place(), 1e9, Routine.Stand)
            val wall = Cover(20, CoverKind.SANDBAG_WALL, Shape.Box(28.0, 29.0, 4.0, 0.4), hp = 0.0)
            val world = World(index.toLong(), Size(60.0, 60.0), soldier, nextId = 200, foes = listOf(foe), cover = listOf(wall), zones = hills)
            for ((shooter, target) in listOf(soldier to foe, foe to soldier)) {
                world.events.clear()
                shootAt(world, shooter, Weapon.DMR, target, chance = 1.0)
                if (world.events.any { it is Event.Impact && it.material == null }) stopped++
            }
            soldier.stance = Stance.CROUCH
            soldier.shelter = Shelter(cover = 20, heading = 0.0, Guard.DUCKED)
            world.events.clear()
            world.controls = Input(blind = true)
            fireWhen(world, 0.0, Double.MAX_VALUE)
            if (world.events.any { it is Event.Shot }) blind++
        }
        assertTrue(stopped > 100 && blind > 100, "$stopped stopped by the ground, $blind fired blind")
    }

    @Test
    fun `Fire · no round of his passes close to a civilian or a prisoner`() {
        val aimed = Input()
        val blind = Input(aad = true, blind = true)
        for ((input, metres) in listOf(aimed to 40.0, blind to 15.0)) {
            var wide = 0
            for (seed in 1L..200L) for (aside in listOf(1.01, 1.2, 1.5, 1.9)) for (behind in listOf(0.0, 1.5)) {
                fun play(protected: Boolean): World = lane(metres, seed).also { world ->
                    world.soldier[Slot.LONG0] = world.newGun(Weapon.AK)
                    if (input == blind) world.addCover(CoverKind.SANDBAG_WALL, Shape.Box(18.0, 299.0, 4.0, 0.4))
                    if (protected) {
                        val left = Vec2(20.0 - aside, 300.0 - metres - behind)
                        if (seed % 2 == 0L) world.civilians += Civilian(90, left) else world.tied += left
                        world.foes += Foe(91, FoeKind.BANDOOKCHI, Vec2(20.0 + aside, 300.0 - metres - behind), 100.0, Routine.Stand).apply { surrendered = true }
                    }
                }
                val world = play(protected = true)
                val open = play(protected = false)
                repeat(25) {
                    Rules.BASE.step(world, input)
                    Rules.BASE.step(open, input)
                    val (end, free) = listOf(world, open).map { each -> each.events.filterIsInstance<Event.Miss>().map { it.at } }
                    for ((at, usual) in end.zip(free)) {
                        wide++
                        for (man in world.civilians.map { it.pos } + world.foes[1].pos + world.tied) assertTrue(distanceToLine(man, world.soldier.pos, at) >= 0.5, "Seed $seed, man at $man, round to $at")
                        val target = world.foes[0].pos
                        assertEquals(headingOf(usual - target), headingOf(at - target), 1e-9, "The same direction as without them")
                    }
                    assertEquals(open.rng.state, world.rng.state, "They take no draw")
                    assertEquals(open.events.count { it is Event.Shot }, world.events.count { it is Event.Shot }, "and stop no shot from here")
                }
            }
            assertTrue(wide > 1000, "Only $wide rounds went wide")
        }
    }

    @Test
    fun `Fire · a prisoner in the line holds his fire`() {
        val aimed = Input()
        val blind = Input(aad = true, blind = true)
        fun World.prisoner(aside: Double) = Foe(6, FoeKind.BANDOOKCHI, Vec2(20.0 + aside, 295.0), 100.0, Routine.Stand).also { it.surrendered = true; foes += it }
        for (input in listOf(aimed, blind)) {
            fun world() = lane().also { if (input == blind) it.addCover(CoverKind.SANDBAG_WALL, Shape.Box(18.0, 299.0, 4.0, 0.4)) }
            val held = world()
            val man = held.prisoner(0.5)
            assertEquals(emptyList(), held.shots(40) { input })
            assertEquals(Holding.PRISONER, held.soldier.holding)
            man.hp = 0.0
            assertEquals(1, held.shots(1) { input }.size, "Nobody waits for a dead man")
            assertEquals(null, held.soldier.holding)
            assertTrue(world().also { it.prisoner(2.0) }.shots(40) { input }.isNotEmpty(), "Two metres aside is far enough")

            val tied = world()
            tied.tied += Vec2(20.5, 295.0)
            assertEquals(emptyList(), tied.shots(40) { input }, "A tied man is no foe any more and still counts")
            assertEquals(Holding.PRISONER, tied.soldier.holding)
        }

        // A man beside the line gives up between two rounds of a burst.
        val burst = lane()
        val beside = burst.prisoner(0.5).also { it.surrendered = false; it.stance = Stance.CROUCH }
        val rounds = burst.shots(11) { Input(tap = 5) }
        assertEquals(listOf(11), rounds)
        beside.surrendered = true
        assertEquals(emptyList(), burst.shots(30))
        assertEquals(5, burst.soldier.aim.target)
    }

    @Test
    fun `Fire · somebody behind his back does not hold his fire`() {
        // The soldier stands at (20, 300) and fires north, so a greater y is behind him.
        val holds = listOf(
            Vec2(20.0, 300.9) to false, Vec2(20.0, 299.1) to true,
            Vec2(20.9, 300.001) to false, Vec2(20.9, 300.0) to true, Vec2(20.9, 299.999) to true, Vec2(20.9, 290.0) to true,
        )
        val people = listOf<(World, Vec2) -> Unit>(
            { world, at -> world.civilians += Civilian(90, at) },
            { world, at -> world.foes += Foe(90, FoeKind.BANDOOKCHI, at, 100.0, Routine.Stand).apply { surrendered = true } },
            { world, at -> world.tied += at },
        )
        for (add in people) for ((at, held) in holds) {
            val world = lane(metres = 20.0)
            add(world, at)
            assertEquals(held, world.shots(20).isEmpty(), "At $at")
            assertEquals(held, world.soldier.holding != null, "At $at")
        }
    }

    @Test
    fun `Fire · a wide round at a near man reaches nobody behind him`() {
        for (metres in listOf(0.0, 0.3, 0.5, 0.7, 1.0, 2.0, 20.0)) for (degrees in 0 until 360 step 15) for (away in listOf(0.6, 0.75, 0.9, 1.3)) {
            val world = lane(metres)
            val soldier = world.soldier.pos
            val at = soldier + forward(degrees * PI / 180) * away
            world.civilians += Civilian(90, at)
            world.controls = Input()
            val gun = world.soldier.gun!!
            repeat(40) {
                world.events.clear()
                gun.cooldown = 0.0
                fireOn(world, gun, world.soldier, world.foes[0], chance = 0.0)
                for (miss in world.events.filterIsInstance<Event.Miss>()) {
                    assertTrue(distanceToLine(at, soldier, miss.at) >= 0.5, "Man at $metres m, civilian $away m away at $degrees degrees, round to ${miss.at}")
                }
            }
        }
    }

    @Test
    fun `Fire · a launcher round is a blast and every other round a bullet`() {
        for (weapon in Weapon.entries.filter { it != Weapon.KHUKRI }) {
            val world = lane()
            shootAt(world, world.soldier, weapon, world.foes[0], chance = 1.0)
            val cause = if (weapon == Weapon.UBGL || weapon == Weapon.ROCKET) Cause.BLAST else Cause.BULLET
            assertEquals(cause, world.events.filterIsInstance<Event.Hit>().single().cause, weapon.id)
        }
    }

    @Test
    fun `Fire · bloom grows while firing and recovers after`() {
        val ak = gun(Weapon.AK, FireMode.AUTO)
        for (shot in 1..10) {
            ak.pull(if (shot == 1) 1 else 3)
            assertEquals(shot * 0.045, ak.bloom, 1e-12, "After $shot shots")
        }
        for (idle in 1..30) {
            ak.pull(1, held = false)
            assertEquals(maxOf(0.0, 0.45 - maxOf(0, idle - 4) * 0.03), ak.bloom, 1e-12, "After $idle idle ticks")
        }
        assertEquals(0.0, ak.bloom)

        ak.pull(58)
        assertEquals(0.6, ak.bloom)
        ak.pull(3, held = false)
        assertEquals(1, ak.pull(1).size)
        ak.pull(4, held = false)
        assertEquals(0.6, ak.bloom, "A shot at the cap starts the wait again")
        ak.pull(1, held = false)
        assertEquals(0.57, ak.bloom, 1e-12)
    }

    @Test
    fun `Fire · a gun on his back steadies as fast as one in his hands`() {
        val held = lane().apply { soldier.gun?.bloom = 0.6 }
        val stowed = lane().apply { soldier.gun?.bloom = 0.6 }
        for (tick in 1..30) {
            Rules.BASE.step(held, Input(holdFire = true))
            Rules.BASE.step(stowed, Input(holdFire = true, swap = Slot.SIDE))
            val expected = maxOf(0.0, 0.6 - maxOf(0, tick - 4) * 1.1 / 30)
            for (world in listOf(held, stowed)) assertEquals(expected, checkNotNull(world.soldier[Slot.LONG0]).bloom, 1e-12, "Tick $tick")
        }
        assertEquals(Slot.SIDE, stowed.soldier.hand)
    }

    /** Ticks of settling until he is ready. The target is set by hand, so nothing but the settling is at work. */
    private fun World.ticksToReady() = (1..99).first { settle(this); soldier.ready }

    @Test
    fun `Fire · every gun he does not hold steadies, also while he holds the khukri`() {
        val world = lane()
        val second = world.newGun(Weapon.AK).also { world.soldier[Slot.LONG1] = it }
        val first = checkNotNull(world.soldier.gun)
        for (hand in listOf(Slot.LONG0, Slot.KHUKRI)) {
            world.soldier.hand = hand
            first.bloom = 0.3
            second.bloom = 0.3
            world.shots(60) { Input(holdFire = true) }
            assertEquals(0.0 to 0.0, first.bloom to second.bloom, "Holding $hand")
        }
    }

    @Test
    fun `Fire · settle delays the first shot`() {
        for ((weapon, ticks) in listOf(
            Weapon.PISTOL to 6, Weapon.SMG to 7, Weapon.SHOTGUN to 8, Weapon.INSAS to 11, Weapon.AK to 12, Weapon.CARBINE to 8,
            Weapon.LMG to 18, Weapon.DMR to 23, Weapon.SNIPER to 48, Weapon.UBGL to 15, Weapon.ROCKET to 27,
        )) {
            val world = lane()
            world.soldier.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            world.soldier[world.soldier.hand] = world.newGun(weapon)
            world.soldier.aim.target = 5
            assertEquals(ticks, world.ticksToReady(), weapon.id)
        }
        assertEquals(11, lane().shots(20).first())
        assertEquals(6, lane().apply { soldier.hand = Slot.SIDE }.shots(20).first())
    }

    @Test
    fun `Fire · looking away or losing his hands starts the settling again`() {
        val world = lane()
        val soldier = world.soldier
        fun settled() = world.apply { soldier.aim.target = 5 }.ticksToReady()
        assertEquals(11, settled())
        settle(world)
        assertTrue(soldier.ready, "He stays ready on the same target")
        val interruptions: Map<String, () -> Unit> = mapOf(
            "another target" to { soldier.aim.target = 6; settle(world) },
            "no target" to { soldier.aim.target = null; settle(world) },
            "a roll" to { soldier.action = Action.Roll(0.0, 1); settle(world); soldier.action = null },
            "a change of stance" to { soldier.change = StanceChange(Stance.CROUCH, 1); settle(world); soldier.change = null },
            "a sprint" to { soldier.gait = Gait.SPRINT; settle(world); soldier.gait = Gait.STILL },
        )
        for ((name, interrupt) in interruptions) {
            interrupt()
            assertFalse(soldier.ready, name)
            assertEquals(11, settled(), "After $name")
        }
        soldier.aim.target = 6
        assertFalse(soldier.ready, "A new target is never ready before its settling")
        repeat(5) { settle(world) }
        assertEquals(11, settled(), "Back to the first target half way through the second")
    }

    @Test
    fun `Fire · modes differ in rounds and bloom`() {
        val (single, burst, auto) = listOf(FireMode.SINGLE, FireMode.BURST, FireMode.AUTO).map { gun(Weapon.AK, it) }
        assertEquals(listOf(0, 12, 24, 36, 48, 60, 72, 84), single.pull(90))
        assertEquals(listOf(0, 3, 6, 18, 21, 24, 36, 39, 42, 54, 57, 60, 72, 75, 78), burst.pull(90))
        assertEquals(List(30) { 3 * it }, auto.pull(90))
        assertEquals(listOf(0.015, 0.0, 0.6), listOf(single, burst, auto).map { it.bloom }.map { Math.round(it * 1e9) / 1e9 })

        // Neither rate fits whole ticks, and yet a minute holds exactly the authored number of rounds.
        for ((weapon, rounds) in listOf(Weapon.LMG to 650, Weapon.SMG to 800)) {
            assertEquals(List(rounds) { it * 1800 / rounds }, gun(weapon, FireMode.AUTO).pull(1800), weapon.id)
        }
        // These are fired by hand.
        for (weapon in listOf(Weapon.UBGL, Weapon.ROCKET)) assertEquals(emptyList(), gun(weapon, FireMode.SINGLE).pull(90), weapon.id)
    }

    @Test
    fun `Fire · letting go shortens no pause`() {
        val ak = gun(Weapon.AK, FireMode.AUTO)
        assertEquals(listOf(0), ak.pull(1))
        ak.pull(1, held = false)
        assertEquals(listOf(1), ak.pull(3), "The next round is due three ticks after the first")

        for (rounds in 1..3) {
            val burst = gun(Weapon.AK, FireMode.BURST)
            assertEquals(rounds, burst.pull(rounds * 3 - 2).size)
            burst.pull(1, held = false)
            assertEquals(listOf(10, 13, 16), burst.pull(20).take(3), "A full pause of 12 ticks after round $rounds, then a full burst")
        }
        val rested = gun(Weapon.AK, FireMode.BURST)
        rested.pull(1)
        rested.pull(60, held = false)
        assertEquals(listOf(0, 3, 6), rested.pull(12), "A long rest owes nothing")
    }

    /** Ways to hold the trigger or the selector: every rhythm up to 24 ticks, then random ones. */
    private fun rhythms() = sequence<(Int) -> Boolean> {
        for (period in 2..24) for (on in 1 until period) for (from in 0 until 3) yield { tick -> (tick + from) % period < on }
        for (seed in 1L..200L) {
            val rng = Rng(seed)
            val flips = BooleanArray(102) { rng.next() < 0.5 }
            yield { tick -> flips[tick] }
        }
    }

    @Test
    fun `Fire · tapping hold fire never beats a steady burst`() {
        fun rounds(controls: (Int) -> Input) = lane().apply { soldier.gun?.rounds = 999 }.shots(101, controls).size
        val steady = rounds { Input() }
        assertEquals(18, steady)
        val most = rhythms().maxOf { held -> rounds { tick -> Input(holdFire = held(tick)) } }
        assertTrue(most <= steady, "Tapping gives $most rounds against $steady")
    }

    @Test
    fun `Fire · no gun fires more rounds at a far man than at a near one`() {
        /** Rounds in ten seconds at a man who stands still, from a settled gun that never runs dry. */
        fun rounds(weapon: Weapon, mode: FireMode, metres: Double): Int {
            val world = lane(metres)
            val soldier = world.soldier
            soldier.hand = if (weapon == Weapon.PISTOL) Slot.SIDE else Slot.LONG0
            soldier[soldier.hand] = world.newGun(weapon, rounds = 9999).also { it.mode = mode }
            world.shots(50) { Input(holdFire = true) }
            assertTrue(soldier.ready || soldier.aim.target == null, "${weapon.id} at $metres m")
            return world.shots(300).size
        }
        for (weapon in Weapon.entries.filter { it.rpm > 0.0 }) for (mode in weapon.modes) {
            val near = rounds(weapon, mode, 1.0)
            assertTrue(near > 0, weapon.id)
            val far = (2..222).associateWith { rounds(weapon, mode, it.toDouble()) }
            assertEquals(0, far.getValue(222), "Past every sight")
            assertTrue(far.values.max() <= near, "${weapon.id} on $mode: $near rounds at 1 m, but by metres $far")
        }
    }

    @Test
    fun `Fire · the mode changes only to a listed one`() {
        val world = lane()
        fun ask(mode: FireMode?) = Rules.BASE.step(world, Input(holdFire = true, mode = mode))
        fun mode() = world.soldier.gun?.mode
        for (asked in listOf(FireMode.AUTO, null, FireMode.BURST)) {
            ask(asked)
            assertEquals(FireMode.BURST, mode(), "INSAS asked for $asked")
        }
        world.soldier[Slot.LONG0] = world.newGun(Weapon.AK)
        for ((asked, given) in listOf(
            FireMode.AUTO to FireMode.AUTO, null to FireMode.AUTO, FireMode.SINGLE to FireMode.SINGLE, FireMode.BURST to FireMode.BURST,
        )) {
            ask(asked)
            assertEquals(given, mode(), "AK asked for $asked")
        }
        world.soldier.hand = Slot.KHUKRI
        ask(FireMode.SINGLE)
        assertEquals(null, mode())
    }

    @Test
    fun `Fire · switching the mode never beats a steady burst`() {
        fun rounds(weapon: Weapon, controls: (Int) -> Input) = lane().apply {
            soldier[Slot.LONG0] = newGun(weapon).also { it.rounds = 999 }
        }.shots(101, controls).size
        for (weapon in listOf(Weapon.INSAS, Weapon.AK)) {
            val steady = rounds(weapon) { Input() }
            val most = rhythms().maxOf { first ->
                rounds(weapon) { tick -> Input(mode = if (first(tick)) FireMode.SINGLE else FireMode.BURST) }
            }
            assertTrue(most <= steady, "Switching a ${weapon.id} gives $most rounds against $steady")
        }
        // Bloom, not the trigger, limits how many rounds he fires on auto, so here each gap counts.
        for (other in listOf(FireMode.SINGLE, FireMode.BURST)) {
            val gaps = rhythms().flatMap { first ->
                val ak = lane().apply { soldier[Slot.LONG0] = newGun(Weapon.AK) }
                ak.shots(101) { tick -> Input(mode = if (first(tick)) other else FireMode.AUTO) }.zipWithNext { a, b -> b - a }
            }
            assertEquals(3, gaps.min(), "Fewest ticks between rounds, switching between auto and $other")
        }
    }

    @Test
    fun `Fire · a change of mode alone survives a replay`() {
        val scenario = Scenario("lane", Size(60.0, 120.0), Vec2(20.0, 100.0), foes = listOf(ScenarioFoe(5, FoeKind.BHAARI, Vec2(20.0, 90.0))))
        val world = scenario.world(seed = 7)
        val log = InputLog("lane", seed = 7)
        repeat(60) { tick ->
            val input = Input(mode = if (tick == 13) FireMode.SINGLE else null)
            log.record(world, input)
            Rules.BASE.step(world, input)
        }
        assertEquals(listOf(13L, 14L), log.entries.map { it.first })
        val again = log.play(scenario, Rules.BASE)
        assertEquals(FireMode.SINGLE, again.soldier.gun?.mode)
        assertEquals(world.fingerprint(), again.fingerprint())
        val without = InputLog("lane", 7, end = log.end).play(scenario, Rules.BASE)
        assertTrue(checkNotNull(without.soldier.gun).rounds < checkNotNull(world.soldier.gun).rounds, "Single uses fewer rounds than burst")
    }

    @Test
    fun `Fire · a round that a foe fires carries his gun and the place it left from`() {
        // Two men with the same model run past each other and fire at him in every tick that their guns allow.
        val scenario = Scenario(
            "cross", Size(60.0, 60.0), soldier = Vec2(30.0, 50.0),
            foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(20.0, 20.0)), ScenarioFoe(6, FoeKind.BANDOOKCHI, Vec2(40.0, 25.0))),
        )
        val world = scenario.world(seed = 7).also { it.soldier.hp = 1e6 }
        val guns = world.foes.associate { it.id to world.newGun(Weapon.AK) }
        val places = mutableMapOf<Long, Vec2>()
        val rules = Rules.BASE.with(Stage.AI) {
            for (foe in it.foes) {
                foe.pos += Vec2(if (foe.id == 5L) 0.1 else -0.1, 0.0)
                places[foe.id] = foe.pos
                val gun = guns.getValue(foe.id)
                trigger(gun, held = true) {
                    shootAt(it, foe, gun.weapon, it.soldier, chance = 0.7, gun)
                    true
                }
            }
        }
        val hits = mutableListOf<Event.Hit>()
        fun play() {
            rules.step(world, Input(holdFire = true, mx = 0.4))
            for (hit in world.events.filterIsInstance<Event.Hit>()) {
                assertEquals(listOf(0L, places[hit.who], guns[hit.who]?.serial), listOf(hit.target, hit.from, hit.gun), "Tick ${world.tick}")
                assertEquals(Weapon.AK to Cause.BULLET, hit.weapon to hit.cause)
                hits += hit
            }
        }
        repeat(100) { play() }
        for (id in listOf(5L, 6L)) assertTrue(hits.count { it.who == id } > 10, "Foe $id")

        world.soldier.hp = 1.0
        while (world.status == Status.PLAYING) play().also { assertTrue(world.tick < 200) }
        val last = hits.last()
        val death = checkNotNull(world.death)
        assertEquals(listOf(last.who, places[last.who], guns[last.who]?.serial), listOf(death.who, death.from, death.gun), "His death knows them too")
    }
}
