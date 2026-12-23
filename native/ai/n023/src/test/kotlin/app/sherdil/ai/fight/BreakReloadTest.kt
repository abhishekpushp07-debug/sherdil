package app.sherdil.ai.fight

import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.*
import kotlin.math.*
import kotlin.test.*

class BreakReloadTest {
    private val rules = Rules.BASE.withFighting()
    private fun Rng.inside(w: Double, h: Double) = Vec2(between(1.0, w - 1), between(1.0, h - 1))
    @Suppress("UNCHECKED_CAST") private fun <T> Fighting.field(n: String) = Fighting::class.java.getDeclaredField(n).also { it.isAccessible = true }.get(this) as T

    private fun battle(seed: Long): Scenario {
        val r = Rng(seed * 31 + 7); val cover = mutableListOf<ScenarioCover>(); val at = Vec2(25.0, 40.0)
        while (cover.size < 14) { val p = r.inside(44.0, 44.0); val k = r.pick(CoverKind.entries)
            val s = if (k == CoverKind.BOULDER || k == CoverKind.TREE || k == CoverKind.ROCK) Shape.Circle(p.x + 2, p.y + 2, r.between(.3, 1.4)) else if (r.next() < .5) Shape.Box(p.x, p.y, r.between(1.0, 5.0), r.between(.2, 1.0)) else Shape.Box(p.x, p.y, r.between(.2, 1.0), r.between(1.0, 5.0))
            if (s.gapTo(at) > .5) cover += ScenarioCover(k, s) }
        return Scenario("r$seed", Size(50.0, 50.0), at, cover, foes = List(6) { ScenarioFoe(100L + it, FoeKind.entries[((seed * 5 + it) % FoeKind.entries.size).toInt()], generateSequence { r.inside(50.0, 34.0) }.first { q -> cover.all { c -> c.shape.gapTo(q) > .5 } }) })
    }

    private class T { var empty = -1L; var done = 0; var noises = 0; var idle = 0; var log = ArrayDeque<String>() }

