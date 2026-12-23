package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val FLARE = 20 * TICKS_PER_SECOND

/** A man on a roof, 3 m above ground that the map knows nothing about. */
class RaisedTest {
    private val hut = listOf(
        Shape.Box(81.0, 93.0, 6.0, 0.3), Shape.Box(81.0, 98.7, 6.0, 0.3), Shape.Box(81.0, 93.0, 0.3, 6.0), Shape.Box(86.7, 93.0, 0.3, 6.0),
    ).mapIndexed { index, wall -> ScenarioCover(CoverKind.HUT_WALL, wall, 10L + index) }

    /** The soldier is in the middle of the hut, and a foe south of it faces him. */
    private fun yard(foe: Vec2 = Vec2(84.0, 110.0), cover: List<ScenarioCover> = hut, ground: Double = 0.0) = Scenario(
        "yard", Size(160.0, 160.0), Vec2(84.0, 96.0), cover, foes = listOf(ScenarioFoe(5, FoeKind.BANDOOKCHI, foe)),
        zones = listOf(Zone(Shape.Box(0.0, 0.0, 160.0, 160.0), Surface.GROUND, ground)),
    ).world(seed = 7)

    private fun World.look() = canSee(this, soldier, foes[0]) to canSee(this, foes[0], soldier)

    @Test
    fun `Raised · on the roof he and a man outside see each other, and in the room below neither does`() {
        for (ground in listOf(0.0, 4.0)) {
            val world = yard(ground = ground)
            assertEquals(false to false, world.look(), "from the room")
            world.soldier.raised = 3.0
            assertEquals(true to true, world.look(), "from the roof")
            assertTrue(targetFactor(world, world.soldier, world.foes[0]) > 0.0)
            assertTrue(targetFactor(world, world.foes[0], world.soldier) > 0.0)
            assertEquals(false to false, world.copy().also { it.soldier.raised = 0.0 }.look())
        }
    }

    @Test
    fun `Raised · the roof under him hides a man close to the wall`() {
        val world = yard(foe = Vec2(84.0, 99.5)).also { it.soldier.raised = 3.0 }
        assertEquals(false to false, world.look())
    }

