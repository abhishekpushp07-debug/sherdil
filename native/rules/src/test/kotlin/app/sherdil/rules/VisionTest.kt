package app.sherdil.rules

import app.sherdil.rules.scenarios.SCENARIOS
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val DEGREE = PI / 180

class VisionTest {
    /** A bandookchi in the middle of an empty map looks east. */
    private val watcher = ScenarioFoe(5, FoeKind.BANDOOKCHI, Vec2(250.0, 250.0))
    private val open = Scenario("open", Size(600.0, 600.0), Vec2(270.0, 250.0), foes = listOf(watcher))
    private fun east(metres: Double) = watcher.pos + Vec2(metres, 0.0)

    @Test
    fun `Vision · three metres up gives fifteen percent`() {
        val from = Vec2(12.0, 11.0)
        val to = Vec2(22.0, 20.0)
        fun factor(shooter: Double, target: Double) = heightFactor(
            World(
                seed = 7, Size(60.0, 60.0), Soldier(0, from, 100.0), nextId = 1,
                zones = listOf(
                    Zone(Shape.Box(10.0, 10.0, 2.0, 2.0), Surface.GROUND, shooter),
                    Zone(Shape.Circle(20.0, 20.0, 2.0), Surface.GROUND, target),
                ),
            ),
            Soldier(0, from, 100.0), Soldier(1, to, 100.0),
        )
        // 4.1 less 1.1 falls a hair short of 3 in binary, yet the map says three metres.
        for ((shooter, target) in listOf(5.0 to 2.0, 5.25 to 2.0, 4.1 to 1.1, 1.0 to -2.0)) {
            assertEquals(1.15, factor(shooter, target), "$shooter over $target")
        }
        for ((shooter, target) in listOf(2.9999 to 0.0, 2.0 to 7.0, 4.0 to 4.0)) assertEquals(1.0, factor(shooter, target), "$shooter over $target")
    }

    @Test
    fun `Vision · a world carries weather and lamps`() {
        val lamps = mutableListOf(Vec2(20.0, 30.0))
        val zones = mutableListOf(Zone(Shape.Circle(20.0, 30.0, 2.0), Surface.SNOW, 5.0))
        val world = open.copy(weather = Weather.FOG, lamps = lamps, zones = zones).world(seed = 7)
        // The map may be edited afterwards without touching a run that is under way.
        lamps += Vec2(1.0, 1.0)
        zones.clear()
        for (each in listOf(world, world.copy())) {
            assertEquals(Weather.FOG, each.weather)
            assertEquals(listOf(Vec2(20.0, 30.0)), each.lamps)
            assertEquals(1, each.zones.size)
            assertEquals(5.0, each.terrain.height(Vec2(20.0, 30.0)))
        }
        // A mountain given to the world travels with its copies.
        val mountain = object : Terrain {
            override fun height(at: Vec2) = 9.0
            override fun surface(at: Vec2) = Surface.SNOW
        }
        val high = World(seed = 7, Size(50.0, 50.0), Soldier(0, Vec2(1.0, 1.0), 100.0), nextId = 1, terrain = mountain)
        assertEquals(9.0, high.copy().terrain.height(Vec2(5.0, 5.0)))
        val plain = open.world(seed = 7)
        assertEquals(Weather.CLEAR, plain.weather)
        assertEquals(emptyList(), plain.lamps)
    }

    @Test
    fun `Vision · every foe kind has its eyes`() {
        val authored = Design.table("enemies").asJsonArray.map { it.asJsonObject }
            .associate { it.need("id").asString to (it.number("vision") to it.number("cone")) }
        assertEquals(12, authored.size)
        assertEquals(authored, FoeKind.entries.associate { it.id to (it.sight to it.cone) })

        for (kind in FoeKind.entries) {
            val world = open.copy(foes = listOf(watcher.copy(kind = kind))).world(seed = 7)
            fun seen(metres: Double, degrees: Double): Boolean {
                world.soldier.pos = watcher.pos + forward(degrees * DEGREE) * metres
                return canSee(world, world.foes[0], world.soldier)
            }
            val (sight, cone) = authored.getValue(kind.id)
            assertEquals(true to false, seen(sight - 0.01, 0.0) to seen(sight + 0.01, 0.0), "Range of $kind")
            for (side in listOf(-1, 1)) {
                assertEquals(true to false, seen(5.0, side * (cone / 2 - 0.1)) to seen(5.0, side * (cone / 2 + 0.1)), "Cone of $kind")
            }
        }

        // The soldier sees all round him, so he sees a man straight behind as far off as any other.
        val world = open.copy(soldier = Vec2(250.0, 10.0), foes = listOf(watcher.copy(pos = Vec2(250.0, 350.0)))).world(seed = 7)
        val foe = world.foes[0]
        assertEquals(0.0, world.soldier.heading)
        assertTrue(canSee(world, world.soldier, foe))
        foe.pos = Vec2(250.0, 350.01)
        assertEquals(false, canSee(world, world.soldier, foe))
    }

