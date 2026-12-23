package app.sherdil.firstnight.loss

import app.sherdil.rules.Action
import app.sherdil.rules.COVER_REACH
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Hit
import app.sherdil.rules.ReloadStage
import app.sherdil.rules.applyHit
import app.sherdil.rules.fingerprint
import app.sherdil.rules.Input
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.damageCover
import app.sherdil.rules.shootAt
import app.sherdil.save.Language
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private const val WEST = 1L
private const val NORTH = 2L
private val PLACE = Vec2(30.0, 30.0)
private val HOLD = Input(holdFire = true)

private fun field(west: FoeKind = FoeKind.BANDOOKCHI, set: (World) -> Unit = {}) = Scenario(
    "field", Size(60.0, 60.0), PLACE,
    foes = listOf(ScenarioFoe(WEST, west, Vec2(10.0, 30.0)), ScenarioFoe(NORTH, FoeKind.PEHREDAR, Vec2(30.0, 18.0))),
).world(seed = 7).also(set)

private fun World.killedBy(id: Long, weapon: Weapon = Weapon.AK) {
    // One hit kills on every level and through a thin wall.
    soldier.hp = 1.0
    shootAt(this, foe(id)!!, weapon, soldier, chance = 1.0)
}

/** Plays up to and with this tick, on which the thing happens. */
private fun World.playTo(
    tick: Long, stage: Stage = Stage.AI, input: (Long) -> Input = { HOLD }, post: (World) -> Post? = { null },
    base: Rules = Rules.BASE, act: (World) -> Unit = { it.killedBy(WEST) },
): World {
    val rules = base.with(stage) { if (it.tick == tick) act(it) }.withLossRecord(post)
    while (status == Status.PLAYING && this.tick <= tick) rules.step(this, input(this.tick))
    return this
}

private val World.fall get() = assertIs<LossCause.SoldierFell>(loss?.primary)
private fun World.box(kind: CoverKind, x: Double, y: Double, wide: Double, high: Double) = addCover(kind, Shape.Box(x, y, wide, high))

/** Cases the breaker found that the tests of each pocket let through. */
class LossAdverseTest {
    @Test
    fun `Loss · a won mission has no record even with the hut in ruins`() {
        val world = field().playTo(2, Stage.OBJECTIVES, post = { Post(90, "Signal hut", 0.0, 250.0) }) { it.status = Status.WON }
        assertEquals(Status.WON, world.status)
        assertNull(world.loss)
    }

    /** The same world around another world's record, so only a fact missing from the record can make the two look alike. */
    private fun assertTellsApart(what: String, one: World, other: World) {
        assertNotEquals(one.loss, other.loss, "$what does not differ in this test")
        val swapped = one.copy().also { it.parts["n044"] = other.copy().parts["n044"]!! }
        assertNotEquals(one.fingerprint(), swapped.fingerprint(), "$what is missing from the fingerprint")
    }

