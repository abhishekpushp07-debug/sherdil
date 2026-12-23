package app.sherdil.ai.fight

import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.CoverKind
import app.sherdil.rules.Event
import app.sherdil.rules.Feed
import app.sherdil.rules.Foe
import app.sherdil.rules.FoeKind
import app.sherdil.rules.Gun
import app.sherdil.rules.Input
import app.sherdil.rules.Rng
import app.sherdil.rules.Rules
import app.sherdil.rules.Scenario
import app.sherdil.rules.ScenarioCover
import app.sherdil.rules.ScenarioFoe
import app.sherdil.rules.Shape
import app.sherdil.rules.Size
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.fingerprint
import app.sherdil.save.Place
import app.sherdil.save.Records
import app.sherdil.save.SAMPLE
import app.sherdil.save.sampleWorld
import app.sherdil.save.saveAndOpen
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Counts every round of every foe through many disturbed fights. Magazines are endless, so a finished reload is the only source. */
class FoeAmmoTest {
    private val rules = Rules.BASE.withFighting()
    private val counts = sortedMapOf<String, Int>()
    private fun count(what: String, n: Int = 1) { counts[what] = (counts[what] ?: 0) + n }

    private fun part(world: World) = Fighting.attach(world)
    private fun throughBytes(part: Fighting) = Records(1, { Place(SAMPLE) }, listOf(FightingCodec))
        .saveAndOpen(sampleWorld().also { it.parts[PART] = part }).parts.getValue(PART)

    private val usable = Weapon.entries.filter { it.rpm > 0.0 }
    private fun ticks(weapon: Weapon) = ((if (weapon.feed == Feed.PER_ROUND) weapon.reload * weapon.magazine else weapon.reload) * 30).roundToInt()

    /** Every foe's gun and every gun on the ground, with its rounds. No serial may turn up twice, the soldier's included. */
    private fun guns(world: World): Map<Long, Int> {
        val all = part(world).guns.values + world.items.mapNotNull { it.gun }
        val his = app.sherdil.rules.Slot.entries.mapNotNull { world.soldier[it] }
        val serials = (all + his).map { it.serial }
        assertEquals(serials.size, serials.toSet().size, "A gun is in two places")
        return all.associate { it.serial to it.rounds }
    }