    @Test
    fun `Vision · weather sets the range`() {
        val authored = Design.table("weather").asJsonArray.map { it.asJsonObject }.associate { it.need("id").asString to it.number("vision") }
        assertEquals(authored, Weather.entries.associate { it.name.lowercase() to it.sight })

        val ranges = mapOf(
            Weather.CLEAR to listOf(45.0, 35.0, 340.0), Weather.DUSK to listOf(36.0, 28.0, 272.0), Weather.NIGHT to listOf(22.5, 17.5, 170.0),
            Weather.FOG to listOf(27.0, 21.0, 204.0), Weather.BLIZZARD to listOf(18.0, 14.0, 136.0), Weather.STORM to listOf(18.0, 14.0, 136.0),
        )
        assertEquals(Weather.entries.toSet(), ranges.keys)
        for ((weather, wanted) in ranges) {
            val world = open.copy(weather = weather, foes = listOf(watcher, watcher.copy(id = 6, kind = FoeKind.PEHREDAR))).world(seed = 7)
            val foe = world.foes[0]
            assertEquals(wanted, listOf(foe, world.foes[1], world.soldier).map { visionRange(world, it, east(0.0)) }, "$weather")
            foe.heading = PI / 2
            for ((past, seen) in listOf(-0.01 to true, 0.01 to false)) {
                world.soldier.pos = east(wanted[0] + past)
                assertEquals(seen, canSee(world, foe, world.soldier), "$weather, $past past the range")
            }
        }
    }

    @Test
    fun `Vision · lamplight beats the night`() {
        assertTrue("within 10 m of a lamp or fire: full" in Design.table("senses").asJsonObject.need("light").asString)
        // One lamp stands beside the watcher, which helps nobody he looks at.
        val lamps = listOf(watcher.pos, Vec2(300.0, 300.0), Vec2(6.1, 20.0))
        fun range(weather: Weather, at: Vec2): Double {
            val world = open.copy(weather = weather, lamps = lamps).world(seed = 7)
            return visionRange(world, world.foes[0], at)
        }
        for ((weather, dark) in listOf(Weather.NIGHT to 22.5, Weather.DUSK to 36.0)) {
            // Ten metres is the edge: along a diagonal, and where 16.1 less 6.1 rounds to a hair more.
            for (at in listOf(Vec2(300.0, 300.0), Vec2(306.0, 308.0), Vec2(16.1, 20.0))) assertEquals(45.0, range(weather, at), "$weather at $at")
            for (at in listOf(Vec2(306.0, 308.01), Vec2(16.11, 20.0), east(20.0))) assertEquals(dark, range(weather, at), "$weather at $at")
        }
        // Light does not cut through fog or snow, and a clear day needs none.
        for ((weather, range) in listOf(Weather.FOG to 27.0, Weather.STORM to 18.0, Weather.BLIZZARD to 18.0, Weather.CLEAR to 45.0)) {
            assertEquals(range, range(weather, Vec2(300.0, 300.0)), "$weather")
        }
    }

    @Test
    fun `Vision · light falls on whoever is looked at`() {
        /** Two men face each other with a lamp beside one of them. Whether the first sees the second, then the reverse. */
        fun pair(weather: Weather, lampAtFirst: Boolean): Pair<Boolean, Boolean> {
            val second = watcher.copy(id = 6, pos = east(30.0))
            val world = open.copy(weather = weather, lamps = listOf(if (lampAtFirst) watcher.pos else second.pos), foes = listOf(watcher, second)).world(seed = 7)
            val (a, b) = world.foes
            a.heading = PI / 2
            b.heading = -PI / 2
            return canSee(world, a, b) to canSee(world, b, a)
        }
        // At night they see 22 metres. The lamp lets only the man in the dark see the other.
        assertEquals(false to true, pair(Weather.NIGHT, lampAtFirst = true))
        assertEquals(true to false, pair(Weather.NIGHT, lampAtFirst = false))
        for (lamp in listOf(true, false)) {
            assertEquals(true to true, pair(Weather.DUSK, lamp), "Dusk still shows a man at 30 metres")
            assertEquals(false to false, pair(Weather.FOG, lamp), "A lamp does not help in fog")
        }

        // The soldier sees 170 metres at night, or 340 to where a lamp burns. A sniper sees 110 or 220.
        fun duel(metres: Double, lampAtSoldier: Boolean): Pair<Boolean, Boolean> {
            val lamp = if (lampAtSoldier) east(metres) else watcher.pos
            val sniper = watcher.copy(kind = FoeKind.NISHANCHI)
            val world = open.copy(weather = Weather.NIGHT, lamps = listOf(lamp), soldier = east(metres), foes = listOf(sniper)).world(seed = 7)
            val foe = world.foes[0].also { it.heading = PI / 2 }
            return canSee(world, world.soldier, foe) to canSee(world, foe, world.soldier)
        }
        assertEquals(true to false, duel(200.0, lampAtSoldier = false))
        assertEquals(false to true, duel(200.0, lampAtSoldier = true))
        assertEquals(true to false, duel(340.0, lampAtSoldier = false))
        assertEquals(false to false, duel(341.0, lampAtSoldier = false))
    }

