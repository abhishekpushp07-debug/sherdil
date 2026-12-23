package app.sherdil.save

import app.sherdil.rules.Action
import app.sherdil.rules.ArmourLevel
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Difficulty
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Guard
import app.sherdil.rules.ITEM_ROWS
import app.sherdil.rules.Input
import app.sherdil.rules.Kit
import app.sherdil.rules.Options
import app.sherdil.rules.Pilot
import app.sherdil.rules.Player
import app.sherdil.rules.Routine
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCivilian
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Stage
import app.sherdil.rules.Status
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.addToBag
import app.sherdil.rules.damageCover
import app.sherdil.rules.fingerprint
import app.sherdil.rules.guard
import app.sherdil.rules.heal
import app.sherdil.rules.length
import app.sherdil.rules.minus
import app.sherdil.rules.offeredItem
import app.sherdil.rules.randomPilot
import app.sherdil.rules.shootAt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/** Play in which everything a record holds really changes: he wears, packs, ducks, holds, rolls and is shot at. */
class WildTest {
    private val yard = Scenario(
        id = "wild", size = Size(24.0, 24.0), soldier = Vec2(12.0, 12.0), kit = Kit(vest = ArmourLevel.ONE, helmet = ArmourLevel.TWO),
        civilians = listOf(ScenarioCivilian(1, Vec2(13.0, 4.0)), ScenarioCivilian(2, Vec2(4.0, 13.0))),
        cover = listOf(
            ScenarioCover(CoverKind.HUT_WALL, Shape.Box(10.0, 9.0, 1.2, 0.3)), ScenarioCover(CoverKind.CRATE, Shape.Box(14.0, 12.0, 1.0, 1.0)),
            ScenarioCover(CoverKind.entries.last(), Shape.Circle(9.0, 15.0, 0.6)),
        ),
        foes = listOf(ScenarioFoe(20, FoeKind.BHAARI, Vec2(5.0, 5.0)), ScenarioFoe(21, FoeKind.NISHANCHI, Vec2(20.0, 20.0), Routine.Patrol(listOf(Vec2(20.0, 20.0), Vec2(23.0, 20.0))))),
    )

    /** Stands in for the phases that are not joined yet. It uses nothing but the world, so a resumed run gets the same. */
    private fun life(world: World) {
        val man = world.soldier
        val now = world.tick
        fun pick(count: Int, salt: Long) = Math.floorMod((now + salt) * 7919 + salt * 31 + world.seed * 104_729, count.toLong()).toInt()
        if (now % 11 == 0L) world.foes.getOrNull(pick(maxOf(1, world.foes.size), 1))?.let { shootAt(world, it, Weapon.entries[1 + pick(if (world.seed % 4 == 0L) 9 else 2, 2)], man, 0.4) }
        // In every fourth run he is left hurt, so that he has something to heal himself.
        if (world.seed % 4 == 0L) heal(man, 5.0, 60.0) else heal(man, 90.0, Player.HP)
        if (now == 0L) addToBag(man, "bandage", 5)
        if (now % 23 == 0L && world.items.size < 40) {
            val row = ITEM_ROWS[pick(ITEM_ROWS.size, 3)]
            val at = Vec2(man.pos.x.coerceIn(1.0, 23.0), man.pos.y.coerceIn(1.0, 23.0))
            val weapon = Weapon.entries.find { it.id == row.id && it.modes.isNotEmpty() }
            val gun = weapon?.let { world.newGun(it, pick(it.magazine + 1, 4)) }?.also { if (pick(2, 15) == 0) it.ammoType = "ap"; it.attachments = listOf("att_reddot", "att_bipod").drop(pick(3, 5)) }
            world.addItem(row.id, at, count = if (row.wear != null || gun != null) 1 else 1 + pick(row.stack, 6), gun = gun, left = row.durability?.let { it * (1 + pick(10, 7)) / 10 })
        }
        if (now % 90 == 0L && world.foes.count { it.hp > 0 } < 4) world.addFoe(FoeKind.entries[pick(FoeKind.entries.size, 8)], Vec2(1.0 + pick(22, 9), 1.0 + pick(5, 10)))
        if (now % 150 == 0L && world.cover.size < 8) world.addCover(CoverKind.entries[pick(CoverKind.entries.size, 11)], Shape.Box(2.0 + pick(18, 12), 16.0 + pick(6, 13), 0.7, 0.7))
        if (now % 40 == 0L) world.cover.getOrNull(pick(maxOf(1, world.cover.size), 14))?.let { damageCover(world, it.id, 60.0) }
        when (val action = man.action) {
            null -> if (now % 30 == 0L) man.action = if (world.controls.roll) Action.Roll(man.heading, 12) else if (world.controls.climb) Action.Climb(25) else null
            is Action.Roll -> man.action = if (action.ticksLeft > 1) action.copy(ticksLeft = action.ticksLeft - 1) else null
            is Action.Climb -> man.action = if (action.ticksLeft > 1) action.copy(ticksLeft = action.ticksLeft - 1) else null
            else -> {}
        }
    }

