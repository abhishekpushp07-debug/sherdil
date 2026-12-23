package app.sherdil.firstnight.loss

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** The distance within which any cover counts as near him. Change it together with the rule. */
private const val NEAR = 4.0
private const val WEST = 1L
private const val LONG = 100L
private val PLACE = Vec2(30.0, 30.0)

private fun field(set: (World) -> Unit = {}) = Scenario(
    "field", Size(60.0, 60.0), PLACE, foes = listOf(ScenarioFoe(WEST, FoeKind.BANDOOKCHI, Vec2(10.0, 30.0))),
).world(seed = 7).also(set)

private fun World.box(kind: CoverKind, x: Double, y: Double, wide: Double, high: Double) = addCover(kind, Shape.Box(x, y, wide, high))

private fun World.killedBy(id: Long) {
    soldier.hp = 1.0
    shootAt(this, foe(id)!!, Weapon.AK, soldier, chance = 1.0)
}

/** Why he fell to a round from the west on this tick. */
private fun World.reasonAt(tick: Long, moves: (World) -> Unit = {}, input: Input = Input(holdFire = true), act: (World) -> Unit = { it.killedBy(WEST) }): Reason? {
    val rules = Rules.BASE.with(Stage.MOVE, moves).with(Stage.AI) { if (it.tick == tick) act(it) }.withLossRecord { null }
    while (status == Status.PLAYING && this.tick <= tick) rules.step(this, input)
    return (loss!!.primary as LossCause.SoldierFell).reason
}

class LossOpenBreakerTest {
    @Test
    fun `Loss · one centimetre decides whether a piece is near him`() {
        for (away in listOf<(Double) -> Shape>(
            { Shape.Box(29.0, 30.0 - it - 0.6, 2.0, 0.6) }, { Shape.Box(29.0, 30.0 + it, 2.0, 0.6) },
            { Shape.Box(30.0 + it, 29.0, 0.6, 2.0) }, { Shape.Circle(30.0, 30.0 + it + 1.0, 1.0) },
        )) for (kind in listOf(CoverKind.SANDBAG_WALL, CoverKind.HUT_WALL)) {
            assertNull(field { it.addCover(kind, away(NEAR - 0.01)) }.reasonAt(LONG), "$kind nearer")
            assertEquals(Reason.OPEN_GROUND, field { it.addCover(kind, away(NEAR + 0.01)) }.reasonAt(LONG), "$kind farther")
        }
    }

    @Test
    fun `Loss · every part of a reload in the open counts`() {
        for (left in listOf(2, 20, 40, 60, 80)) {
            val world = field()
            val gun = world.soldier.gun!!.also { it.rounds = 1 }
            val reason = world.reasonAt(5) {
                val stage = if (left < 25) ReloadStage.END else if (left < 60) ReloadStage.MID else ReloadStage.START
                it.soldier.action = Action.Reload(gun.serial, stage, left)
                it.killedBy(WEST)
            }
            assertEquals(Reason.RELOADING_IN_THE_OPEN, reason, "$left ticks before the end")
        }
    }

    @Test
    fun `Loss · his body thrown beside cover, or away from it, does not change where he was hit`() {
        val wall: (World) -> Unit = { it.box(CoverKind.SANDBAG_WALL, 29.0, 39.0, 2.0, 0.6) }
        assertEquals(Reason.OPEN_GROUND, field(wall).reasonAt(LONG) { it.killedBy(WEST); it.soldier.pos = Vec2(30.0, 38.5) })
        val beside = field { it.box(CoverKind.SANDBAG_WALL, 29.0, 32.0, 2.0, 0.6); it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.START, 500) }
        assertNull(beside.reasonAt(5) { it.killedBy(WEST); it.soldier.pos = Vec2(30.0, 10.0) })
    }

    @Test
    fun `Loss · one tick beside cover starts the three seconds again`() {
        val beside = Vec2(50.0, 50.0)
        val world = field { it.box(CoverKind.SANDBAG_WALL, 49.0, 51.0, 2.0, 0.6) }
        val reason = world.reasonAt(LONG, moves = { it.soldier.pos = if (it.tick == 60L) beside else PLACE })
        assertNull(reason, "Forty ticks have passed since he left cover")
    }

    @Test
    fun `Loss · low cover on the line of the shot matters within a metre and a half of him`() {
        fun reason(gap: Double) = field {
            it.box(CoverKind.SANDBAG_WALL, 29.0, 29.05, 2.0, 0.6) // He ducks behind this one, to his north.
            it.box(CoverKind.SANDBAG_WALL, 30.0 - gap - 0.6, 29.0, 0.6, 2.0)
        }.reasonAt(5, input = Input(aad = true, holdFire = true)) {
            applyHit(it, Hit(it.soldier.id, 1000.0, Cause.BULLET, Vec2(10.0, 30.0), by = WEST))
        }
        assertNull(reason(1.4))
        assertEquals(Reason.EXPOSED_SIDE, reason(1.6))
    }

    @Test
    fun `Loss · a far high wall counts by the line of the fatal round, whatever happens to him or the wall later that tick`() {
        fun reason(later: (World, Long) -> Unit): Reason? {
            val world = field()
            val wall = world.box(CoverKind.HUT_WALL, 20.0, 29.0, 0.3, 2.0)
            return world.reasonAt(LONG) { it.killedBy(WEST); later(it, wall) }
        }
        assertNull(reason { it, _ -> it.soldier.pos = Vec2(30.0, 50.0) })
        assertNull(reason { it, wall -> it.removeCover(wall) })
    }

    @Test
    fun `Loss · cover near him that breaks after the fatal round still counts`() {
        val world = field { it.soldier.action = Action.Reload(it.soldier.gun!!.serial, ReloadStage.START, 500) }
        val low = world.box(CoverKind.SANDBAG_WALL, 29.0, 32.0, 2.0, 0.6)
        assertNull(world.reasonAt(5) { it.killedBy(WEST); it.removeCover(low) })
    }

    @Test
    fun `Loss · the three seconds begin on the tick he leaves cover`() {
        val beside = Vec2(50.0, 50.0)
        fun reason(left: Long) = field { it.box(CoverKind.SANDBAG_WALL, 49.0, 51.0, 2.0, 0.6) }
            .reasonAt(LONG, moves = { it.soldier.pos = if (it.tick < left) beside else PLACE })
        assertEquals(Reason.OPEN_GROUND, reason(left = LONG - 90))
        assertNull(reason(left = LONG - 89))
    }

    @Test
    fun `Loss · a guard who shoots him at the marker through the armoury door finds nobody in the open`() {
        val world = chowki7().start(seed = 7)
        val guard = Vec2(54.4, 88.0)
        assertEquals(emptyList(), world.cover.filter { it.kind == CoverKind.HUT_WALL && crossing(ARMOURY, guard, it.shape) != null })
        world.soldier.pos = ARMOURY
        world.foe(101)!!.pos = guard
        assertNull(world.reasonAt(LONG) { it.killedBy(101) })
    }
}
