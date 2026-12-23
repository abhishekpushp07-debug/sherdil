package app.sherdil.rules

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The light at a man's own place decides how far the sight on a gun reaches him. */
class DarkTest {
    private val soldier = Vec2(30.0, 300.0)

    private fun north(metres: Double) = soldier - Vec2(0.0, metres)

    private fun world(
        metres: Double, weather: Weather = Weather.NIGHT, lamp: Vec2? = null, weapon: Weapon = Weapon.INSAS,
        cover: List<ScenarioCover> = emptyList(),
    ) = Scenario(
        "dark", Size(160.0, 310.0), soldier, foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, north(metres))),
        weather = weather, lamps = listOfNotNull(lamp), cover = cover,
    ).world(seed = 7, Options(autoReload = false)).also {
        it.foes[0].hp = 1e9
        it.soldier[Slot.LONG0] = it.newGun(weapon, rounds = 1000)
    }

    /** How many rounds he fires in this time, and why he holds his fire at the end of it. */
    private fun World.play(ticks: Int = 80, input: Input = Input()): Pair<Int, Holding?> {
        val shots = (1..ticks).sumOf {
            Rules.BASE.step(this, input)
            events.count { it is Event.Shot }
        }
        return shots to soldier.holding
    }

    private fun assertFires(world: World, about: String, input: Input = Input()) {
        val (shots, why) = world.play(input = input)
        assertTrue(shots > 0, "He stays silent $about: $why")
        assertEquals(null, why, about)
    }

    private fun assertDark(world: World, about: String, input: Input = Input()) =
        assertEquals(0 to Holding.TOO_DARK, world.play(input = input), about)

    @Test
    fun `Dark · his gun reaches as far as the light where the man stands`() {
        val limits = listOf(
            Triple(Weather.NIGHT, Weapon.INSAS, 40.0), Triple(Weather.DUSK, Weapon.INSAS, 64.0), Triple(Weather.FOG, Weapon.INSAS, 48.0),
            Triple(Weather.BLIZZARD, Weapon.INSAS, 32.0), Triple(Weather.STORM, Weapon.INSAS, 32.0),
            Triple(Weather.NIGHT, Weapon.DMR, 70.0), Triple(Weather.NIGHT, Weapon.SNIPER, 110.0),
        )
        for ((weather, weapon, limit) in limits) {
            assertFires(world(limit - 1, weather, weapon = weapon), "$weather, ${weapon.id} at ${limit - 1} m")
            assertFires(world(limit, weather, weapon = weapon), "$weather, ${weapon.id} at $limit m")
            val far = world(limit + 1, weather, weapon = weapon)
            assertDark(far, "$weather, ${weapon.id} at ${limit + 1} m")
            assertEquals(listOf(5L) to null, far.visible.toList() to far.soldier.aim.target, "He sees him and does not pick him")
        }
        assertFires(world(79.0, Weather.CLEAR), "by day")
        assertEquals(0 to null, world(81.0, Weather.CLEAR).play(), "Past his sight by day it is not the dark")
        assertEquals(0 to null, world(81.0).play(), "nor at night")
    }

    @Test
    fun `Dark · a lamp counts beside the man and not beside the soldier`() {
        assertFires(world(79.0, lamp = north(75.0)), "at a man beside a lamp")
        assertDark(world(41.0, lamp = soldier), "from beside a lamp")
        assertDark(world(49.0, Weather.FOG, lamp = north(49.0)), "in fog, where a lamp does not help")
    }

    @Test
    fun `Dark · a flare lets him shoot until it burns out`() {
        val world = world(60.0)
        assertDark(world, "at first")
        world.addLight(north(60.0), radius = 20.0, ticks = 60)
        assertTrue(world.play(ticks = 60).first > 0, "Under the flare")
        world.play(ticks = 1)
        assertDark(world, "when the flare is out")
        world.addLight(north(60.0), radius = 20.0, ticks = 200)
        assertFires(world, "under a new flare")
        world.lights.clear()
        assertDark(world, "in the dark again")
        world.foes[0].pos = north(39.0)
        assertFires(world, "at a man who came near")
    }

    @Test
    fun `Dark · he leaves a man who falls into the dark although his gun has not settled`() {
        val world = world(60.0).apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(10.0, 300.0), 1e9, Routine.Stand) }
        world.addLight(north(60.0), radius = 20.0, ticks = 3)
        world.foes[0].aiming = true
        world.play(ticks = 1)
        assertEquals(5, world.soldier.aim.target)
        world.play(ticks = 3)
        assertTrue(world.soldier.aim.settle > 0)
        assertEquals(6, world.soldier.aim.target)
    }

    @Test
    fun `Dark · a tapped man in the dark is watched and not shot`() {
        val world = world(41.0).apply { foes += Foe(6, FoeKind.BANDOOKCHI, Vec2(10.0, 300.0), 1e9, Routine.Stand) }
        assertDark(world, "tapped", Input(tap = 5))
        assertEquals(5, world.soldier.aim.target)
        assertEquals(0.0, world.soldier.heading, 1e-12)
        world.foes[0].pos = north(39.0)
        assertFires(world, "at the tapped man who came near")
    }

    @Test
    fun `Dark · he gives the reason only when the dark alone keeps him silent`() {
        val near = world(60.0).apply { foes += Foe(6, FoeKind.BANDOOKCHI, north(20.0) + Vec2(8.0, 0.0), 1e9, Routine.Stand) }
        repeat(80) {
            near.play(ticks = 1)
            assertEquals(null, near.soldier.holding, "He has another man to shoot, tick $it")
        }

        fun silent(input: Input = Input(), change: (World) -> Unit = {}) = world(41.0).also(change).play(input = input)
        assertEquals(0 to Holding.CIVILIAN, silent { it.civilians += Civilian(90, north(20.0)) })
        assertEquals(0 to Holding.PRISONER, silent { it.tied += north(20.0) })
        assertEquals(0 to null, silent { it.foes[0].surrendered = true }, "A prisoner")
        assertEquals(0 to null, silent { it.foes[0].hp = 0.0 }, "A dead man")
        assertEquals(0 to null, silent(Input(holdFire = true)), "His own order")
        assertEquals(0 to null, silent(Input(mx = 1.0, sprint = true)), "A sprint")
        assertEquals(0 to null, silent { it.soldier.gun!!.rounds = 0 }, "An empty gun")
        assertEquals(0 to null, silent { it.addCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 280.0, 20.0, 1.0)) }, "A man out of sight")
        val unseen = world(180.0, weapon = Weapon.SNIPER)
        assertEquals(0 to null, unseen.play(), "A man too far for his eyes, so nothing gives him away")
        assertEquals(emptyList(), unseen.visible.toList())
        assertEquals(0 to null, world(50.0, weapon = Weapon.SHOTGUN).play(), "A man he would not hit by day either")
    }

    @Test
    fun `Dark · blind fire waits for the light too`() {
        val wall = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 299.0, 4.0, 0.4)))
        val blind = Input(aad = true, blind = true)
        fun ducked(metres: Double, lamp: Vec2? = null) = world(metres, lamp = lamp, weapon = Weapon.SNIPER, cover = wall)
        assertFires(ducked(100.0), "blind at 100 m", blind)
        assertDark(ducked(120.0), "blind at 120 m", blind)
        assertFires(ducked(120.0, lamp = north(120.0)), "blind at a man beside a lamp", blind)
        assertEquals(0 to null, ducked(120.0).play(input = Input(aad = true)), "Down without blind fire he does not try")
        val flank = ducked(20.0).also { it.foes[0].pos = Vec2(145.0, 300.0) }
        assertEquals(0 to null, flank.play(input = Input(aad = true)), "nor at a man on his flank")
    }

    @Test
    fun `Dark · a man in the line comes before the dark, whoever stands first`() {
        fun beside(id: Long, metres: Double) = Foe(id, FoeKind.BANDOOKCHI, north(metres) + Vec2(12.0, 0.0), 1e9, Routine.Stand)
        fun why(turned: Boolean, change: (World) -> Unit): Holding? {
            val world = world(41.0).also { it.foes += beside(6, 41.0) }.also(change)
            if (turned) world.foes.reverse()
            return world.play().second
        }
        for (turned in listOf(false, true)) {
            assertEquals(Holding.TOO_DARK, why(turned) {})
            assertEquals(Holding.CIVILIAN, why(turned) { it.civilians += Civilian(90, north(20.0)) })
            assertEquals(Holding.PRISONER, why(turned) { it.tied += north(20.0) })
            val both: (World) -> Unit = {
                it.tied += north(20.0)
                it.civilians += Civilian(90, soldier + (beside(6, 41.0).pos - soldier) * 0.5)
            }
            assertEquals(Holding.CIVILIAN, why(turned, both), "Between the two the civilian comes first")
        }
    }

    @Test
    fun `Dark · while his gun settles somebody in the line to his target still comes before a dark man`() {
        for ((weapon, far) in listOf(Weapon.INSAS to 51.0, Weapon.SNIPER to 160.0)) {
            fun first(change: (World) -> Unit): Pair<Int, Holding?> {
                val world = world(20.0, weapon = weapon)
                world.foes += Foe(6, FoeKind.BANDOOKCHI, soldier + Vec2(far, 0.0), 1e9, Routine.Stand)
                return world.also(change).play(ticks = 1)
            }
            assertEquals(0 to null, first {}, "${weapon.id}, nobody in the line")
            assertEquals(0 to Holding.CIVILIAN, first { it.civilians += Civilian(90, north(10.0)) }, weapon.id)
            assertEquals(0 to Holding.PRISONER, first { it.tied += north(10.0) }, weapon.id)
            assertEquals(0 to Holding.CIVILIAN, first {
                it.tied += north(10.0)
                it.civilians += Civilian(90, soldier + Vec2(10.0, 0.0))
            }, "${weapon.id}, the civilian is before the dark man")
            // At a man who lies down he would not fire the .338 anyway.
            if (weapon == Weapon.SNIPER) assertEquals(0 to Holding.TOO_DARK, first {
                it.civilians += Civilian(90, north(10.0))
                it.foes[0].stance = Stance.PRONE
            })
        }
    }

    @Test
    fun `Dark · he leaves a man who drops out of sight although his gun has not settled`() {
        val world = world(100.0, weapon = Weapon.SNIPER)
        world.foes += Foe(6, FoeKind.BANDOOKCHI, north(40.0) + Vec2(20.0, 0.0), 1e9, Routine.Stand)
        world.soldier.stance = Stance.CROUCH
        world.foes[0].aiming = true
        world.play(ticks = 1)
        assertEquals(5, world.soldier.aim.target)
        world.foes[0].stance = Stance.PRONE
        world.play(ticks = 1)
        assertEquals(listOf(6L) to 6L, world.visible.toList() to world.soldier.aim.target)
    }

    @Test
    fun `Dark · while he loads the dark is not what keeps him silent`() {
        val wall = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 299.0, 4.0, 0.4)))
        val world = world(41.0, cover = wall)
        val blind = Input(aad = true, blind = true)
        world.soldier.gun!!.rounds = 1
        world.soldier.ammo.add(Weapon.INSAS.calibre!!, 10)
        assertDark(world, "before", blind)
        world.play(ticks = 1, input = blind.copy(reload = true))
        assertTrue(world.soldier.action is Action.Reload)
        assertEquals(Guard.DUCKED, world.soldier.guard)
        assertEquals(0 to null, world.play(ticks = 5, input = blind))
    }

    @Test
    fun `Dark · the test player walks until the light lets him shoot`() {
        for (weather in Weather.entries) for (weapon in listOf(Weapon.INSAS, Weapon.LMG, Weapon.DMR)) {
            val world = world(78.0, weather, weapon = weapon)
            world.foes[0].hp = 100.0
            repeat(60 * TICKS_PER_SECOND) { if (world.foes[0].hp > 0.0) Rules.BASE.step(world, fighter(world)) }
            assertEquals(0.0, world.foes[0].hp, "$weather, ${weapon.id}")
        }
    }

    @Test
    fun `Dark · a quiet gun that would not reach him by day either does not blame the dark`() {
        fun why(quiet: Boolean) = world(33.0, Weather.STORM, weapon = Weapon.SMG).also {
            if (quiet) it.soldier.gun!!.attachments += SUPPRESSOR
        }.play()
        assertEquals(0 to Holding.TOO_DARK, why(quiet = false))
        assertEquals(0 to null, why(quiet = true))
    }

    private val sandbags = listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(28.0, 299.0, 4.0, 0.4)))
    private val blindly = Input(aad = true, blind = true)

    @Test
    fun `Dark · only a man he would shoot in the light takes the reason away`() {
        val farther = north(77.0) + Vec2(12.0, 0.0)
        fun two(weather: Weather, lamp: Vec2? = null) = world(45.0, weather, lamp, Weapon.CARBINE).also {
            it.foes += Foe(6, FoeKind.BANDOOKCHI, farther, 1e9, Routine.Stand)
        }
        assertFires(two(Weather.CLEAR), "by day at the near man")
        val lamp = two(Weather.NIGHT, lamp = farther)
        assertDark(lamp, "with a lit man too far for a good shot")
        assertEquals(6, lamp.soldier.aim.target)
        assertEquals(0 to null, lamp.play(input = Input(tap = 6)), "Of a tapped man alone it is not the dark")
    }

    @Test
    fun `Dark · blind fire gives its reason whoever is tapped`() {
        fun two(weather: Weather) = world(50.0, weather, cover = sandbags).also {
            it.foes += Foe(6, FoeKind.BANDOOKCHI, north(85.0) - Vec2(2.0, 0.0), 1e9, Routine.Stand)
        }
        assertFires(two(Weather.CLEAR), "by day at the man it picks itself", blindly.copy(tap = 6))
        val night = two(Weather.NIGHT)
        assertDark(night, "at night", blindly.copy(tap = 6))
        assertEquals(6, night.soldier.aim.target)
    }

    @Test
    fun `Dark · what spoils his shot by day too is not the dark`() {
        fun after(metres: Double, cover: List<ScenarioCover> = emptyList(), input: Input = Input(), next: Input = input, change: (World) -> Unit = {}): Holding? {
            val world = world(metres, cover = cover)
            assertDark(world, "at first", input)
            change(world)
            return world.play(ticks = 1, input = next).second
        }
        assertEquals(null, after(50.0) { it.soldier.gun!!.bloom = 0.5 }, "The kick of the gun")
        assertEquals(null, after(50.0) { it.soldier.hp = 0.0 }, "His own death")
        assertEquals(null, after(70.0, sandbags, blindly, next = blindly.copy(mx = 0.5)), "His walk along the cover")
    }

    @Test
    fun `Dark · beside a high wall blind fire counts from where he leans out`() {
        val wall = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(30.3, 299.0, 4.0, 0.4)))
        val way = Math.toRadians(35.0)
        fun place(metres: Double, aside: Double = 0.0) = soldier + forward(way) * metres + forward(way + PI / 2) * aside
        fun ducked(metres: Double) = world(metres, cover = wall).also { it.foes[0].pos = place(metres) }
        assertEquals(0, ducked(39.93).play(ticks = 25, input = blindly).first, "The gun is farther from him than the body")
        val near = (-14..14).filter { step ->
            ducked(50.0).also { it.civilians += Civilian(90, place(6.0, aside = step * 0.1)) }.play(ticks = 25, input = blindly).second == Holding.CIVILIAN
        }
        assertEquals((-14..4).toList(), near, "Who stands in the line of the gun")
    }
}
