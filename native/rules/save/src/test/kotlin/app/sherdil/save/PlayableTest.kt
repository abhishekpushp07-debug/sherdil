package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.Armour
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.Civilian
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Item
import app.sherdil.rules.Rule
import app.sherdil.rules.Remedy
import app.sherdil.rules.Rules
import app.sherdil.rules.Shape
import app.sherdil.rules.Shelter
import app.sherdil.rules.Slot
import app.sherdil.rules.Stack
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.StanceChange
import app.sherdil.rules.Status
import app.sherdil.rules.Surface
import app.sherdil.rules.Terrain
import app.sherdil.rules.Vec2
import app.sherdil.rules.Way
import app.sherdil.rules.World
import app.sherdil.rules.ZoneTerrain
import app.sherdil.rules.scenarios.range
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.test.fail
import org.junit.jupiter.api.assertTimeoutPreemptively

class PlayableTest {
    private val climb = Action.Climb(5, Way(piece = 1, from = Vec2(30.0, 110.0), to = Vec2(30.0, 108.0), then = Stance.STAND))

    private val records = records()

    /** Each breaks one fact, and the reason must name it. */
    private val broken = listOf<Pair<String, (World) -> Unit>>(
        "dead" to { it.soldier.hp = 0.0 },
        "outside the map" to { it.soldier.pos = Vec2(Double.NaN, 1.0) },
        "still in use" to { it.civilians += Civilian(it.nextId, Vec2(1.0, 1.0)) },
        "still in use" to { it.soldier.aim.target = it.nextId },
        "still in use" to { it.soldier.aim.tapped = it.nextId },
        "still in use" to { it.soldier.aim.watched = it.nextId },
        "still in use" to { it.visible += it.nextId },
        "used twice" to { it.items += Item(it.newGun(it.soldier.gun!!.weapon).serial, "insas", Vec2(1.0, 1.0), 1, it.soldier.gun!!.copy()) },
        "stamina" to { it.soldier.stamina = -1.0 },
        "stride" to { it.soldier.stride = 1e9 },
        "stride" to { it.soldier.stride = Double.NaN },
        "ticks" to { it.soldier.lockTicks = -1 },
        "ticks" to { it.soldier.change = StanceChange(Stance.PRONE, 1_000_000) },
        "ticks" to { it.soldier.action = Action.Climb(-5) },
        "ticks" to { it.soldier.aim.settle = -1 },
        "ticks" to { it.soldier.aim.tappedHiddenTicks = Int.MAX_VALUE },
        "ticks" to { it.soldier.aim.coveredTicks = Int.MAX_VALUE },
        "ticks" to { it.soldier.gun!!.bloomIdleTicks = Int.MAX_VALUE },
        "full push" to { it.soldier.fullPushTick = it.tick + 1 },
        "climb" to { it.soldier.action = climb.copy(way = climb.way!!.copy(to = Vec2(Double.NaN, 100.0))) },
        "climb" to { it.soldier.action = climb.copy(way = climb.way!!.copy(from = Vec2(30.0, -1.0))) },
        "next id" to { it.soldier.action = climb.copy(way = climb.way!!.copy(piece = it.nextId)) },
        "heal" to { it.soldier.action = Action.Heal("bandage", limit = 75.0, left = Double.NaN, ticksLeft = 5) },
        "heal like" to { it.soldier.action = Action.Heal("bandage", limit = 1e9, left = 5.0, ticksLeft = 5) },
        "heal like" to { it.soldier.action = Action.Heal("bandage", limit = 75.0, left = -1.0, ticksLeft = 5) },
        "heal like" to { it.soldier.action = Action.Heal("bandage", limit = 75.0, left = 5.0, ticksLeft = 0) },
        "heal like" to { it.soldier.action = Action.Heal("bandage", limit = 75.0, left = 5.0, ticksLeft = Remedy.BANDAGE.ticks + 1) },
        "heal like" to { it.soldier.action = Action.Heal("ak", limit = 75.0, left = 5.0, ticksLeft = 5) },
        "roll" to { it.soldier.action = Action.Roll(Double.NaN, 5) },
        "speed" to { it.soldier.velocity = Vec2(Double.POSITIVE_INFINITY, 0.0) },
        "speed" to { it.foes[0].velocity = Vec2(0.0, Double.NaN) },
        "rounds" to { it.soldier.gun!!.rounds = Int.MAX_VALUE },
        "rounds" to { it.soldier[Slot.SIDE]!!.rounds = -1 },
        "not fit" to { it.addCover(CoverKind.FENCE, Shape.Circle(0.0, 0.0, 1.0)) },
        "lowest health" to { it.soldier.lowestHp = Double.NaN },
        "seen nowhere" to { it.soldier.aim.seenAt = Vec2(Double.NaN, 0.0) },
        "bag" to { it.soldier.bag += Stack("no such thing", 1) },
        "bag" to { it.soldier.bag += Stack("bandage", 6) },
        "use cover" to { it.soldier.shelter = Shelter(1, heading = 0.0, Guard.DUCKED, lean = Vec2(1e9, 0.0)) },
        "ticks" to { it.soldier.shelter = Shelter(1, heading = 0.0, Guard.DUCKED, ticks = -1) },
        "still in use" to { it.soldier.shelter = Shelter(it.nextId, heading = 0.0, Guard.DUCKED) },
        "vest" to { it.soldier.vest = Armour(ArmourLevel.ONE, left = Double.NaN) },
        "durability" to { it.addItem("vest1", Vec2(1.0, 1.0), left = 0.0) },
        "bloom" to { it.soldier.gun!!.bloom = 1.5 },
        "cooldown" to { it.soldier.gun!!.cooldown = -1e9 },
        "burst" to { it.soldier.gun!!.burstShots = -1 },
        "Cover" to { it.addCover(CoverKind.FENCE, Shape.Box(1.0, 1.0, 1e9, 1.0)) },
        "Cover" to { it.addCover(CoverKind.FENCE, Shape.Circle(5.0, 5.0, -1.0)) },
        "health" to { it.cover[0].hp = 1e300 },
        "health" to { it.soldier.hp = 1e300 },
        "health" to { it.foes[0].hp = 1e300 },
    )