    private val rules = Rules.BASE.with(Stage.ITEMS, ::life)

    /** Quick hands: a new wish every few ticks, and mostly for something that is really there. */
    private fun wild(seed: Long): Pilot {
        val rng = kotlin.random.Random(seed)
        val base = randomPilot(seed)
        var left = 0
        var input = Input()
        return { world ->
            if (left-- <= 0) {
                left = rng.nextInt(1, 30)
                val goal = if (rng.nextInt(3) == 0) world.cover.randomOrNull(rng)?.shape?.let { if (it is Shape.Box) Vec2(it.x + it.w / 2, it.y + it.h / 2) else (it as Shape.Circle).let { c -> Vec2(c.x, c.y) } } else null
                val way = goal?.minus(world.soldier.pos)
                val wish = base(world)
                val still = rng.nextInt(3) == 0
                input = wish.copy(
                    mx = way?.x ?: if (still) 0.0 else rng.nextDouble(-1.0, 1.0), my = way?.y ?: if (still) 0.0 else rng.nextDouble(-1.0, 1.0),
                    aad = rng.nextInt(5) > 1, take = if (rng.nextBoolean()) offeredItem(world)?.id else null, tie = rng.nextInt(5) == 0, reload = rng.nextInt(4) == 0,
                    holdFire = rng.nextInt(4) == 0, roll = rng.nextInt(5) == 0, climb = rng.nextInt(5) == 0, drop = rng.nextInt(12) == 0,
                    dropPack = if (rng.nextInt(4) == 0) wish.dropPack else null,
                )
            }
            input
        }
    }

    @Test
    fun `Play · with all he can wear, carry and hide behind, every tick can be saved and a reopened run stays the same`() {
        val records = Records(RULES, { Place(yard) })
        val seen = sortedSetOf<String>()
        // In the last two he heals himself and leans out from behind high cover, which few runs show.
        for (seed in (1L..16) + 28L + 29L) {
            val pilot = wild(seed)
            val live = yard.world(seed, Options(Difficulty.entries[(seed % 3).toInt()], autoReload = seed % 2 == 0L, autoSidearm = seed % 3 == 0L))
            var resumed = live.copy()
            while (live.tick < 1_800) {
                val input = pilot(live)
                rules.step(live, input)
                rules.step(resumed, input)
                assertEquals(live.events, resumed.events, "seed $seed, tick ${live.tick}")
                assertEquals(live.fingerprint(), resumed.fingerprint(), "seed $seed, tick ${live.tick}")
                if (live.status != Status.PLAYING) break
                val captured = assertIs<Capture>(records.capture(live, 1, 1), "seed $seed, tick ${live.tick}")
                if (live.tick % 5 == 0L) resumed = records.opened(records.write(captured)).world
                if (live.tick % 25 == 0L) assertSameWorld(live, resumed)
                seen += live.shows()
            }
        }
        assertEquals(emptySet(), EVERYTHING - seen, "Never happened, so nothing was proved about it")
    }

    private val EVERYTHING = setOf(
        "vest", "helmet", "pack", "bag", "ducked", "peeking", "lean", "mark", "holding", "roll", "climb", "reload", "ammo type", "attachments", "warned", "held",
        "blind", "tie", "dropPack", "heal",
    )

    private fun World.shows(): Set<String> = with(soldier) {
        listOf(
            "vest" to (vest != null), "helmet" to (helmet != null), "pack" to (pack > 0), "bag" to (bag.size > 2),
            "ducked" to (guard == Guard.DUCKED), "peeking" to (guard == Guard.PEEKING), "lean" to ((shelter?.lean?.length ?: 0.0) > 0.1), "mark" to (shelter?.mark != null),
            "holding" to (holding != null), "roll" to (action is Action.Roll), "climb" to (action is Action.Climb), "heal" to (action is Action.Heal), "reload" to (action is Action.Reload),
            "ammo type" to (gun?.ammoType != null), "attachments" to (gun?.attachments.orEmpty().isNotEmpty()), "warned" to (gun?.warned == true),
            "held" to items.any { it.held }, "blind" to lastControls.blind, "tie" to lastControls.tie, "dropPack" to (lastControls.dropPack != null),
        ).filter { it.second }.map { it.first }.toSet()
    }
}
