package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Tell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.Cause
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Event
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Input
import app.sherdil.rules.Options
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stance
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.between
import app.sherdil.rules.bulletPath
import app.sherdil.rules.forward
import app.sherdil.rules.headingOf
import app.sherdil.rules.insideArc
import app.sherdil.rules.lineOfSight
import app.sherdil.rules.minus
import app.sherdil.rules.plus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** What holds for every round and every warning, whatever the fight looks like. */
class RoundsTest {
    private val rules = Rules.BASE.withFighting()
    private val kinds = listOf(FoeKind.BANDOOKCHI, FoeKind.MACHINEGUN, FoeKind.DHAAVA, FoeKind.TOPWALA, FoeKind.SARDAR)

    /** Six men round a soldier who runs, ducks and lies, with cover of every kind between them. */
    private fun fight(seed: Long): World {
        val rng = Rng(seed)
        val soldier = Vec2(30.0, 30.0)
        val all = listOf(CoverKind.SANDBAG_WALL, CoverKind.STONE_WALL_LOW, CoverKind.STONE_WALL_HIGH, CoverKind.CRATE, CoverKind.TREE)
        val cover = List(14) {
            val at = soldier + forward(rng.between(0.0, 2 * PI)) * rng.between(4.0, 24.0)
            ScenarioCover(all[(rng.next() * all.size).toInt()], Shape.Box(at.x, at.y, rng.between(0.8, 3.0), rng.between(0.4, 1.0)))
        }
        val foes = List(6) { ScenarioFoe(100L + it, kinds[(rng.next() * kinds.size).toInt()], soldier + forward(rng.between(0.0, 2 * PI)) * rng.between(14.0, 28.0)) }
        return Scenario("rounds", Size(60.0, 60.0), soldier, cover, foes = foes).world(seed, Options(Difficulty.SHERDIL))
    }

    private fun World.play(each: () -> Unit) = repeat(40 * 30) {
        soldier.hp = 1e6
        val turn = tick / 45
        rules.step(this, Input(mx = if (turn % 4 == 0L) 1.0 else if (turn % 4 == 2L) -1.0 else 0.0, aad = turn % 3 == 1L, holdFire = true))
        each()
    }

    @Test
    fun `Combat · no sight and no stone, no hit`() {
        var aimed = 0
        var blind = 0
        var hits = 0
        for (seed in 1L..20L) {
            val world = fight(seed)
            world.play {
                for ((index, shot) in world.events.withIndex()) {
                    if (shot !is Event.Shot || shot.target != world.soldier.id) continue
                    val foe = world.foe(shot.who) ?: continue
                    if (world.events.getOrNull(index + 1) is BlindShot) {
                        blind++
                        continue
                    }
                    aimed++
                    assertTrue(lineOfSight(world, foe, world.soldier), "$seed: ${foe.id} fires in tick ${world.tick} and does not see him")
                }
                for (hit in world.events) if (hit is Event.Hit && hit.target == world.soldier.id && hit.cause == Cause.BULLET) {
                    val foe = world.foe(checkNotNull(hit.who)) ?: continue
                    hits++
                    val stop = bulletPath(world, foe, world.soldier, checkNotNull(hit.weapon).penetration).stoppedBy
                    assertEquals(null, stop?.kind, "$seed: ${foe.id} hits him in tick ${world.tick} through this")
                }
            }
        }
        println("ROUNDS aimed $aimed, blind $blind, hits $hits")
        assertTrue(aimed > 300 && blind > 30 && hits > 100, "aimed $aimed, blind $blind, hits $hits")
    }