    @Test
    fun `Raised · a roof gives high ground like a hill of the same height`() {
        val behind = Vec2(84.0, 102.0)
        val low = listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(80.0, 100.5, 8.0, 0.3), 20))
        for ((roof, high) in listOf(3.0 to true, 2.9 to false)) {
            val world = yard(behind, low).also { it.soldier.raised = roof }
            val foe = world.foes[0].also { it.stance = Stance.PRONE }
            assertEquals(if (high) 1.15 else 1.0, heightFactor(world, world.soldier, foe))
            assertEquals(1.0, heightFactor(world, foe, world.soldier))
            assertEquals(high, canSee(world, world.soldier, foe), "A man lying behind a low wall, from $roof m")
            assertEquals(high, !bulletPath(world, world.soldier, foe, penetration = 1).blocked)
            foe.raised = 1.0
            assertEquals(1.0, heightFactor(world, world.soldier, foe), "The foe stands on a floor too")
        }
    }

    @Test
    fun `Raised · a round from the roof goes over the wall and a round from the room meets it`() {
        val world = yard()
        fun shot() = bulletPath(world, world.soldier, world.foes[0], penetration = 0)
        assertEquals(listOf(11L), shot().crossed.map { it.id })
        assertNotNull(shot().stoppedAt)
        world.soldier.raised = 3.0
        assertEquals(emptyList(), shot().crossed)
        assertNull(shot().stoppedAt)
        val back = bulletPath(world, world.foes[0], world.soldier, penetration = 0)
        assertFalse(back.blocked)
        shootAt(world, world.soldier, Weapon.INSAS, world.foes[0], chance = 1.0)
        assertTrue(world.events.any { it is Event.Hit }, "${world.events}")
        assertEquals(CoverKind.HUT_WALL.hp, world.cover[1].hp)
    }

    @Test
    fun `Raised · a wide round from a roof or at one flies over the wall as well`() {
        for (outward in listOf(true, false)) for ((roof, meetsWall) in listOf(0.0 to true, 3.0 to false)) {
            val world = yard().also { it.soldier.raised = roof }
            val (shooter, target) = if (outward) world.soldier to world.foes[0] else world.foes[0] to world.soldier
            repeat(20) {
                world.events.clear()
                world.cover.forEach { it.hp = it.kind.hp }
                shootAt(world, shooter, Weapon.INSAS, target, chance = 0.0)
                val impact = world.events.filterIsInstance<Event.Impact>().single()
                assertEquals(if (meetsWall) CoverMaterial.THINWALL else null, impact.material, "from $roof m, outward $outward, $impact")
            }
        }
    }

    @Test
    fun `Raised · a wide round knows high ground too`() {
        val world = yard(Vec2(84.0, 102.0), listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(80.0, 100.5, 8.0, 0.3), 20)))
        val foe = world.foes[0].also { it.stance = Stance.PRONE }
        for ((roof, open) in listOf(3.0 to true, 2.9 to false)) {
            world.soldier.raised = roof
            assertEquals(open, !bulletPath(world, world.soldier, foe, penetration = 0, end = foe.pos + Vec2(0.2, 0.0)).blocked)
        }
    }

    @Test
    fun `Raised · steps and shots sound from the floor he is on`() {
        for (floor in listOf(0.0, 3.0)) {
            val world = yard(cover = emptyList()).also { it.soldier.raised = floor }
            val heard = mutableListOf<Double>()
            repeat(60) {
                Rules.BASE.step(world, Input(mx = 1.0, holdFire = true))
                world.events.filterIsInstance<Event.Step>().mapTo(heard) { it.raised }
            }
            assertTrue(heard.isNotEmpty())
            shootAt(world, world.soldier, Weapon.INSAS, world.foes[0], chance = 1.0)
            heard += world.events.filterIsInstance<Event.Noise>().last().raised
            assertEquals(setOf(floor), heard.toSet())
        }
    }

    @Test
    fun `Raised · the walls below his feet are no cover to duck behind`() {
        val world = yard(cover = hut).also { it.soldier.pos = Vec2(84.0, 98.2) }
        assertNotNull(coverInReach(world, world.soldier.pos, world.soldier.raised))
        assertNull(coverInReach(world, world.soldier.pos, raised = 3.0))
        world.soldier.raised = 3.0
        repeat(5) { Rules.BASE.step(world, Input(aad = true)) }
        assertNull(world.soldier.shelter)
        assertEquals(3.0, world.soldier.raised)
    }

    private val lowWall = CoverKind.STONE_WALL_LOW to Shape.Box(50.5, 45.0, 0.4, 10.0)

    /** The two face each other on a flat field. */
    private fun field(me: Vec2, foe: Vec2, vararg cover: Pair<CoverKind, Shape>, zones: List<Zone> = emptyList()) = Scenario(
        "field", Size(120.0, 120.0), me, cover.mapIndexed { index, (kind, shape) -> ScenarioCover(kind, shape, 10L + index) },
        foes = listOf(ScenarioFoe(5, FoeKind.NISHANCHI, foe)), zones = zones,
    ).world(seed = 7).also { it.foes[0].heading = headingOf(me - foe) }

    private fun World.play(ticks: Int, input: Input) = repeat(ticks) { Rules.BASE.step(this, input) }

    @Test
    fun `Raised · both floors count, and only the difference makes high ground`() {
        val world = field(Vec2(34.0, 50.0), Vec2(38.0, 50.0), CoverKind.STONE_WALL_HIGH to Shape.Box(36.9, 45.0, 0.1, 10.0))
        val (foe, soldier) = world.foes[0].also { it.stance = Stance.PRONE } to world.soldier.also { it.raised = 4.0 }
        for ((floor, open) in listOf(1.1 to false, 1.0 to true)) {
            foe.raised = floor
            assertEquals(open, lineOfSight(world, soldier, foe), "from 4 m to $floor m")
            assertEquals(open, !bulletPath(world, soldier, foe, penetration = 0).blocked)
        }
        // A man who shoots up over his own low wall can hit whoever sees him behind it.
        val low = field(Vec2(34.0, 50.0), Vec2(38.0, 50.0), CoverKind.STONE_WALL_LOW to Shape.Box(36.9, 45.0, 0.1, 10.0))
        low.soldier.raised = 3.0
        low.foes[0].stance = Stance.PRONE
        assertTrue(hitChance(low, low.foes[0], low.soldier, Weapon.INSAS) > 0.0)
    }

    @Test
    fun `Raised · a foe who stands above him hurts him more from far away, and nobody else does`() {
        /** What the first round of a foe 80 metres away takes from a man on the standard level, as a hit to the body. */
        fun lost(foeRoof: Double, roof: Double, hill: Double = 0.0): Double {
            val zones = listOf(Zone(Shape.Box(90.0, 0.0, 30.0, 120.0), Surface.GROUND, hill))
            val world = field(Vec2(20.0, 50.0), Vec2(100.0, 50.0), zones = zones)
            world.soldier.raised = roof
            world.foes[0].raised = foeRoof
            val gun = world.newGun(Weapon.INSAS)
            val rules = Rules.BASE.with(Stage.AI) { if (gun.rounds-- == 20) shootAt(it, it.foes[0], gun.weapon, it.soldier, chance = 1.0, gun) }
            rules.step(world, Input(holdFire = true))
            val hit = world.events.filterIsInstance<Event.Hit>().single()
            assertEquals(5L to 0L, hit.who to hit.target)
            return hit.damage / if (hit.head) 2.2 else 1.0
        }
        // The rifle does 27, and he takes half. It fades from 45 to 110 metres, or from 51.75 to 126.5 from above.
        val level = 13.5 * (1 - 0.65 * 35 / 65)
        val above = 13.5 * (1 - 0.65 * 28.25 / 74.75)
        assertTrue(above > level * 1.15)
        assertEquals(above, lost(foeRoof = 3.0, roof = 0.0), 1e-9, "He stands on a roof")
        assertEquals(above, lost(foeRoof = 0.0, roof = 0.0, hill = 3.0), 1e-9, "He stands on a hill")
        assertEquals(above, lost(foeRoof = 1.0, roof = 0.0, hill = 2.0), 1e-9, "Both together")
        assertEquals(level, lost(foeRoof = 0.0, roof = 0.0), 1e-9, "On the same ground")
        assertEquals(level, lost(foeRoof = 2.9, roof = 0.0), 1e-9, "Not high enough")
        assertEquals(level, lost(foeRoof = 3.0, roof = 3.0), 1e-9, "On two roofs of the same height")
        assertEquals(level, lost(foeRoof = 0.0, roof = 3.0), 1e-9, "The soldier stands above")
    }

    @Test
    fun `Raised · he leans over the edge of a roof as over the edge of a hill`() {
        val bank = Zone(Shape.Box(20.5, 40.0, 0.4, 20.0), Surface.GROUND, 2.9)
        val hill = Zone(Shape.Box(19.9, 40.0, 0.2, 20.0), Surface.GROUND, 3.0)
        fun sees(zones: List<Zone>, roof: Double) = field(Vec2(20.0, 50.0), Vec2(21.3, 50.0), zones = zones).let {
            it.soldier.raised = roof
            fun open(from: Body, to: Body): Boolean {
                val clear = lineOfSight(it, from, to)
                assertEquals(clear, !bulletPath(it, from, to, penetration = 0).blocked, "A round goes where he sees")
                return clear
            }
            open(it.soldier, it.foes[0]) to open(it.foes[0], it.soldier)
        }
        assertEquals(true to true, sees(listOf(hill, bank), roof = 0.0))
        assertEquals(true to true, sees(listOf(bank), roof = 3.0))
        assertEquals(false to false, sees(listOf(bank), roof = 2.0), "The bank is above this roof")
    }

    @Test
    fun `Raised · only what rises a metre above his feet is cover`() {
        val high = CoverKind.STONE_WALL_HIGH to lowWall.second
        for ((wall, roof, covers) in listOf(
            Triple(lowWall, 0.0, true), Triple(lowWall, 0.01, false), Triple(high, 1.2, true), Triple(high, 1.3, false),
            // Three floors of 0.7, 0.7 and 0.6 m add up to a hair over 2 m.
            Triple(CoverKind.HUT_WALL to lowWall.second, Math.nextUp(2.0), true),
        )) {
            val world = field(Vec2(50.0, 50.0), Vec2(80.0, 50.0), wall)
            assertEquals(covers, coverInReach(world, world.soldier.pos, roof) != null, "${wall.first} from $roof m")
            world.foes[0].pos = world.soldier.pos
            world.foes[0].raised = roof
            assertEquals(covers, insideArc(world, world.foes[0], Vec2(80.0, 50.0)))
        }
    }

    @Test
    fun `Raised · he keeps no shelter that a floor lifts him out of`() {
        val lifted = field(Vec2(50.0, 50.0), Vec2(80.0, 50.0), lowWall)
        lifted.play(5, Input(aad = true))
        assertNotNull(lifted.soldier.shelter)
        assertEquals(0.0, hitChance(lifted, lifted.foes[0], lifted.soldier, Weapon.INSAS))
        lifted.soldier.raised = 3.0
        lifted.play(1, Input(aad = true))
        assertNull(lifted.soldier.shelter)
        assertTrue(Event.LeftCover in lifted.events)
        assertTrue(hitChance(lifted, lifted.foes[0], lifted.soldier, Weapon.INSAS) > 0.0)

        // On a floor of 1 m he walks from a high wall to a low one that joins it or stands a little apart.
        for (gap in listOf(0.0, 0.1)) {
            val floor = field(
                Vec2(50.0, 49.0), Vec2(80.0, 60.0),
                CoverKind.STONE_WALL_HIGH to Shape.Box(50.5, 45.0, 0.4, 5.0), CoverKind.STONE_WALL_LOW to Shape.Box(50.5, 50.0 + gap, 0.4, 10.0),
            )
            floor.soldier.raised = 1.0
            floor.play(5, Input(aad = true))
            assertEquals(10L, floor.soldier.shelter?.cover)
            repeat(120) {
                floor.play(1, Input(aad = true, my = 0.5))
                assertNotEquals(11L, floor.soldier.shelter?.cover, "tick ${floor.tick}, not even for one tick")
            }
            assertNull(floor.soldier.shelter)
        }
    }

    @Test
    fun `Raised · he steps out of cover only for a foe he cannot see over it`() {
        fun side(roof: Double, foe: Vec2, foeRoof: Double): Int {
            val world = field(Vec2(49.5, 50.2), foe, CoverKind.HUT_WALL to Shape.Box(50.0, 50.0, 0.4, 6.0))
            world.soldier.raised = roof
            world.foes[0].raised = foeRoof
            world.play(10, Input(aad = true))
            world.play(30, Input(holdFire = true))
            return checkNotNull(world.soldier.shelter).side
        }
        assertNotEquals(0, side(roof = 0.0, Vec2(80.0, 50.0), foeRoof = 0.0))
        assertEquals(0, side(roof = 2.0, Vec2(80.0, 50.0), foeRoof = 0.0))
        assertEquals(0, side(roof = 0.0, Vec2(52.0, 50.0), foeRoof = 9.0))
    }

    @Test
    fun `Raised · the hiding bot knows that a low wall hides nobody from a roof or on one`() {
        for ((roof, foeRoof) in listOf(0.0 to 3.0, 2.0 to 0.0)) {
            val world = field(Vec2(50.0, 50.0), Vec2(60.0, 50.0), CoverKind.STONE_WALL_LOW to Shape.Box(51.0, 45.0, 0.3, 10.0))
            world.soldier.raised = roof
            world.foes[0].raised = foeRoof
            repeat(400) { Rules.BASE.step(world, hider(world)) }
            assertFalse(world.soldier.stance == Stance.CROUCH && canSee(world, world.foes[0], world.soldier), "he at $roof m, the foe at $foeRoof m")
        }
    }

    @Test
    fun `Raised · on a roof he takes what lies there and nothing from the room below`() {
        fun roof(raised: Double, act: (World) -> Unit): World = field(Vec2(50.0, 50.0), Vec2(100.0, 50.0)).also {
            it.soldier[Slot.LONG0] = it.newGun(Weapon.INSAS)
            it.soldier.raised = raised
            it.addItem("ammo_5.56_ball", Vec2(50.0, 50.5), count = 20)
            it.addItem("bandage", Vec2(51.0, 50.0))
            act(it)
        }
        fun taken(raised: Double, id: String) = roof(raised) { world ->
            Rules.BASE.step(world, Input(take = world.items.first { it.itemId == "bandage" }.id))
        }.items.none { it.itemId == id }
        for (id in listOf("ammo_5.56_ball", "bandage")) {
            assertTrue(taken(0.0, id), "$id from the floor beside him")
            assertFalse(taken(3.0, id), "$id from the room below")
        }
        // What he puts down on the roof stays up there.
        val gun = roof(3.0) { dropGun(it) }
        val dropped = gun.items.last()
        assertEquals(3.0, dropped.raised)
        assertEquals(3.0, gun.copy().items.last().raised)
        gun.soldier.raised = 0.0
        assertFalse(takeGun(gun, dropped))
        gun.soldier.raised = 3.0
        assertTrue(takeGun(gun, dropped))
    }

    @Test
    fun `Raised · an impossible height is a problem`() {
        assertNotNull(yard().also { it.addItem("bandage", Vec2(1.0, 1.0), raised = -1.0) }.problem())
        for (height in listOf(-0.1, Double.NaN, Double.POSITIVE_INFINITY)) {
            assertNotNull(yard().also { it.foes[0].raised = height }.problem())
        }
        assertNull(yard().also { it.soldier.raised = 3.0 }.problem())
    }

    /** 180 m is too far for either of them at night and near enough for both in the light. */
    private val night = Scenario(
        "night", Size(300.0, 300.0), Vec2(100.0, 40.0), weather = Weather.NIGHT,
        foes = listOf(ScenarioFoe(5, FoeKind.NISHANCHI, Vec2(100.0, 220.0))),
    )

    @Test
    fun `Light · for 20 seconds he is seen as if he stood at a lamp, and not one tick longer`() {
        val lamp = night.copy(lamps = listOf(Vec2(100.0, 40.0))).world(seed = 7)
        val world = night.world(seed = 7)
        repeat(3) { Rules.BASE.step(world, Input()) }
        assertFalse(canSee(world, world.foes[0], world.soldier))
        world.addLight(Vec2(100.0, 50.0), radius = 30.0, ticks = FLARE)
        repeat(FLARE) {
            assertEquals(visionRange(lamp, lamp.foes[0], lamp.soldier.pos), visionRange(world, world.foes[0], world.soldier.pos))
            assertTrue(canSee(world, world.foes[0], world.soldier), "tick ${world.tick}")
            assertFalse(canSee(world, world.soldier, world.foes[0]), "The foe himself is in the dark")
            Rules.BASE.step(world, Input())
        }
        assertFalse(canSee(world, world.foes[0], world.soldier))
        assertEquals(visionRange(night.world(seed = 7), world.foes[0], world.soldier.pos), visionRange(world, world.foes[0], world.soldier.pos))
    }

    @Test
    fun `Light · the soldier sees whoever stands in it, up to its edge`() {
        val world = night.world(seed = 7)
        val foe = world.foes[0]
        world.addLight(foe.pos + Vec2(0.0, 20.0), radius = 20.0, ticks = 1)
        assertTrue(world.lit(foe.pos))
        assertTrue(canSee(world, world.soldier, foe))
        foe.pos += Vec2(0.0, -0.01)
        assertFalse(world.lit(foe.pos))
        assertFalse(canSee(world, world.soldier, foe))
    }

    @Test
    fun `Light · its edge is lit wherever the numbers round`() {
        val world = night.world(seed = 7)
        for (step in 10..990) {
            val at = Vec2(step / 10.0, step / 7.0)
            world.lights.clear()
            world.addLight(at + Vec2(0.3, 0.4), radius = 0.5, ticks = 5)
            assertTrue(world.lit(at), "$at")
        }
    }

    @Test
    fun `Light · a new one clears away those that have ended`() {
        val world = night.world(seed = 7)
        val at = Vec2(1.0, 1.0)
        world.addLight(at, radius = 5.0, ticks = 1)
        world.addLight(at, radius = 6.0, ticks = 2)
        Rules.BASE.step(world, Input())
        world.addLight(at, radius = 7.0, ticks = 1)
        assertEquals(listOf(6.0, 7.0), world.lights.map { it.radius })
    }

    @Test
    fun `Light · it does not clear fog, and an impossible one is a problem`() {
        val fog = night.copy(weather = Weather.FOG).world(seed = 7)
        val before = visionRange(fog, fog.foes[0], fog.soldier.pos)
        fog.addLight(fog.soldier.pos, radius = 30.0, ticks = 9)
        assertEquals(before, visionRange(fog, fog.foes[0], fog.soldier.pos))
        assertNull(fog.problem())
        for (radius in listOf(0.0, -1.0, Double.NaN)) assertNotNull(night.world(seed = 7).also { it.addLight(Vec2(1.0, 1.0), radius, 5) }.problem())
        assertNotNull(night.world(seed = 7).also { it.addLight(Vec2(-1.0, 1.0), 5.0, 5) }.problem())
    }
}