    private fun fight(seed: Long) {
        val rng = Rng(seed * 7919 + 1)
        val kinds = FoeKind.entries
        var world = Scenario(
            "audit", Size(60.0, 60.0), Vec2(30.0, 24.0),
            cover = List(7) { ScenarioCover(listOf(CoverKind.SANDBAG_WALL, CoverKind.CRATE, CoverKind.STONE_WALL_HIGH)[it % 3], Shape.Box(9.0 + 6 * it, 33.0 + 3 * (it % 3), 2.5, 0.8)) },
            foes = List(5) { ScenarioFoe(100L + it, kinds[((seed + it * 5) % kinds.size).toInt()], Vec2(14.0 + 8 * it, 42.0)) },
        ).world(seed)
        val soldierFires = seed % 3 == 0L
        val ids = world.foes.map { it.id }
        for (id in ids) {
            val foe = world.foe(id)!!
            if (rng.next() < 0.5) {
                takeGun(world, foe)
                val weapon = usable[(rng.next() * usable.size).toInt()]
                assertTrue(giveGun(world, foe, world.newGun(weapon, (rng.next() * (weapon.magazine + 2)).toInt())))
                count("odd guns")
            } else part(world).gunOf(world, foe)
        }
        val start = guns(world)
        val shots = hashMapOf<Long, Int>()
        val loaded = hashMapOf<Long, Int>()
        val worked = hashMapOf<Long, Int>()
        repeat(1500) {
            world.soldier.hp = 1e6
            // Whatever other phases or the player may do to a man between two ticks.
            val foe = world.foe(ids[(rng.next() * ids.size).toInt()])!!
            val fighting = part(world)
            val midReload = foe.id in fighting.reloads
            when (val dice = rng.next()) {
                in 0.0..0.02 -> { fighterOf(world, foe).busy = true; if (midReload) count("busy in a reload") }
                in 0.02..0.03 -> { fighting.standDown(foe); if (midReload) count("stood down in a reload") }
                in 0.03..0.035 -> { mindOf(world, foe).out = !mindOf(world, foe).out; if (midReload) count("left in a reload") }
                in 0.035..0.04 -> Senses.of(world)[foe].let { it.far = !it.far }
                in 0.04..0.06 -> if (fireBlind(world, foe)) count("blind orders")
                in 0.06..0.065 -> fighterOf(world, foe).holds = dice < 0.0625
                in 0.065..0.075 -> world.soldier.pos = Vec2(rng.between(5.0, 55.0), rng.between(3.0, 28.0))
                in 0.075..0.0755 -> world.cover.firstOrNull()?.let { world.removeCover(it.id) }
                in 0.0755..0.0765 -> { foe.hp = 0.0; if (midReload) count("dead in a reload") }
                in 0.0765..0.0775 -> { foe.surrendered = true; if (midReload) count("gave up in a reload") }
                in 0.0775..0.09 -> {
                    val before = fighting.guns[foe.id]?.rounds
                    val gun = takeGun(world, foe)
                    if (gun != null) {
                        assertEquals(before, gun.rounds, "He hands over what he had")
                        assertEquals(null, takeGun(world, foe))
                        if (midReload) count("disarmed in a reload")
                        if (foe.hp <= 0.0) count("taken from the dead")
                        worked -= gun.serial
                        world.addItem(gun.weapon.id, foe.pos, gun = gun)
                    }
                }
                in 0.09..0.13 -> world.items.firstOrNull { it.gun != null }?.let { item ->
                    if (giveGun(world, foe, item.gun!!)) { world.items -= item; count("armed again") }
                }
                in 0.13..0.135 -> { world = world.copy(); count("copies") }
                in 0.135..0.1375 -> {
                    val print = world.fingerprint()
                    world.parts[PART] = throughBytes(part(world))
                    assertEquals(print, world.fingerprint())
                    count("saves")
                }
                else -> {}
            }
            val before = guns(world)
            val able = world.foes.filter { it.hp > 0.0 && !it.surrendered && !mindOf(world, it).out && !Senses.of(world)[it].far && it.id !in part(world).unarmed }.map { it.id }.toSet()
            val holder: Map<Long, Long> = part(world).guns.entries.associate { (id, gun) -> gun.serial to id }
            val reloads = part(world).reloads.toMap()
            val tick = world.tick
            rules.step(world, Input(holdFire = !soldierFires))
            assertEquals(tick + 1, world.tick, "Time stands still")
            val after = guns(world)
            assertEquals(before.keys, after.keys, "No gun comes or goes")
            for ((serial, had) in before) {
                val id = holder[serial]
                val fired = world.events.count { it is Event.Shot && it.who == id }
                val has = after.getValue(serial)
                val where = "Seed $seed, tick $tick, foe $id"
                if (id !in able) {
                    assertEquals(0, fired, "$where: he fires")
                    assertEquals(had, has, "$where: rounds change")
                    if (id != null) assertEquals(reloads[id], part(world).reloads[id], "$where: he reloads")
                    continue
                }
                val gun = part(world).guns.getValue(id!!)
                assertTrue(world.events.none { it is Event.Shot && it.who == id && it.weapon != gun.weapon })
                assertTrue(fired <= had, "$where: $fired rounds out of $had")
                if (fired > 1) count("ticks with two rounds")
                if (fired > 0 && has == 0) count("ran dry")
                if (world.events.any { it is BlindShot && it.who == id }) count("blind rounds")
                val now = part(world).reloads[id]
                if (now != null || id in reloads && has > had) worked[serial] = (worked[serial] ?: 0) + if (now != reloads[id]) 1 else 0
                if (has > had) {
                    assertEquals(0 to 0, had to fired, "$where: a reload with rounds left")
                    assertEquals(gun.weapon.magazine, has)
                    assertEquals(ticks(gun.weapon), worked.remove(serial), "$where: ticks of work, ${gun.weapon}")
                    loaded[serial] = (loaded[serial] ?: 0) + has
                    count("reloads")
                    count("reloads ${gun.weapon}")
                } else assertEquals(had - fired, has, "$where: lost or invented")
                assertTrue((fighterOf(world, world.foe(id)!!).plan?.fired ?: 0) <= gun.weapon.burstRounds, "$where: a long burst")
                shots[serial] = (shots[serial] ?: 0) + fired
            }
            count("deaths in a fight", able.count { world.foe(it)!!.hp <= 0.0 })
        }
        val end = guns(world)
        for ((serial, had) in start) {
            assertEquals(had + (loaded[serial] ?: 0), (shots[serial] ?: 0) + end.getValue(serial), "Seed $seed, gun $serial")
            count("guns balanced")
        }
        count("rounds fired", shots.values.sum())
        count("rounds loaded", loaded.values.sum())
        count("ticks", 1500)
    }

    @Test
    fun `Combat · no foe loses or invents a round`() {
        for (seed in 1L..400L) fight(seed)
        for (what in listOf("busy in a reload", "dead in a reload", "gave up in a reload", "disarmed in a reload", "taken from the dead", "blind rounds", "ran dry", "saves"))
            assertTrue((counts[what] ?: 0) >= 5, "$what: ${counts[what]}")
    }
}