    @Test
    fun `Loss · every fact about his fall counts in the fingerprint`() {
        fun harm(cause: Cause) = field().playTo(2) { applyHit(it, Hit(it.soldier.id, 500.0, cause, Vec2(10.0, 30.0), by = null)) }
        fun shot(weapon: Weapon = Weapon.AK, base: Rules = Rules.BASE, set: (World) -> Unit = {}) =
            field(set = set).playTo(2, base = base) { it.killedBy(WEST, weapon) }
        fun twins() = field(west = FoeKind.PEHREDAR) { it.foe(NORTH)!!.pos = Vec2(10.0, 30.0) }
        val plain = shot()
        val sandbags = { world: World -> world.box(CoverKind.SANDBAG_WALL, 29.0, 30.4, 2.0, 0.6); Unit }
        assertTellsApart("The tick", field(set = sandbags).playTo(2), field(set = sandbags).playTo(3))
        assertTellsApart("The place", field().playTo(2) { it.soldier.hp = 0.0 }, field { it.soldier.pos = Vec2(31.0, 30.0) }.playTo(2) { it.soldier.hp = 0.0 })
        assertTellsApart("The shooter", twins().playTo(2), twins().playTo(2) { it.killedBy(NORTH) })
        assertTellsApart("His kind", plain, field(west = FoeKind.DHAAVA).playTo(2))
        assertTellsApart("The weapon", plain, shot(Weapon.SMG))
        assertTellsApart("The kind of harm", harm(Cause.BLADE), harm(Cause.FALL))
        assertTellsApart("The origin", plain, shot { it.foe(WEST)!!.pos = Vec2(50.0, 30.0) })
        assertTellsApart("Whether he was seen", plain, shot(base = Rules.BASE.with(Stage.SENSES) { it.visible.clear() }))
        assertTellsApart("The reason", plain, shot { it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.START, 60) })
    }

    @Test
    fun `Loss · every fact about a lost hut but its name counts in the fingerprint`() {
        fun lost(post: Post, fall: Boolean = false) =
            field().playTo(2, Stage.OBJECTIVES, post = { post }) { it.status = Status.LOST; if (fall) it.soldier.hp = 0.0 }
        val hut = Post(90, "Signal hut", 0.0, 250.0)
        assertTellsApart("Which post", lost(hut), lost(hut.copy(id = 91)))
        assertTellsApart("Its health", lost(hut), lost(hut.copy(hp = -1.0)))
        assertTellsApart("Its full health", lost(hut), lost(hut.copy(maxHp = 90.0)))
        assertTellsApart("The hut beside his fall", lost(hut, fall = true), lost(hut.copy(hp = 9.0), fall = true))
    }

    @Test
    fun `Loss · the distance is to where he was hit, even if his body is moved later that tick`() {
        val world = field().playTo(2) { it.killedBy(WEST); it.soldier.pos = Vec2(35.0, 30.0) }
        assertEquals(20.0, world.fall.hit?.distance)
    }

    @Test
    fun `Loss · the exposed side is judged from where the round was fired, not where the man went next`() {
        val world = field { it.box(CoverKind.SANDBAG_WALL, 29.0, 29.05, 2.0, 0.6) }
            .playTo(5, input = { HOLD.copy(aad = true) }) { it.killedBy(WEST); it.foe(WEST)!!.pos = Vec2(30.0, 10.0) }
        assertEquals(Reason.EXPOSED_SIDE, world.fall.reason)
    }

    @Test
    fun `Loss · low cover five metres in front does not shelter him`() {
        val world = field { it.box(CoverKind.SANDBAG_WALL, 24.4, 28.0, 0.6, 4.0) }.playTo(100)
        assertEquals(Reason.OPEN_GROUND, world.fall.reason)
    }

    @Test
    fun `Loss · open ground is told even when the shooter was never seen`() {
        val report = field().playTo(100, base = Rules.BASE.with(Stage.SENSES) { it.visible.clear() }).lossReport(0.0)!!
        assertNull(report.shooter)
        assertEquals(Reason.OPEN_GROUND, report.reason)
    }

    /** He ducks behind sandbags to his north, this far from his middle, and is shot from the west. */
    private fun sideShot(gap: Double) = field { it.box(CoverKind.SANDBAG_WALL, 29.0, 30.0 - gap - 0.6, 2.0, 0.6) }
        .playTo(5, input = { HOLD.copy(aad = true) })

    @Test
    fun `Loss · cover at the very edge of his reach has an exposed side`() = assertEquals(Reason.EXPOSED_SIDE, sideShot(COVER_REACH).fall.reason)

    @Test
    fun `Loss · a man who took one step from his cover with the button held is no longer behind it`() {
        val world = field { it.box(CoverKind.SANDBAG_WALL, 29.0, 28.7, 2.0, 0.6) }
            .playTo(5, input = { HOLD.copy(aad = true) }) { it.soldier.pos = Vec2(30.0, 30.4); it.killedBy(WEST) }
        assertNull(world.fall.reason)
    }

    @Test
    fun `Loss · another piece in reach is not the one he ducked behind`() {
        // His own sandbags break before the round is fired. A second piece to the south is still there.
        val world = field { it.box(CoverKind.CRATE, 29.0, 28.55, 2.0, 1.0); it.box(CoverKind.SANDBAG_WALL, 29.0, 30.7, 2.0, 0.6) }
            .playTo(5, input = { HOLD.copy(aad = true) }) { damageCover(it, it.cover.first().id, 500.0); it.killedBy(WEST) }
        assertNull(world.fall.reason)
    }

    /** What the screen says about a man shot from the west. */
    private fun words(
        language: Language, kind: FoeKind = FoeKind.BANDOOKCHI, metres: Double = 20.0, reason: Reason? = null, cause: Cause = Cause.BULLET,
    ): LossText {
        val hit = FatalHit(WEST, kind, null, cause, Vec2(-metres, 0.0), metres, seen = true)
        return LossReport(Loss(1, listOf(LossCause.SoldierFell(Vec2(0.0, 0.0), hit, reason))), 0.0).text(language)
    }

    private fun hindi(text: String) = text.any { it in '\u0900'..'\u097F' }
    private fun latin(text: String) = text.any { it in 'A'..'Z' || it in 'a'..'z' }

    @Test
    fun `Loss text · every word about a fall is in the chosen language`() {
        for (reason in Reason.entries) for (cause in Cause.entries) for (language in Language.entries) {
            val text = words(language, reason = reason, cause = cause)
            for (line in text.facts + text.advice!!) {
                assertEquals(language == Language.HINDI, hindi(line), line)
                assertEquals(language != Language.HINDI, latin(line), line)
            }
        }
        for (reason in Reason.entries) assertEquals(3, Language.entries.map { words(it, reason = reason).advice }.toSet().size)
        assertEquals(3, Language.entries.map { words(it).facts }.toSet().size)
    }

    @Test
    fun `Loss text · every reason has its own advice in every language`() {
        for (language in Language.entries) assertEquals(Reason.entries.size, Reason.entries.map { words(language, reason = it).advice }.toSet().size)
    }

    @Test
    fun `Loss text · each kind of man goes by the name in the design`() {
        for (kind in FoeKind.entries) {
            val name = words(Language.HINGLISH, kind).facts.single().substringBefore(" · ").lowercase().filter { it in 'a'..'z' }
            // The lead's decision: the player reads another word for the man who leads the others.
            val designed = if (kind == FoeKind.SARDAR) "mukhiya" else kind.id
            assertTrue(name.startsWith(designed), "${kind.id} is called $name")
        }
    }

    @Test
    fun `Loss text · each kind of harm has its own word`() {
        fun harm(cause: Cause) = words(Language.ENGLISH, cause = cause).facts.single().split(" · ")[1]
        assertEquals(listOf("bullet", "blast", "long drop", "blade"), listOf(Cause.BULLET, Cause.BLAST, Cause.FALL, Cause.BLADE).map(::harm))
    }

    @Test
    fun `Loss text · metres are rounded, and a man at his side is one metre away`() {
        assertEquals("Rifleman · bullet · 21 m", words(Language.ENGLISH, metres = 20.6).facts.single())
        assertEquals("Rifleman · bullet · 1 m", words(Language.ENGLISH, metres = 0.3).facts.single())
    }
}
