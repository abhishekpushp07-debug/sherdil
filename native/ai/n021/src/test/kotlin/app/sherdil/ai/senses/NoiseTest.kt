package app.sherdil.ai.senses

import app.sherdil.rules.Calibre
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gait
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Slot
import app.sherdil.rules.Stack
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.Weather
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.fingerprint
import app.sherdil.rules.shootAt
import app.sherdil.rules.stepRadius
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class NoiseTest {
    /** The noise line of the design page. */
    private val design = repoText("docs/v2/SENSES.md").lines().single { it.startsWith("- **noise:**") }

    private fun numbers(pattern: String) =
        checkNotNull(Regex(pattern).find(design)) { "The design no longer says: $pattern" }.groupValues.drop(1).map { it.toDouble() }

    @Test
    fun `Noise · footsteps scale with stance and surface`() {
        val (crouch, walk, run, sprint, prone) = numbers("""crouch-walk ([\d.]+) m, walk (\d+), run (\d+), sprint (\d+), prone (\d+)""")
        val (snow, wood, grass) = numbers("""snow x([\d.]+), wood floor x([\d.]+), grass x([\d.]+)""")
        val upright = mapOf(Gait.STILL to 0.0, Gait.WALK to walk, Gait.RUN to run, Gait.SPRINT to sprint)
        val louder = mapOf(Surface.GROUND to 1.0, Surface.SNOW to snow, Surface.WOOD to wood, Surface.GRASS to grass)
        for (stance in Stance.entries) for (gait in Gait.entries) for (surface in Surface.entries) {
            val metres = when {
                gait == Gait.STILL -> 0.0
                stance == Stance.CROUCH -> crouch
                stance == Stance.PRONE -> prone
                else -> upright.getValue(gait)
            }
            assertEquals(metres * louder.getValue(surface), stepRadius(stance, gait, surface), 1e-12, "$stance $gait $surface")
        }
        assertEquals(3.75, stepRadius(Stance.CROUCH, Gait.WALK, Surface.WOOD), 1e-12)
    }

    @Test
    fun `Noise · real footsteps carry exactly that far`() {
        val sticks = mapOf(Gait.WALK to Input(mx = 0.4), Gait.RUN to Input(mx = 0.8), Gait.SPRINT to Input(mx = 1.0, sprint = true))
        for (stance in Stance.entries) for ((gait, stick) in sticks) for (surface in Surface.entries) {
            val world = duel(30.0, surface = surface).also { it.soldier.stance = stance }
            while (world.events.none { it is Event.Step }) Rules.BASE.step(world, stick)
            // Nobody can run while he is low, whatever the stick asks.
            val real = if (stance == Stance.STAND) gait else Gait.WALK
            val step = world.events.filterIsInstance<Event.Step>().single()
            assertEquals(Event.Step(world.soldier.id, world.soldier.pos, surface, stepRadius(stance, real, surface)), step)
        }
        val still = duel(30.0)
        Rules.BASE.play(still, 60)
        assertEquals(emptyList(), still.events.filterIsInstance<Event.Step>())
    }

    @Test
    fun `Noise · every other action has a radius`() {
        val (quiet, kicked, least, most, glass, blast) =
            numbers("""door opened quietly (\d+), kicked (\d+); container (\d+) to (\d+); glass (\d+); blast (\d+)""")
        assertEquals(
            // The design page has no number for the last five. Four come from the S011 cards, and healing is as quiet as a reload.
            mapOf(
                Sound.BLAST to blast, Sound.QUIET_DOOR to quiet, Sound.KICKED_DOOR to kicked, Sound.GLASS to glass,
                Sound.STONE to 12.0, Sound.RELOAD to 5.0, Sound.ROLL to 14.0, Sound.PICKUP to 8.0,
                Sound.HEAL to 5.0,
            ),
            Sound.entries.associateWith { it.radius },
        )
        assertEquals(listOf(least, least, 11.0, most, most), listOf(0.0, 8.0, 11.0, 15.0, 40.0).map(::containerRadius))
    }

    /** Every noise of these steps with the tick that made it. */
    private fun noises(world: World, ticks: Int, input: Input = Input()): List<Pair<Long, Event.Noise>> = buildList {
        repeat(ticks) {
            GAME.step(world, input)
            world.events.filterIsInstance<Event.Noise>().mapTo(this) { world.tick to it }
        }
    }

    @Test
    fun `Noise · a reload is heard once, where it began`() {
        val world = duel(30.0)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS, rounds = 5)
        world.soldier.ammo.add(Calibre.MM556, 60)
        val reload = Input(mx = 0.4, reload = true, holdFire = true)
        val (first) = noises(world, 1, reload)
        assertEquals(1L to Event.Noise(world.soldier.id, world.soldier.pos, 5.0), first)
        assertEquals(emptyList(), noises(world, 90, reload))
        // It finished: 20 in the magazine and the one that stayed in the chamber.
        assertEquals(21, world.soldier.gun?.rounds)
    }

    @Test
    fun `Noise · a roll is heard once, a step from where it began`() {
        for ((kind, light) in listOf(FoeKind.BANDOOKCHI to Weather.CLEAR, FoeKind.PEHREDAR to Weather.NIGHT, FoeKind.BHAARI to Weather.FOG)) {
            val world = duel(12.0, kind, weather = light).also { it.foes[0].heading = 0.0 }
            val east = Input(mx = 1.0, roll = true)
            assertEquals(emptyList(), noises(world, 1))

            // He has moved a little before anyone listens. The foe hears that place and no later one.
            val heard = noises(world, 1, east)
            val at = world.soldier.pos
            assertEquals(3.5 / 15, distance(SOLDIER_AT, at), 1e-9)
            assertEquals(listOf(2L to Event.Noise(0, at, 14.0)), heard)
            assertEquals(at, world.sense.heard?.at, "$kind")

            // A copy in the middle of a roll knows that this one was already heard, and so does the fingerprint.
            assertEquals(emptyList(), noises(world.copy(), 5, east))
            val fresh = world.copy()
            fresh.parts.remove("n021")
            assertNotEquals(world.fingerprint(), fresh.also { Senses.of(it) }.fingerprint())

            // Holding the button through the roll and the rest makes no more noise. A new press after it does.
            val rest = Input(roll = true)
            assertEquals(emptyList(), noises(world, 15 + 9 - 1, rest))
            assertEquals(null, world.soldier.action)
            assertEquals(emptyList(), noises(world, 5, rest) + noises(world, 1))
            val second = noises(world, 1, rest)
            assertEquals(listOf(32L to Event.Noise(0, world.soldier.pos, 14.0)), second)
            // Pressing again and again is heard only when the rest is over, so on the first press after 24 ticks.
            val presses = (1..26).flatMap { noises(world, 1, Input(roll = it % 2 == 0)) }
            assertEquals(listOf(56L), presses.map { it.first })
        }

        // Without stamina he does not roll, so there is nothing to hear.
        val tired = duel(12.0, FoeKind.DHAAVA).also { it.soldier.stamina = 0.0 }
        assertEquals(emptyList(), noises(tired, 1, Input(roll = true)))
        assertEquals(null, tired.soldier.action)
    }

    private fun noise(at: Vec2, radius: Double, who: Long = 0) = Event.Noise(who, at, radius)

    /** One tick in which only these things are heard. */
    private fun World.hears(vararg sounds: Event) =
        Rules.EMPTY.with(Stage.NOISE) { it.events += sounds }.with(Stage.END, ::hear).step(this, Input())

    @Test
    fun `Noise · a sound on a roof is heard over the wall below, and so is any sound by a man up there`() {
        val wall = Cover(9, CoverKind.HUT_WALL, Shape.Box(40.0, 247.0, 20.0, 0.3), hp = 100.0)
        fun exact(floor: Double, ear: Double): Boolean {
            val world = duel(20.0, cover = listOf(wall))
            world.foes[0].raised = ear
            world.hears(Event.Noise(0, SOLDIER_AT, 80.0, raised = floor))
            return checkNotNull(world.sense.heard).blur == 0.0
        }
        assertEquals(listOf(false, true, true), listOf(exact(0.0, ear = 0.0), exact(4.0, ear = 0.0), exact(0.0, ear = 40.0)))
    }

    @Test
    fun `Noise · a shot is heard from where the round starts, and steps from the ground`() {
        val low = CoverKind.SANDBAG_WALL
        val high = CoverKind.STONE_WALL_HIGH
        /** Whether he knows the exact place after a round, or a step, from right behind this wall. */
        fun exact(kind: CoverKind, stance: Stance = Stance.STAND, floor: Double = 0.0, sound: World.() -> Unit = {
            Rules.EMPTY.with(Stage.FIRE) { shootAt(it, it.soldier, Weapon.INSAS, it.foes[0], chance = 0.0) }.with(Stage.END, ::hear).step(this, Input())
        }): Boolean {
            val world = duel(30.0, cover = listOf(Cover(50, kind, Shape.Box(40.0, SOLDIER_AT.y - 1.2, 20.0, 0.8), kind.hp)))
            world.soldier.stance = stance
            world.soldier.raised = floor
            world.sound()
            return checkNotNull(world.sense.heard).blur == 0.0
        }
        fun World.steps() = hears(Event.Step(0, SOLDIER_AT, Surface.GROUND, 40.0))
        assertEquals(listOf(true, false), listOf(exact(low), exact(high)), "A shot by a man on his feet")
        assertFalse(exact(low, Stance.PRONE), "A shot by a man who lies behind it")
        // A hut wall is 3 m high. The floor counts once, so his gun is at 2.6 m on the first one and at 3.6 m on the second.
        assertEquals(listOf(false, true), listOf(1.0, 2.0).map { exact(CoverKind.HUT_WALL, floor = it) }, "A shot from a raised floor")
        assertFalse(exact(low) { steps() }, "Steps behind sandbags")

        // Down behind sandbags he holds the gun out over them. The gun is heard, and his head stays down.
        val world = duel(20.0, cover = listOf(Cover(50, low, Shape.Box(40.0, SOLDIER_AT.y - 1.2, 20.0, 0.8), low.hp)))
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier.hand = Slot.LONG0
        world.foes[0].hp = 1e6
        val rules = Rules.BASE.with(Stage.END, ::hear)
        val shot = (1..90).firstOrNull {
            rules.step(world, Input(aad = true, blind = true))
            world.events.any { it is Event.Shot }
        }
        assertNotNull(shot, "He never fired")
        assertEquals(Guard.DUCKED, world.soldier.shelter?.guard)
        assertEquals(0.0, world.sense.heard?.blur)
    }

    @Test
    fun `Noise · heard memory keeps the noise spot`() {
        val spot = Vec2(10.0, 10.0)
        fun listener(metres: Double, change: Foe.(Sense) -> Unit = {}) =
            duel(30.0).also { it.foes[0].pos = Vec2(10.0, 10.0 + metres); it.foes[0].change(it.sense) }

        for ((metres, reaches) in listOf(70.0 to true, 80.0 to true, 80.1 to false, 90.0 to false)) {
            val world = listener(metres)
            world.hears(noise(spot, 80.0))
            assertEquals(if (reaches) Heard(spot, 0, 80.0, 0.0) else null, world.sense.heard, "$metres m")
        }

        // The memory stays where the noise was while the soldier walks away. A footstep is remembered in the same way.
        val world = listener(5.0)
        world.hears(Event.Step(0, spot, Surface.GROUND, 6.0))
        Rules.BASE.play(world, 30, Input(mx = 1.0))
        assertEquals(Heard(spot, 0, 6.0, 0.0), world.sense.heard)

        // Foes do not turn on each other's noise, not even on that of a man who has just died.
        val friends = listener(5.0)
        val friend = friends.addFoe(FoeKind.PEHREDAR, Vec2(12.0, 10.0))
        friends.hears(noise(spot, 80.0, who = friend), noise(spot, 80.0, who = 3))
        friends.hears(Event.Step(friend, spot, Surface.GROUND, 14.0))
        friends.foes[1].hp = 0.0
        friends.hears(noise(spot, 80.0, who = friend))
        assertEquals(null, friends.sense.heard)
        // A noise that belongs to nobody here, such as a falling stone, still counts.
        friends.hears(noise(spot, 80.0, who = 77))
        assertEquals(spot, friends.sense.heard?.at)

        for (change in listOf<Foe.(Sense) -> Unit>({ hp = 0.0 }, { surrendered = true })) {
            val gone = listener(5.0, change)
            gone.hears(noise(spot, 80.0))
            assertEquals(null, gone.sense.heard)
        }
        for ((metres, reaches) in listOf(40.0 to true, 40.1 to false)) {
            val asleep = listener(metres) { it.asleep = true }
            asleep.hears(noise(spot, 80.0))
            assertEquals(if (reaches) 80.0 else null, asleep.sense.heard?.radius, "Asleep at $metres m")
        }
    }

    @Test
    fun `Noise · he follows what is loudest at his ear`() {
        // The foe stands at (50, 220). Loudness at the ear is the radius divided by the metres, and never by less than 1.
        fun step(metres: Double, radius: Double) = Event.Step(0, Vec2(50.0, 220.0 + metres), Surface.GROUND, radius)
        fun shot(metres: Double, radius: Double) = noise(Vec2(50.0, 220.0 - metres), radius)
        class Case(val winner: Event, val loser: Event, val aware: Double, val kind: FoeKind, val asleep: Boolean = false)
        val cases = listOf(
            // The louder sound is farther away.
            Case(shot(40.0, 150.0), step(2.0, 2.5), 70.0, FoeKind.BANDOOKCHI),
            Case(step(6.0, 20.0), step(2.0, 2.5), 35.0, FoeKind.MACHINEGUN),
            // Running feet close by drown a distant shot, which still alarms him.
            Case(step(2.0, 14.0), shot(20.0, 80.0), 70.0, FoeKind.PEHREDAR),
            // Nothing gets louder than at one metre.
            Case(step(0.2, 3.0), step(1.0, 2.5), 35.0, FoeKind.RADIOWALA),
            // A sleeper misses the feet, so he follows the shot.
            Case(shot(20.0, 80.0), step(8.0, 14.0), 70.0, FoeKind.SARDAR, asleep = true),
        )
        for (case in cases) for (order in listOf(arrayOf(case.winner, case.loser), arrayOf(case.loser, case.winner))) {
            val world = duel(30.0, case.kind).also { it.sense.asleep = case.asleep }
            world.hears(*order)
            val place = when (val sound = case.winner) { is Event.Step -> sound.at; else -> (sound as Event.Noise).at }
            assertEquals(place, world.sense.heard?.at, "${case.kind} of ${order.toList()}")
            assertEquals(case.aware, world.sense.aware)
            assertTrue(world.events.filterIsInstance<Noticed>().all { it.at == place })
        }

        // The first of two equal sounds wins. A later tick replaces what he remembers, even with a quieter sound.
        val world = duel(30.0)
        world.hears(step(1.0, 3.0), step(0.5, 3.0))
        assertEquals(Vec2(50.0, 221.0), world.sense.heard?.at)
        world.hears()
        assertEquals(0L, world.sense.heard?.tick)
        world.hears(step(2.0, 2.5))
        assertEquals(Heard(Vec2(50.0, 222.0), 2, 2.5, 0.0), world.sense.heard)
    }

    @Test
    fun `Noise · hearing raises awareness to the right floor`() {
        val place = Vec2(50.0, 218.0)
        fun after(aware: Double, sound: Event, kind: FoeKind = FoeKind.BANDOOKCHI) = duel(30.0, kind).also {
            it.sense.aware = aware
            it.sense.unseenTicks = 40
            it.hears(sound)
        }
        fun levels(world: World) = world.events.filterIsInstance<Noticed>()
        fun noticed(vararg level: Notice) = level.map { Noticed(3, it, place) }

        val step = after(0.0, Event.Step(0, place, Surface.GROUND, 14.0), FoeKind.PEHREDAR)
        assertEquals(35.0, step.sense.aware)
        assertEquals(noticed(Notice.SUSPICIOUS), levels(step))
        for (sound in listOf(noise(place, Weapon.PISTOL.noise), noise(place, Sound.BLAST.radius))) {
            val shot = after(0.0, sound, FoeKind.NISHANCHI)
            assertEquals(70.0, shot.sense.aware)
            assertEquals(noticed(Notice.SUSPICIOUS, Notice.ALERT), levels(shot))
        }
        assertEquals(35.0, after(0.0, noise(place, 39.9)).sense.aware)
        assertEquals(70.0, after(0.0, noise(place, 40.0)).sense.aware)
        // A sleeper hears less far, but a shot is still a shot to him.
        val sleeper = duel(30.0).also { it.sense.asleep = true }
        sleeper.hears(noise(place, 45.0))
        assertEquals(70.0, sleeper.sense.aware)

        // It never makes him less sure or fully sure, and it always starts the wait again.
        for (aware in listOf(70.0, 90.0, 99.9)) {
            val world = after(aware, noise(place, 150.0))
            assertEquals(aware, world.sense.aware)
            assertEquals(0, world.sense.unseenTicks)
            assertEquals(emptyList(), levels(world))
        }
    }

    @Test
    fun `Noise · a real shot is heard the same tick`() {
        val world = duel(20.0, FoeKind.BHAARI)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier.hand = Slot.LONG0
        // This one looks away and stands 70 m from the shooter. A rifle carries 80 m.
        val bystander = checkNotNull(world.foe(world.addFoe(FoeKind.PEHREDAR, Vec2(50.0, 180.0))))
        val sense = Senses.of(world)[bystander]
        while (world.events.none { it is Event.Shot }) {
            assertEquals(null, sense.heard)
            assertTrue(world.tick < 90, "He never fired")
            GAME.step(world, Input())
        }
        assertEquals(Heard(SOLDIER_AT, world.tick - 1, 80.0, 0.0), sense.heard)
        assertEquals(70.0, sense.aware)
        assertEquals(null, sense.lastSeen)
    }

    @Test
    fun `Noise · a real footstep and a reload are heard the same tick`() {
        fun behind(metres: Double) = duel(metres).also { it.foes[0].heading = 0.0 }
        val running = behind(10.0)
        while (running.events.none { it is Event.Step }) GAME.step(running, Input(mx = 0.8))
        assertEquals(Heard(running.soldier.pos, running.tick - 1, 14.0, 0.0), running.sense.heard)

        val reloading = behind(4.0)
        reloading.soldier[Slot.LONG0] = reloading.newGun(Weapon.INSAS, rounds = 5)
        reloading.soldier.ammo.add(Calibre.MM556, 60)
        GAME.step(reloading, Input(reload = true, holdFire = true))
        assertEquals(Heard(SOLDIER_AT, 0, 5.0, 0.0), reloading.sense.heard)
    }

    @Test
    fun `Noise · nobody listens once the run is over`() {
        val world = duel(30.0)
        world.soldier.hp = 0.0
        Rules.BASE.with(Stage.NOISE) { it.events += noise(SOLDIER_AT, 80.0) }.withSenses().step(world, Input())
        assertEquals(Status.LOST, world.status)
        assertEquals(null, world.sense.heard)
    }

    @Test
    fun `Noise · a pickup is heard once, where he stands`() {
        val pickup = Event.Noise(0, SOLDIER_AT, 8.0)
        val quiet = Input(holdFire = true)
        for ((name, gun) in listOf("bandage" to null, "ak" to Weapon.AK)) {
            val world = duel(30.0, FoeKind.DHAAVA, weather = Weather.NIGHT)
            val thing = world.addItem(name, Vec2(50.0, 251.0), gun = gun?.let { world.newGun(it) })
            assertEquals(emptyList(), noises(world, 5, quiet))
            assertEquals(listOf(6L to pickup), noises(world, 10, quiet.copy(take = thing)), name)
        }

        // Walking over two kinds of rounds takes both in one tick, and that is one noise. What does not fit makes none.
        val world = duel(30.0)
        world.soldier[Slot.LONG0] = world.newGun(Weapon.INSAS)
        world.soldier[Slot.SIDE] = world.newGun(Weapon.PISTOL)
        for (rounds in listOf("ammo_9mm_ball", "ammo_5.56_ball")) world.addItem(rounds, SOLDIER_AT, count = 10)
        assertEquals(listOf(1L to pickup), noises(world, 10, quiet))
        assertEquals(10, world.soldier.ammo[Calibre.MM556])
        world.soldier.ammo.add(Calibre.MM556, Calibre.MM556.carry)
        val more = world.addItem("ammo_5.56_ball", SOLDIER_AT, count = 10)
        assertEquals(emptyList(), noises(world, 10, quiet.copy(take = more)))
    }

    @Test
    fun `Noise · healing is heard once each time he begins it, and never when it ends or is refused`() {
        val heal = Input(heal = true, holdFire = true)
        val begins = Event.Noise(0, SOLDIER_AT, 5.0)
        for ((metres, reaches) in listOf(4.9 to true, 5.1 to false)) {
            val world = duel(metres).also { it.foes[0].heading = 0.0 }
            GAME.step(world, heal)
            assertTrue(world.events.any { it is Event.HealRefused }, "He has nothing to heal")
            assertEquals(null, world.sense.heard)
            GAME.step(world, Input(holdFire = true))

            world.soldier.hp = 20.0
            world.soldier.bag += Stack("bandage", 2)
            GAME.step(world, heal)
            assertEquals(if (reaches) Heard(SOLDIER_AT, world.tick - 1, 5.0, 0.0) else null, world.sense.heard, "$metres m")
        }

        val world = duel(30.0)
        world.soldier.hp = 20.0
        world.soldier.bag += Stack("bandage", 2)
        // He holds the button, and a bandage takes 4 s. Then he begins the second one and breaks it off with a sprint.
        assertEquals(listOf(1L to begins), noises(world, 130, heal))
        assertEquals(35.0, world.soldier.hp, 1e-6)
        noises(world, 1, Input(holdFire = true))
        assertEquals(listOf(132L to begins), noises(world, 20, heal))
        val sprint = Input(my = -1.0, sprint = true, holdFire = true)
        GAME.step(world, sprint)
        assertTrue(world.events.any { it is Event.HealEnded && !it.done }, "The sprint did not break it off")
        assertFalse(world.events.any { it is Event.Noise && it.radius == 5.0 })
    }

    @Test
    fun `Noise · a whisper behind a stone wall has no exact place`() {
        // Half the diagonal of a square of 6 m.
        val blur = 3 * sqrt(2.0)
        /** The foe stands at (50, 220) and the noise comes from the south of a wall. */
        fun behind(kind: CoverKind, wallAt: Double, sound: Event, foe: FoeKind = FoeKind.BANDOOKCHI, light: Weather = Weather.CLEAR) =
            duel(30.0, foe, listOf(Cover(50, kind, Shape.Box(40.0, wallAt, 20.0, 0.4), kind.hp)), light).also { it.hears(sound) }
        fun whisper(at: Vec2) = Event.Step(0, at, Surface.GROUND, 2.5)

        for ((kind, light) in listOf(FoeKind.BANDOOKCHI to Weather.CLEAR, FoeKind.NISHANCHI to Weather.NIGHT, FoeKind.BHAARI to Weather.FOG)) {
            val at = Vec2(50.0, 222.0)
            val world = behind(CoverKind.STONE_WALL_HIGH, 221.0, whisper(at), kind, light)
            val heard = checkNotNull(world.sense.heard)
            assertEquals(Heard(Vec2(51.0, 225.0), 0, 2.5, blur), heard)
            assertTrue(distance(at, heard.at) <= heard.blur)
            // He is suspicious of that rough place, and he has nothing to aim at.
            assertEquals(listOf<Event>(Noticed(3, Notice.SUSPICIOUS, heard.at)), world.events.filterIsInstance<Noticed>())
            assertEquals(heard.at, world.sense.clue)
            assertEquals(null, world.sense.lastSeen)
            assertFalse(world.sense.seesNow)
            // Another whisper from the same square sounds just the same to him.
            assertEquals(heard, behind(CoverKind.STONE_WALL_HIGH, 221.0, whisper(Vec2(49.0, 222.2)), kind, light).sense.heard)
        }

        // Without a wall he knows the exact place. A shot behind a wall is as unclear as a whisper.
        val far = Vec2(50.0, 230.0)
        assertEquals(Heard(far, 0, 80.0, 0.0), duel(30.0).also { it.hears(noise(far, 80.0)) }.sense.heard)
        assertEquals(blur, behind(CoverKind.HUT_WALL, 225.0, noise(far, 80.0)).sense.heard?.blur)
        // Footsteps are near the ground and his ears are not, so a low wall muffles only what is close behind it.
        assertEquals(blur, behind(CoverKind.STONE_WALL_LOW, 229.0, noise(far, 14.0)).sense.heard?.blur)
        assertEquals(0.0, behind(CoverKind.STONE_WALL_LOW, 221.0, noise(far, 14.0)).sense.heard?.blur)

        // From a roof he listens over the low wall that muffles the same steps for a man on the ground.
        for ((raised, expected) in listOf(0.0 to blur, 3.0 to 0.0)) {
            val world = duel(30.0, cover = listOf(Cover(50, CoverKind.STONE_WALL_LOW, Shape.Box(40.0, 226.0, 20.0, 0.4), 0.0)))
            world.foes[0].raised = raised
            world.hears(noise(far, 14.0))
            assertEquals(expected, world.sense.heard?.blur, "$raised m up")
        }

        // The last square of a map can reach past its edge, but no foe is sent there.
        val wall = Cover(50, CoverKind.HUT_WALL, Shape.Box(78.0, 290.0, 20.0, 0.4), CoverKind.HUT_WALL.hp)
        val edge = duel(30.0, cover = listOf(wall), size = Size(98.0, 296.0))
        edge.hears(noise(Vec2(97.5, 295.5), 150.0))
        assertEquals(Heard(Vec2(98.0, 296.0), 0, 150.0, blur), edge.sense.heard)
    }

    @Test
    fun `Noise · a shot hides what is far quieter at that ear`() {
        // The foe stands at (50, 220) and his friend, number 100, beside him.
        fun step(metres: Double, radius: Double, who: Long = 0) = Event.Step(who, Vec2(50.0, 220.0 + metres), Surface.GROUND, radius)
        fun shot(metres: Double, radius: Double, who: Long = 100) = noise(Vec2(50.0, 220.0 - metres), radius, who)
        fun listen(kind: FoeKind, light: Weather, vararg sounds: Event) = duel(30.0, kind, weather = light).also {
            assertEquals(100L, it.addFoe(FoeKind.DHAAVA, Vec2(48.0, 220.0)))
            it.hears(*sounds)
        }
        fun World.knows(what: Vec2?, aware: Double) {
            assertEquals(what, sense.heard?.at)
            assertEquals(aware, sense.aware)
            assertEquals(if (what == null) emptyList() else listOf(what), events.filterIsInstance<Noticed>().filter { it.foe == 3L }.map { it.at }.distinct())
        }

        for ((kind, light) in listOf(FoeKind.PEHREDAR to Weather.CLEAR, FoeKind.NISHANCHI to Weather.NIGHT, FoeKind.BHAARI to Weather.BLIZZARD)) {
            // His friend fires beside him, so running feet are lost. Which came first does not matter.
            listen(kind, light, step(2.0, 14.0), shot(2.0, 80.0)).knows(null, 0.0)
            listen(kind, light, shot(2.0, 80.0), step(2.0, 14.0)).knows(null, 0.0)
            // Exactly 3 times quieter is lost, 6 against 2, and a little louder is not.
            listen(kind, light, shot(10.0, 60.0), step(5.0, 10.0)).knows(null, 0.0)
            listen(kind, light, shot(10.0, 60.0), step(5.0, 10.1)).knows(Vec2(50.0, 225.0), 35.0)
            // A far blast hides nothing near him.
            listen(kind, light, shot(140.0, 150.0), step(2.0, 2.5)).knows(Vec2(50.0, 222.0), 35.0)
            // The soldier's own shot hides feet too, and then the shot is the clue.
            listen(kind, light, step(2.0, 2.5), shot(20.0, 80.0, who = 0)).knows(Vec2(50.0, 200.0), 70.0)
            // A shot is never hidden, however loud his friend is. The feet of the man who fired it still are.
            listen(kind, light, shot(1.0, 80.0), shot(40.0, 80.0, who = 0)).knows(Vec2(50.0, 180.0), 70.0)
            listen(kind, light, step(2.0, 14.0), shot(1.0, 80.0), shot(40.0, 80.0, who = 0)).knows(Vec2(50.0, 180.0), 70.0)
            listen(kind, light, shot(1.0, 80.0), shot(39.0, 40.0, who = 0)).knows(Vec2(50.0, 181.0), 70.0)
            listen(kind, light, shot(1.0, 80.0), shot(39.0, 39.9, who = 0)).knows(null, 0.0)
            // Only a shot or a blast is loud enough for this. The feet of a friend and a door are not.
            listen(kind, light, step(1.0, 39.0, who = 100), step(2.0, 2.5)).knows(Vec2(50.0, 222.0), 35.0)
            listen(kind, light, shot(1.0, 39.0), step(2.0, 2.5)).knows(Vec2(50.0, 222.0), 35.0)
            listen(kind, light, shot(1.0, 40.0), step(2.0, 2.5)).knows(null, 0.0)
        }

        // It works for one tick and for one ear.
        val world = duel(30.0)
        world.addFoe(FoeKind.SARDAR, Vec2(50.0, 240.0))
        val feet = Event.Step(0, Vec2(50.0, 238.0), Surface.GROUND, 20.0)
        world.hears(noise(Vec2(50.0, 218.0), 80.0, who = 3), feet)
        world.knows(null, 0.0)
        assertEquals(feet.at, Senses.of(world)[100].heard?.at)
        world.hears(feet)
        world.knows(feet.at, 35.0)
    }
}

private operator fun <T> List<T>.component6() = this[5]
