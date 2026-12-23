package app.sherdil.firstnight.loss

import app.sherdil.firstnight.ARMOURY
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.Night
import app.sherdil.firstnight.Word
import app.sherdil.firstnight.chowki7
import app.sherdil.rules.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private const val SHOOTER = 1L
private const val OTHER = 2L
private val AT = Vec2(30.0, 30.0)

/** Open ground with two men. The first stands no whole number of metres from the soldier. */
private fun field() = Scenario(
    "field", Size(60.0, 60.0), AT,
    foes = listOf(ScenarioFoe(SHOOTER, FoeKind.BANDOOKCHI, Vec2(17.3, 30.0)), ScenarioFoe(OTHER, FoeKind.PEHREDAR, Vec2(30.0, 18.0))),
).world(seed = 7)

private fun World.harm(target: Long, by: Long?, cause: Cause, from: Vec2) =
    applyHit(this, Hit(target, damage = 500.0, cause, from, by, if (cause == Cause.BULLET) Weapon.AK else null))

private fun World.shot() = harm(soldier.id, SHOOTER, Cause.BULLET, Vec2(17.3, 30.0))

/** He holds his fire in the open, and on this tick the given things happen. */
private fun lost(tick: Long = 3, hut: Double = 250.0, earlier: (World) -> Unit = {}, then: (World) -> Unit) = field().also { world ->
    val rules = Rules.BASE.with(Stage.DAMAGE) { if (it.tick == 2L) earlier(it) else if (it.tick == tick) then(it) }
        .withLossRecord { Post(90, "Hut", hut, maxHp = 250.0) }
    repeat(tick.toInt() + 1) { rules.step(world, Input(holdFire = true)) }
    assertEquals(Status.LOST, world.status)
}

private val World.fell get() = loss!!.primary as LossCause.SoldierFell

class LossDeathBreakerTest {
    @Test
    fun `Loss · a man who falls after him on the same tick does not become his killer or his victim`() {
        val world = lost { it.shot(); it.harm(OTHER, it.soldier.id, Cause.BLAST, Vec2(30.0, 18.5)) }
        assertEquals(SHOOTER, world.fell.hit?.actor)
        assertEquals(Cause.BULLET, world.fell.hit?.cause)
        assertEquals(AT, world.fell.at)
    }

    @Test
    fun `Loss · the end of another man does not explain an end that nobody recorded`() {
        val world = lost(earlier = { it.harm(OTHER, it.soldier.id, Cause.BLAST, Vec2(30.0, 18.5)) }) { it.soldier.hp = 0.0 }
        assertNull(world.fell.hit)
    }

    @Test
    fun `Loss · an end that nobody recorded has no reason, however long he was in the open`() {
        assertEquals(Reason.OPEN_GROUND, lost(tick = 120) { it.shot() }.fell.reason)
        val world = lost(tick = 120) { it.soldier.hp = 0.0 }
        assertEquals(LossCause.SoldierFell(AT, hit = null, reason = null), world.fell)
    }

    @Test
    fun `Loss · the record keeps the exact distance`() = assertEquals(12.7, lost { it.shot() }.fell.hit!!.distance, 1e-9)

    @Test
    fun `Loss · a hut that is damaged but stands is no cause when he falls`() {
        for (hut in listOf(249.0, 0.5)) assertEquals(1, lost(hut = hut) { it.shot() }.loss!!.causes.size)
    }

    @Test
    fun `Loss · his fall comes before the hut also when nobody recorded how he fell`() {
        val causes = lost(hut = 0.0) { it.soldier.hp = 0.0 }.loss!!.causes
        assertEquals(listOf(LossCause.SoldierFell(AT, null, null), LossCause.PostFell(Post(90, "Hut", 0.0, 250.0))), causes)
    }

    @Test
    fun `Loss retry · a burnt hut offers the same choices as his fall`() {
        for (difficulty in Difficulty.entries) {
            val world = chowki7().start(seed = 7, Options(difficulty)).also { it.status = Status.LOST }
            assertEquals(100.0, world.soldier.hp)
            val offered = if (difficulty == Difficulty.SHERDIL) listOf(Word.RESTART) else listOf(Word.RETRY, Word.RESTART)
            assertEquals(offered, world.lossChoices(), "$difficulty")
        }
    }

    @Test
    fun `Loss retry · a loss right after starting over leads to the new beginning, not to the last step of the old night`() {
        val old = Attempt(chowki7(), Rules.BASE, seed = 7)
        val beginning = old.world.fingerprint()
        old.world.soldier.pos = ARMOURY
        old.step(Input(holdFire = true))
        assertEquals("chowki7_plant", Night.of(old.world).step?.id)
        val over = old.startOver()
        applyHit(over.world, Hit(over.world.soldier.id, 1000.0, Cause.BLAST, over.world.soldier.pos, by = null))
        over.step(Input(holdFire = true))
        over.retry()
        assertEquals(1 to beginning, over.run to over.world.fingerprint())
    }
}
