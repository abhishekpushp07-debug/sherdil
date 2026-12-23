package app.sherdil.ai.senses

import app.sherdil.rules.Body
import app.sherdil.rules.Cause
import app.sherdil.rules.Cover
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Hit
import app.sherdil.rules.Input
import app.sherdil.rules.Shape
import app.sherdil.rules.Stage
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.applyHit
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.minus
import app.sherdil.rules.shootAt
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pistol of these tests carries 45 m, so nobody at 78 m can hear it. */
class FeelTest {
    /** The foe looks away from the soldier. */
    private fun behind(metres: Double, vararg cover: Cover) = duel(metres, cover = cover.toList()).also { it.foes[0].heading = 0.0 }

    private fun World.fired(chance: Double, by: (World) -> Body = { it.soldier }) = also { world ->
        GAME.with(Stage.FIRE) { shootAt(it, by(it), Weapon.PISTOL, it.foes[0], chance) }.step(world, Input())
    }

    private fun assertFeelsDirection(world: World, what: String) {
        val foe = world.foes[0]
        val felt = assertNotNull(world.sense.heard, "$what: he noticed nothing")
        assertTrue(world.sense.aware >= Notice.ALERT.aware, "$what: only ${world.sense.aware}")
        val off = abs(turn(headingOf(felt.at - foe.pos), headingOf(world.soldier.pos - foe.pos)))
        assertTrue(off <= PI / 24 + 1e-9, "$what: $off off")
        assertTrue(felt.blur > 0.0 && distance(felt.at, world.soldier.pos) > 1.0, "$what: he knows the very place, $felt")
        assertEquals(0.0, felt.radius, "$what: N022 and N023 know a felt round by this")
        assertNull(world.sense.lastSeen)
    }

    @Test
    fun `Feel · a round he cannot hear tells him the direction`() {
        assertTrue(Weapon.PISTOL.noise < 78.0)
        // At this distance the pistol has no force left, so this round falls beside him.
        assertFeelsDirection(behind(78.0).fired(chance = 0.0), "a near miss")
        val world = behind(78.0)
        GAME.with(Stage.DAMAGE) { applyHit(it, Hit(it.foes[0].id, 10.0, Cause.BULLET, it.soldier.pos, it.soldier.id, Weapon.PISTOL)) }.play(world, 1)
        assertFeelsDirection(world, "a hit")
        val asleep = behind(78.0).also { it.sense.asleep = true }
        assertFeelsDirection(asleep.fired(chance = 0.0), "a sleeper")
    }

    @Test
    fun `Feel · the direction does not tell how far the shooter is`() {
        fun place(metres: Double) = behind(metres).fired(chance = 0.0).let { assertNotNull(it.sense.heard).at - it.foes[0].pos }
        assertEquals(place(60.0), place(110.0))
        // A few degrees more or less are the same direction to him.
        val aside = behind(78.0).also { it.soldier.pos = Vec2(54.0, 250.0) }.fired(chance = 0.0)
        assertEquals(place(60.0), assertNotNull(aside.sense.heard).at - aside.foes[0].pos)
    }

    @Test
    fun `Feel · any harm tells the direction, and the place stays on the map`() {
        val world = behind(10.0).also {
            it.foes[0].pos = Vec2(50.0, 288.0)
            it.soldier.pos = Vec2(50.0, 298.0)
        }
        GAME.with(Stage.DAMAGE) { applyHit(it, Hit(it.foes[0].id, 10.0, Cause.BLADE, it.soldier.pos, it.soldier.id)) }.play(world, 1)
        val felt = assertNotNull(world.sense.heard)
        assertTrue(felt.at.y > 288.0 && felt.at.y <= 300.0, "$felt")
    }

    @Test
    fun `Feel · a man who sees him keeps what he sees`() {
        val world = duel(20.0)
        GAME.play(world, 1)
        assertTrue(world.sense.seesNow)
        GAME.with(Stage.DAMAGE) { applyHit(it, Hit(it.foes[0].id, 10.0, Cause.BLADE, it.soldier.pos, it.soldier.id)) }.play(world, 1)
        assertNull(world.sense.heard)
        assertTrue(world.sense.aware >= Notice.ALERT.aware)
    }

    @Test
    fun `Feel · hearing the gun is better than feeling the round`() {
        val world = behind(30.0).fired(chance = 0.0)
        assertEquals(Heard(world.soldier.pos, 0, Weapon.PISTOL.noise, 0.0), world.sense.heard)
    }

    @Test
    fun `Feel · rounds that are not near him or not the soldier's say nothing`() {
        val wall = Cover(50, CoverKind.BRICK_WALL, Shape.Box(40.0, 230.0, 20.0, 1.0), 1000.0)
        assertNull(behind(78.0, wall).fired(chance = 1.0).sense.heard, "a round that a wall stopped far away")

        val friendly = behind(78.0).also { it.addFoe(it.foes[0].kind, Vec2(50.0, 120.0)) }
        assertNull(friendly.fired(chance = 0.0, by = { it.foes[1] }).sense.heard, "a friend's round")

        val passing = behind(78.0).also { it.addFoe(it.foes[0].kind, Vec2(60.0, 200.0)) }.fired(chance = 0.0)
        assertNull(Senses.of(passing)[passing.foes[1]].heard, "a round 10 m beside him")

        val fall = behind(78.0)
        GAME.with(Stage.DAMAGE) { applyHit(it, Hit(it.foes[0].id, 10.0, Cause.FALL, it.foes[0].pos, by = null)) }.play(fall, 1)
        assertNull(fall.sense.heard, "a fall")
        assertTrue(fall.events.any { it is Event.Hit })
    }

    @Test
    fun `Feel · a man in the way of the round feels it too`() {
        val world = behind(78.0).also { it.addFoe(it.foes[0].kind, Vec2(51.0, 190.0)) }
        world.foes[1].heading = 0.0
        // He would hear a gun that near, so the shooter is asked to be silent.
        GAME.with(Stage.FIRE) {
            shootAt(it, it.soldier, Weapon.PISTOL, it.foes[0], chance = 0.0)
            it.events.removeAll { event -> event is Event.Noise }
        }.play(world, 1)
        assertNotNull(Senses.of(world)[world.foes[1]].heard)
    }
}