    @Test
    fun `Combat · the first round that hurts always follows its warning`() {
        var first = 0
        for (seed in 1L..20L) {
            val world = fight(seed)
            val told = mutableMapOf<Long, Pair<Long, Int>>()
            val last = mutableMapOf<Long, Long>()
            world.play {
                for (event in world.events) when (event) {
                    is Tell -> if (event.act == Act.SHOT) told[event.who] = world.tick to (event.seconds * 30).roundToInt()
                    is Event.Shot -> {
                        // Two rounds of one burst are less than a second apart.
                        if (last[event.who].let { it == null || world.tick - it > 30 }) {
                            first++
                            val (start, length) = checkNotNull(told.remove(event.who)) { "$seed: ${event.who} fires in tick ${world.tick} without a warning" }
                            val since = (world.tick - start).toInt()
                            assertTrue(length >= 15)
                            assertTrue(since in length..length + 2, "$seed: ${event.who} fires in tick ${world.tick}, $since ticks after his warning")
                        }
                        last[event.who] = world.tick
                    }
                    is Event.Hit -> if (event.target == world.soldier.id && event.cause == Cause.BULLET) assertEquals(world.tick, last[event.who], "$seed: a hit without a shot")
                    else -> {}
                }
            }
        }
        println("ROUNDS first rounds of a burst $first")
        assertTrue(first > 200, "Only $first bursts")
    }

    /** One man ducks behind sandbags and another fires at him from eight metres. Answers the damage, or null if he is not hurt. */
    private fun shoot(degrees: Int, atFoe: Boolean): Pair<Double?, Boolean> {
        val behind = Vec2(30.0, 31.1)
        val from = behind + forward(headingOf(Vec2(0.0, -1.0)) + degrees * PI / 180) * 8.0
        val world = Scenario(
            "arc", Size(60.0, 60.0), if (atFoe) from else behind,
            listOf(ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(29.4, 30.0, 1.2, 0.7))),
            foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, if (atFoe) behind else from)),
        ).world(1)
        val foe = world.foes[0]
        // The soldier uses cover once he ducks.
        if (!atFoe) {
            repeat(20) { Rules.BASE.step(world, Input(aad = true, holdFire = true)) }
            // He has leaned against it, so the other man stands at this angle from where he is now.
            foe.pos = world.soldier.pos + (from - behind)
        }
        val (shooter, target) = if (atFoe) world.soldier to foe else foe to world.soldier
        target.stance = Stance.CROUCH
        foe.hp = 1e6
        world.soldier.hp = 1e6
        world.events.clear()
        shootAt(world, shooter, FoeKind.BANDOOKCHI.weapon, target, 1.0, world.newGun(FoeKind.BANDOOKCHI.weapon))
        val hit = world.events.filterIsInstance<Event.Hit>().singleOrNull()
        return hit?.let { if (it.head) it.damage / 2 else it.damage } to insideArc(world, target, shooter.pos)
    }

    @Test
    fun `Combat · side and rear shots do full damage`() {
        for (atFoe in listOf(true, false)) {
            val open = checkNotNull(shoot(180, atFoe).first)
            for (degrees in -180..175 step 5) {
                val (damage, inside) = shoot(degrees, atFoe)
                val name = "$degrees degrees, at a foe $atFoe"
                assertEquals(abs(turn(0.0, degrees * PI / 180)) <= PI / 3 + 1e-9, inside, name)
                // Only the front of the cover saves him, and it stops the whole round.
                if (!inside) assertEquals(open, damage, name)
                if (abs(degrees) <= 45) assertEquals(null, damage, name)
            }
        }
    }

    @Test
    fun `Combat · a man with a clear eye and a blocked muzzle waits`() {
        for (wall in listOf(true, false)) {
            // Low stone 8 m before him. He looks over it at someone who lies 20 m away, but his rifle points into it.
            val world = Scenario(
                "muzzle", Size(60.0, 60.0), Vec2(30.0, 20.0),
                if (wall) listOf(ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(5.0, 31.9, 50.0, 0.2))) else emptyList(),
                foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(30.0, 40.0))),
            ).world(1)
            val foe = world.foes[0]
            var clear = 0
            repeat(3 * 30) {
                world.soldier.stance = Stance.PRONE
                rules.step(world, Input(holdFire = true))
                // Wherever he has gone, he stands here for a moment and looks.
                foe.pos = Vec2(30.0, 40.0)
                foe.stance = Stance.STAND
                if (!Senses.of(world)[foe].seesNow || !lineOfSight(world, foe, world.soldier)) return@repeat
                clear++
                val chance = shotChance(world, foe, world.newGun(foe.kind.weapon))
                assertEquals(!wall, chance > 0.0, "Wall $wall: $chance")
            }
            assertTrue(clear > 20, "Wall $wall: he sees him in $clear ticks")
        }
    }
}
