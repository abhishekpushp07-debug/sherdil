package app.sherdil.ai.fight

import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FireMode
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.SAMPLE
import app.sherdil.save.assertPartIsSaved
import app.sherdil.save.sampleWorld
import app.sherdil.save.saveAndOpen
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveTest {
    private val a = Avoid(Vec2(3.0, 4.0), 0.5)
    private val b = Avoid(Vec2(5.0, 6.0), 0.75)

    private fun fighter(seed: Double) = Fighter().also {
        val spot = Spot(seed.toLong(), Vec2(seed, 1.0), Vec2(seed, 2.0))
        it.spot = spot
        it.holds = true
        it.busy = true
        it.avoid = a
        it.blind = true
        it.route.goal = Vec2(seed, 8.0)
        it.route.avoid = b
        it.route.path = Path(listOf(Vec2(seed, 1.0), Vec2(seed, 9.0)))
        it.route.next = 1
        it.route.stuck = true
        it.route.left = Vec2(seed, 7.0)
        it.plan = Plan(Step.TELL, spot, ticks = 4, fired = 2, blind = true, sprayed = 1, unseen = 9, ready = 77)
        it.tried = Tried(33, Vec2(seed, 5.0))
    }

    private fun gun(serial: Long) = Gun(serial, Weapon.AK, rounds = 7).also {
        it.mode = FireMode.entries.first { mode -> mode != it.mode }
        it.warned = true
        it.bloom = 0.25
        it.bloomIdleTicks = 3
        it.cooldown = 0.125
        it.burstShots = 2
        it.ammoType = "example"
        it.attachments = listOf("one", "two")
    }

    @Test
    fun `Combat · everything in the fight is saved`() {
        val part = Fighting()
        for (id in listOf(100L, 101L)) {
            part.fighters[id] = fighter(id.toDouble())
            part.guns[id] = gun(500 + id)
            part.reloads[id] = id.toInt() - 60
            part.unarmed += id + 10
            part.requests += Request(id, Wish(Vec2(1.0, id.toDouble()), Vec2(2.0, 2.0), a)).also {
                it.from = Vec2(3.0, 3.0)
                it.newest = Wish(Vec2(4.0, 4.0), Vec2(5.0, 5.0), b)
                it.spent = 40
            }
        }
        part.owed = 12
        part.changed = 31
        // The grid, or its pieces, and the search follow from the rest. The last one is only for tests.
        assertPartIsSaved(FightingCodec, part, rebuilt = setOf("Fighting.grid", "Fighting.loaded", "Fighting.seeker", "Fighting.seeking", "Fighting.spentLastTick"))
    }

    /** The senses and the minds have no codec yet, so another world carries this part through the bytes of a save. */
    private fun throughBytes(part: Fighting) = Records(1, { Place(SAMPLE) }, listOf(FightingCodec))
        .saveAndOpen(sampleWorld().also { it.parts[PART] = part }).parts.getValue(PART) as Fighting

    /** Thirty men look for ways across a large map, a wall comes in the middle, and one goes on the tick before the save. */
    @Test
    fun `Combat · a loaded fight goes on as if nobody had saved it`() {
        val rules = Rules.EMPTY.withFighting().with(Stage.AI) { world ->
            for (foe in world.foes) if (!Senses.of(world)[foe].far) {
                Senses.of(world)[foe].asleep = true
                mindOf(world, foe).taken = true
                followPath(world, foe, corner, 4.0)
            }
        }
        fun World.play(ticks: Int) = repeat(ticks) { rules.step(this, Input()) }
        for (late in 0..3) {
            val world = largeMap(foes = 30)
            world.addCover(CoverKind.ROCK, Shape.Circle(80.0, 110.0, 1.5))
            world.play(3)
            val seen = world.foes.first()
            world.addCover(CoverKind.BRICK_WALL, Shape.Box(seen.pos.x - 6, seen.pos.y + 1.5, 12.0, 0.6))
            world.play(late)
            // The grid is one tick older than the cover in this save.
            if (late == 2) world.addCover(CoverKind.BRICK_WALL, Shape.Box(seen.pos.x - 6, seen.pos.y - 2.5, 12.0, 0.6))
            if (late == 3) world.removeCover(world.cover.last().id)
            assertTrue(Fighting.of(world).requests.isNotEmpty(), "Someone still waits")
            val loaded = world.copy()
            // Saved, opened, copied and saved again before anyone plays on.
            loaded.parts[PART] = throughBytes(throughBytes(Fighting.of(world)).copy() as Fighting)
            assertEquals(world.fingerprint(), loaded.fingerprint())
            repeat(20) {
                world.play(15)
                loaded.play(15)
                // Cover that went in the middle of a search makes the ways differ, but everybody gets one.
                if (late != 3) assertEquals(world.fingerprint(), loaded.fingerprint(), "$late: tick ${world.tick}")
            }
            assertTrue(loaded.foes.none { Fighting.of(loaded).waits(it) }, "$late: everybody has his way")
        }
    }
}