    @Test
    fun `Vision · cone, range, stance and cover all count`() {
        fun world(weather: Weather = Weather.CLEAR, lamp: Vec2? = null, cover: CoverKind? = null, ground: Double = 0.0) = open.copy(
            weather = weather, lamps = listOfNotNull(lamp),
            cover = listOfNotNull(cover?.let { ScenarioCover(it, Shape.Box(278.0, 248.0, 1.0, 4.0)) }),
            zones = listOf(Zone(Shape.Circle(250.0, 250.0, 1.0), Surface.GRASS, ground)),
        ).world(seed = 7).also { it.foes[0].heading = PI / 2 }
        /** Whether the foe sees the soldier, then whether the soldier sees the foe. */
        fun World.seen(at: Vec2, stance: Stance = Stance.STAND): Pair<Boolean, Boolean> {
            soldier.pos = at
            soldier.stance = stance
            return canSee(this, foes[0], soldier) to canSee(this, soldier, foes[0])
        }

        assertEquals(false to true, world().seen(east(-20.0)), "Behind him")
        // The turn across due south is short, not a whole circle.
        for (side in listOf(-1, 1)) {
            val turned = world().also { it.foes[0].heading = side * (PI - 0.02) }
            assertEquals(true to true, turned.seen(watcher.pos + Vec2(side * -0.5, 20.0)))
        }
        for ((stance, range) in listOf(Stance.STAND to 45.0, Stance.CROUCH to 33.75, Stance.PRONE to 22.5)) {
            assertEquals(true to true, world().seen(east(range), stance))
            assertEquals(false to true, world().seen(east(range + 0.01), stance))
        }
        assertEquals(true, world().also { it.foes[0].heading = 0.0 }.seen(watcher.pos).first, "A man on the same spot is not missed")
        // Darkness and a low stance both shorten the range.
        assertEquals(listOf(true, false), listOf(16.8, 17.0).map { world(Weather.NIGHT).seen(east(it), Stance.CROUCH).first })
        // The stance of whoever is looked at counts. The soldier's own changes nothing for him.
        val low = world().also { it.foes[0].stance = Stance.PRONE }
        assertEquals(true, low.seen(east(170.0)).second)
        assertEquals(false, low.seen(east(170.01)).second)

        val soldierAt = east(30.0)
        assertEquals(false to true, world(Weather.NIGHT).seen(soldierAt, Stance.CROUCH))
        assertEquals(false to true, world(Weather.NIGHT, lamp = watcher.pos).seen(soldierAt, Stance.CROUCH))
        val lit = world(Weather.NIGHT, lamp = soldierAt)
        assertEquals(true to true, lit.seen(soldierAt, Stance.CROUCH))
        assertEquals(false to true, lit.seen(soldierAt, Stance.PRONE), "Light does not make up for lying down")
        lit.foes[0].heading = -PI / 2
        assertEquals(false to true, lit.seen(soldierAt, Stance.CROUCH), "Light does not widen the cone")

        // The soldier too sees what is lit, not what lies near his own lamp.
        assertEquals(true, world(Weather.NIGHT, lamp = watcher.pos).seen(east(200.0)).second)
        assertEquals(false, world(Weather.NIGHT, lamp = east(200.0)).seen(east(200.0)).second)

        assertEquals(false to true, world(cover = CoverKind.STONE_WALL_LOW).seen(soldierAt, Stance.CROUCH))
        assertEquals(false to false, world(cover = CoverKind.STONE_WALL_LOW).seen(soldierAt, Stance.PRONE), "Lying down behind a low wall hides them both")
        assertEquals(true to true, world(cover = CoverKind.STONE_WALL_LOW).seen(soldierAt))
        assertEquals(true to true, world(cover = CoverKind.STONE_WALL_LOW, ground = 3.0).seen(soldierAt, Stance.CROUCH))
        assertEquals(false to false, world(cover = CoverKind.BRICK_WALL).seen(soldierAt))
    }