    @Test
    fun `Playable · a world he could not play on is neither saved nor opened, and the reason says why`() {
        for ((why, damage) in broken) {
            val world = played(ticks = 3).also(damage)
            val refused = records.capture(world, attempt = 1, step = 1)
            assertContains(assertIs<Captured.Refused>(refused, "$why was captured").reason, why)
            // The same facts in a file, as if a bug had written them.
            val reading = records.read(records.write(bypass(world)))
            assertContains(assertIs<Reading.Unsupported>(reading, "$why was opened").reason, why)
        }
    }

    @Test
    fun `Playable · a run that is over is not saved`() {
        for (end in listOf(Status.WON, Status.LOST)) {
            val refused = records.capture(played(ticks = 3).also { it.status = end }, attempt = 1, step = 1)
            assertContains(assertIs<Captured.Refused>(refused).reason, "over")
        }
    }

    @Test
    fun `Playable · rounds above what he can carry are refused and not quietly thrown away`() {
        val saved = records.save(played(ticks = 3))
        val at = String(saved, Charsets.ISO_8859_1).indexOf("MM556") + "MM556".length
        check(saved.intAt(at) == 90)
        assertContains(assertIs<Reading.Unsupported>(records.read(saved.withInt(at, 151).resealed())).reason, "MM556")
        assertIs<Reading.Unsupported>(records.read(saved.withInt(at, -1).resealed()))
    }

    @Test
    fun `Playable · a world in the open is not saved for a place with snow, nine metres up or under a ceiling`() {
        val flat = played(ticks = 3)
        val high = object : Terrain {
            override fun height(at: Vec2) = 9.0
            override fun surface(at: Vec2) = Surface.GROUND
        }
        val snowy = object : Terrain {
            override fun height(at: Vec2) = 0.0
            override fun surface(at: Vec2) = if (at.y > 60.0) Surface.SNOW else Surface.GROUND
        }
        val low = object : Terrain by ZoneTerrain(range().zones) {
            override fun ceiling(at: Vec2) = 2.0
        }
        for (terrain in listOf(high, snowy, low)) {
            val refused = Records(RULES, { Place(range(), terrain) }).capture(flat, attempt = 1, step = 1)
            assertContains(assertIs<Captured.Refused>(refused).reason, "ground")
        }
    }

    /** Near misses shake his aim, and the gun then counts the ticks since its last shot for as long as they go on. */
    @Test
    fun `Playable · a man who is under fire for minutes and does not shoot can still be saved`() {
        val world = range().copy(foes = emptyList()).world(seed = 7)
        repeat(2_500) {
            world.soldier.gun!!.bloom = 0.5
            Rules.BASE.step(world, Input(holdFire = true))
        }
        assertEquals(2_500, world.soldier.gun!!.bloomIdleTicks)
        assertSameWorld(world, records().let { it.opened(it.save(world)).world })
    }

    @Test
    fun `Playable · a tick that is only half played is not captured`() {
        val seen = mutableListOf<Captured>()
        val rules = Rules.BASE.with(Stage.ITEMS, Rule { seen += records.capture(it, attempt = 1, step = 1) })
        rules.step(played(ticks = 0), Input(mx = 1.0))
        val world = played(ticks = 3)
        rules.step(world, Input(mx = 1.0))

        assertEquals(2, seen.size)
        for (half in seen) assertContains(assertIs<Captured.Refused>(half).reason, "tick")
        assertIs<Capture>(records.capture(world, attempt = 1, step = 1))
        assertIs<Captured.Refused>(records.capture(played(ticks = 0), attempt = 1, step = 1), "Starting again gives the same")
        assertIs<Capture>(records.capture(records.opened(records.save(world)).world, attempt = 1, step = 1), "Just opened")
    }

    @Test
    fun `Playable · whatever is changed in a record, it is refused or can be played on`() {
        val saved = records.save(fullWorld())
        var opened = 0
        assertTimeoutPreemptively(Duration.ofSeconds(60)) {
            for (at in HEADER_AT until saved.size - CHECKSUM_BYTES) for (flip in listOf(0x01, 0x40, 0x80, 0xff)) {
                val bytes = saved.copyOf().also { it[at] = (it[at].toInt() xor flip).toByte() }.resealed()
                val reading = records.read(bytes)
                if (reading !is Reading.Opened) continue
                opened++
                try {
                    repeat(30) { Rules.BASE.step(reading.world, Input(mx = 0.5, my = -1.0)) }
                } catch (broken: RuntimeException) {
                    fail("Byte $at changed by $flip opened and then broke", broken)
                }
            }
        }
        assertTrue(opened > 500, "Only $opened changed records opened, so this test hardly played any")
    }
}
