package app.sherdil.rules

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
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
    fun `Raised · the walls below his feet are no cover to duck behind`() {
        val world = yard(cover = hut).also { it.soldier.pos = Vec2(84.0, 98.2) }
        assertNotNull(coverInReach(world, world.soldier.pos, world.soldier.raised))
        assertNull(coverInReach(world, world.soldier.pos, raised = 3.0))
        world.soldier.raised = 3.0
        repeat(5) { Rules.BASE.step(world, Input(aad = true)) }
        assertNull(world.soldier.shelter)
        assertEquals(3.0, world.soldier.raised)
    }

    @Test
    fun `Raised · an impossible height is a problem`() {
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