    /** Which disturbances: 0 none, 1 cover, 2 busy, 3 orders and flanks, 4 loses him, 5 far, 6 all. */
    private fun play(what: Int, seeds: LongRange, ticks: Int, weapons: List<Weapon>?): Map<String, Pair<Int, String>> {
        val bad = sortedMapOf<String, Pair<Int, String>>(); var reloads = 0; val by = sortedMapOf<String, Int>()
        for (seed in seeds) {
            val w = battle(seed).world(seed, Options(Difficulty.entries[(seed % 4).toInt()])); val r = Rng(seed + 900); val home = w.soldier.pos
            rules.step(w, Input(holdFire = true)); val f = Fighting.attach(w); val guns = f.field<MutableMap<Long, Gun>>("guns"); val left = f.field<Map<Long, Int>>("reloads")
            if (weapons != null) for ((i, foe) in w.foes.withIndex()) guns[foe.id] = w.newGun(weapons[((seed + i) % weapons.size).toInt()])
            for (foe in w.foes) Force.combat(w, foe, w.soldier.pos)
            val track = w.foes.associate { it.id to T() }; var away = 0
            fun fail(k: String, foe: Foe) { val o = bad[k]; bad[k] = (o?.first ?: 0) + 1 to (o?.second ?: "seed $seed tick ${w.tick} foe ${foe.id} ${foe.kind} ${guns[foe.id]?.weapon} ${w.options.difficulty} plan ${f[foe].plan} at ${foe.pos} last ${track[foe.id]!!.log.takeLast(4)}") }
            repeat(ticks) {
                w.soldier.hp = 1e6; w.status = Status.PLAYING
                fun on(k: Int, odds: Double) = (what == k || what == 6) && r.next() < odds
                if (on(1, .01) && w.cover.isNotEmpty()) w.removeCover(r.pick(w.cover).id)
                if (on(1, .012)) { val p = r.inside(44.0, 44.0); val s = Shape.Box(p.x, p.y, r.between(.5, 4.0), r.between(.3, 1.0)); if (w.foes.all { s.gapTo(it.pos) > .4 } && s.gapTo(w.soldier.pos) > .5 && w.cover.size < 24) w.addCover(r.pick(listOf(CoverKind.SANDBAG_WALL, CoverKind.CRATE, CoverKind.STONE_WALL_HIGH)), s) }
                for (foe in w.foes) { val fr = f[foe]; if (fr.plan == null) continue
                    if (on(2, .03)) fr.busy = true
                    if (on(3, .01)) coverSpots(w, foe, w.soldier.pos).let { l -> if (l.isNotEmpty()) { fr.spot = r.pick(l); track[foe.id]!!.log += "order@${w.tick}" } }
                    if (on(3, .005)) fr.holds = !fr.holds
                    if (on(3, .003)) fireBlind(w, foe) }
                if (away == 0 && on(4, .003)) { away = 30 + (r.next() * 400).toInt(); w.soldier.pos = Vec2(1.0, 49.0) } else if (away > 0 && --away == 0) { w.soldier.pos = home; for (foe in w.foes) if (r.next() < .7) Force.combat(w, foe, home) }
                if (away == 0 && w.tick % 90 == 0L) for (foe in w.foes) if (mindOf(w, foe).state !is State.Combat) Force.combat(w, foe, w.soldier.pos)
                if (on(5, .01)) f.keepOnly(w, w.foes.filter { r.next() < .5 }.map { it.id }.toSet())
                val was = w.foes.associate { it.id to Triple(guns[it.id]?.rounds, left[it.id], f[it].busy) }
                val copy = if (r.next() < .01) w.copy() else null
                rules.step(w, Input(holdFire = true))
                if (copy != null) { rules.step(copy, Input(holdFire = true)); if (copy.fingerprint() != w.fingerprint()) fail("copy differs", w.foes[0]) }
                for (foe in w.foes) { val t = track[foe.id]!!; val gun = guns[foe.id] ?: continue; val (rounds, before, busy) = was[foe.id]!!; if (rounds == null) continue
                    val shots = w.events.count { it is Event.Shot && it.who == foe.id }; val now = left[foe.id]; val p = f[foe].plan; val s = w.soldier
                    val need = (gun.weapon.reload * (if (gun.weapon.feed == Feed.PER_ROUND) gun.weapon.magazine else 1) * 30 - 1e-6).let { ceil(it).toInt() }.let { if (gun.weapon.feed == Feed.PER_ROUND) reloadTicks(gun.weapon) * gun.weapon.magazine else it }
                    val filled = gun.rounds > rounds; val worked = before != now || filled
                    if (gun.rounds != rounds - shots && !filled) fail("rounds and shots differ", foe)
                    if (filled && rounds != 0) fail("fills a gun that is not empty", foe)
                    if (filled && gun.rounds != gun.weapon.magazine) fail("fills it only in part", foe)
                    if (shots > 0 && before != null) fail("fires with a reload open", foe)
                    if (shots > rounds) fail("fires more than he has", foe)
                    if (gun.rounds == 0 && t.empty < 0) { t.empty = w.tick; t.done = 0; t.noises = 0; t.idle = 0 }
                    val noise = w.events.count { it is Event.Noise && it.who == foe.id && it.radius == 5.0 }; t.noises += noise
                    if (worked) { t.done++; t.idle = 0
                        if (busy) fail("reloads with busy hands", foe)
                        if (!filled) { if (foe.stance != Stance.CROUCH) fail("reloads standing", foe); if (foe.aiming) fail("reloads aiming", foe); if (foe.posture == Posture.PEEK) fail("reloads in PEEK", foe)
                            if (foe.velocity != Vec2(0.0, 0.0) && p?.spot == null) fail("reloads while he moves", foe)
                            if (p?.spot != null && lineOfSight(w, s.pos, s.eyes, foe.pos, foe.eyes)) fail("in view: " + (if (w.cover.none { it.id == p.spot!!.cover }) "piece gone" else if (mindOf(w, foe).state.let { (it as? State.Combat)?.lastKnown ?: (it as? State.Lost)?.lastKnown }?.let { k -> lineOfSight(w, k, 1.6, foe.pos, foe.eyes) } == true) "piece there, open to lastKnown too" else "piece there, hidden from lastKnown"), foe) }
                        if (p == null || p.step == Step.RUN || !filled && p.step in setOf(Step.TELL, Step.FIRE)) fail("reloads in ${p?.step}", foe) }
                    else if (gun.rounds == 0 && p != null && !busy) { if (++t.idle == 900) fail("empty and no reload for 30 s, step ${p.step}", foe) }
                    if (gun.rounds == 0 && p?.step in setOf(Step.LOOK, Step.TELL)) { fail("up with an empty gun ${p?.step}", foe) }
                    if (rounds == 0 && w.events.any { it is Tell && it.who == foe.id && it.act == Act.SHOT } && !filled) fail("warns with an empty gun", foe)
                    if (filled) { reloads++; by.merge("${gun.weapon} ${w.options.difficulty}", 1, Int::plus); if (t.done < need) fail("shorter than the reload: ${gun.weapon} ${t.done} of $need", foe); if (t.done > need) fail("longer than the reload: ${gun.weapon} ${t.done} of $need", foe)
                        if (t.noises != 1) fail("${t.noises} noises in one reload", foe); t.empty = -1 } }
                w.problem()?.let { fail("problem $it", w.foes[0]) }
            }
        }

        return bad
    }
    private val all = Weapon.entries.filter { it.firstMode != null }
    @Test fun `short battle for mutations`() { assertEquals(emptyMap(), play(6, 1L..12L, 3000, all).filterKeys { !it.startsWith("in view: piece there, hidden") || it.startsWith("up with an") }) }
}