    @Test
    fun `Vision · the visible list follows cover`() {
        fun foe(id: Long, x: Double, y: Double) = ScenarioFoe(id, FoeKind.BANDOOKCHI, Vec2(x, y))
        val world = Scenario(
            "yard", Size(400.0, 120.0), Vec2(10.0, 20.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 18.0, 1.0, 4.0))),
            foes = listOf(foe(40, 30.0, 30.0), foe(7, 15.0, 20.0), foe(12, 20.0, 30.0), foe(3, 380.0, 20.0)),
        ).world(seed = 7)
        val hold = Input(holdFire = true)
        val moving = checkNotNull(world.foe(40))
        fun step(): List<Long> {
            Rules.BASE.step(world, hold)
            return world.visible.toList()
        }
        assertEquals(listOf(7L, 12L, 40L), step())
        moving.pos = Vec2(30.0, 20.0)
        world.visible += 999
        assertEquals(listOf(7L, 12L), step(), "He stepped behind the wall")
        moving.pos = Vec2(30.0, 30.0)
        assertEquals(listOf(7L, 12L, 40L), step())
        moving.surrendered = true
        assertEquals(listOf(7L, 12L, 40L), step(), "He gave up, but he is still in view")

        // A man who falls leaves the list at once. His body is back on it a tick later, but nobody aims at it.
        checkNotNull(world.foe(7)).hp = 1.0
        world.foes.removeAll { it.id != 7L }
        while (world.foes[0].hp > 0.0) {
            check(world.tick < 300) { "The soldier never hit him" }
            Rules.BASE.step(world, Input())
        }
        assertEquals(emptyList(), world.visible)
        assertEquals(listOf(7L), step())
        assertEquals(null, world.soldier.aim.target)
    }

    @Test
    fun `Vision · the visible list knows the step the soldier has just taken`() {
        val world = Scenario(
            "corner", Size(60.0, 60.0), Vec2(10.0, 28.0),
            cover = listOf(ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 18.0, 1.0, 4.0))),
            foes = listOf(ScenarioFoe(7, FoeKind.BANDOOKCHI, Vec2(30.0, 20.0)), ScenarioFoe(8, FoeKind.BANDOOKCHI, Vec2(12.0, 40.0))),
        ).world(seed = 7)
        val foe = checkNotNull(world.foe(7))
        var changes = 0
        var before = canSee(world, world.soldier, foe)
        // He runs north past both ends of the wall. Everyone else stands still, so only his own step can change the list.
        while (world.soldier.pos.y > 14.0) {
            check(world.tick < 300) { "He got no farther than ${world.soldier.pos}" }
            Rules.BASE.step(world, Input(my = -1.0, holdFire = true))
            val sees = canSee(world, world.soldier, foe)
            assertEquals(sees, 7L in world.visible, "Tick ${world.tick} at ${world.soldier.pos}")
            if (sees != before) changes++
            before = sees
        }
        assertEquals(2, changes, "He loses sight of the man once and finds him again")
    }

    @Test
    fun `Vision · the sight ground hides two of four foes`() {
        val ground = SCENARIOS.getValue("sight")()
        assertEquals("sight", ground.id)
        assertEquals(emptyList(), ground.problems())
        assertEquals(setOf(CoverHeight.LOW, CoverHeight.HIGH, CoverHeight.WALL), ground.cover.map { it.kind?.height }.toSet())
        fun seen(change: (World) -> Unit = {}): List<Long> {
            val world = ground.world(seed = 7)
            change(world)
            Rules.BASE.step(world, Input(holdFire = true))
            return world.visible
        }
        assertEquals(4, ground.foes.size)
        assertEquals(listOf(6L, 7L), seen())
        assertEquals(listOf(4L, 6L, 7L), seen { it.removeCover(1) }, "The boulder hides one")
        assertEquals(listOf(5L, 6L, 7L), seen { it.removeCover(2) }, "The wall hides the other")
        assertEquals(listOf(6L, 7L), seen { it.removeCover(3) }, "The low rock hides neither")

        // The rock hides a fifth man only while he crouches close behind it.
        for ((stance, extra) in listOf(Stance.CROUCH to 0, Stance.STAND to 1)) {
            val count = seen { world -> checkNotNull(world.foe(world.addFoe(FoeKind.BANDOOKCHI, Vec2(26.0, 33.0)))).stance = stance }.size
            assertEquals(2 + extra, count, "$stance")
        }
    }
}
