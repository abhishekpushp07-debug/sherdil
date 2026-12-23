package app.sherdil.ai.fight

import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.*
import kotlin.math.*
import kotlin.test.*

class BreakKillTest {
    private val rules = Rules.BASE.withFighting()
    private val quiet = Input(holdFire = true)
    private val open = Vec2(30.0, 10.0)
    private val low = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(33.0, 32.0, 3.0, .8)); private val high = ScenarioCover(CoverKind.STONE_WALL_HIGH, low.shape)
    private fun man(vararg c: ScenarioCover, kind: FoeKind = FoeKind.BANDOOKCHI, level: Difficulty = Difficulty.JAWAN, seed: Long = 1, metres: Double = 25.0): World {
        val w = Scenario("k", Size(60.0, 60.0), open, c.toList(), foes = listOf(ScenarioFoe(100, kind, Vec2(30.0, 10 + metres)))).world(seed, Options(level))
        w.go(); w.foes[0].heading = headingOf(open - w.foes[0].pos); Force.combat(w, w.foes[0], open); return w }
    private fun World.go() { soldier.hp = 1e6; status = Status.PLAYING; rules.step(this, quiet) }
    private fun World.goUntil(n: Int = 900, stop: () -> Boolean) { repeat(n) { if (stop()) return; go() }; check(stop()) { "never" } }
    private val World.f get() = Fighting.attach(this)
    private val World.me get() = f[foes[0]]
    private val World.step get() = me.plan?.step
    private fun World.gun() = f.gunOf(this, foes[0])
    @Suppress("UNCHECKED_CAST") private fun <T> Fighting.raw(n: String) = Fighting::class.java.getDeclaredField(n).also { it.isAccessible = true }.get(this) as T
    private fun World.dig() = Digest().also { f.digest(it) }.value

    @Test fun `every field is in the digest and in the copy`() {
        val p = Plan(Step.DOWN, null, 1, ready = 5L); val s = Spot(1, open, open)
        val ps = listOf(p, p.copy(step = Step.LOOK), p.copy(spot = s), p.copy(ticks = 2), p.copy(unseen = 1), p.copy(seen = 1), p.copy(kept = true), p.copy(fired = 1), p.copy(blind = true), p.copy(sprayed = 1), p.copy(ready = 6))
        assertEquals(ps.size, ps.map { q -> Digest().also(q::digest).value }.toSet().size)
        val w = man(low); w.goUntil { w.events.any { it is Event.Shot } }; val g = w.gun()
        val sets = listOf<Pair<String, (World) -> Unit>>("busy" to { it.me.busy = true }, "blind" to { it.me.blind = true }, "holds" to { it.me.holds = true }, "rounds" to { it.gun().rounds-- }, "cooldown" to { it.gun().cooldown += .1 }, "bloom" to { it.gun().bloom += .1 },
            "burstShots" to { it.gun().burstShots++ }, "reloads" to { it.f.raw<MutableMap<Long, Int>>("reloads")[100] = 7 }, "reload left" to { it.f.raw<MutableMap<Long, Int>>("reloads")[100] = 6 },
            "owed" to { x -> Fighting::class.java.getDeclaredField("owed").also { it.isAccessible = true }.setInt(x.f, 77) })
        for ((n, set) in sets) { val a = w.dig(); set(w); assertNotEquals(a, w.dig(), n); assertEquals(w.dig(), w.copy().dig(), "$n in the copy") }
        assertTrue(w.copy().gun() !== g)
    }
    private fun warning(level: Difficulty) = when (level) { Difficulty.RANGROOT -> 33; Difficulty.JAWAN -> 24; Difficulty.COMMANDO -> 20; Difficulty.SHERDIL -> 18 }
    @Test fun `the first shot waits for his reaction`() {
        for (level in Difficulty.entries) for (kind in listOf(FoeKind.BANDOOKCHI, FoeKind.DHAAVA, FoeKind.NISHANCHI)) { val w = man(kind = kind, level = level); val t = w.tick; w.goUntil { w.events.any { it is Event.Shot } }
            val want = kind.react * level.reaction * 30; val fight = w.me.plan!!.ready; assertTrue(w.tick - t == max(seconds(want / 30), warning(level) + 1) + 1L, "$kind $level ${w.tick - t} $want") }
    }
    @Test fun `a new place in the fight does not make him wait again, and counts only once he is down`() {
        val w = man(low, ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(24.0, 32.0, 3.0, .8))); w.goUntil { w.step == Step.TELL }; val ready = w.me.plan!!.ready; val old = w.me.plan!!.spot
        val new = coverSpots(w, w.foes[0], open).first { it.cover != old?.cover }; w.me.spot = new; w.go(); assertEquals(Step.TELL, w.step); assertEquals(old, w.me.plan!!.spot)
        w.goUntil(30) { w.events.any { it is Event.Shot } }; assertEquals(old, w.me.plan!!.spot); w.goUntil { w.me.plan!!.spot == new }; assertEquals(ready, w.me.plan!!.ready)
        assertEquals(Posture.OPEN, w.foes[0].posture); w.goUntil { w.step == Step.DOWN }; assertEquals(new, w.me.spot)
    }
    @Test fun `walled out on his way he lets go of the place`() {
        val w = man(low); w.goUntil { w.step == Step.RUN }; val s = w.me.spot!!.at
for (b in listOf(Shape.Box(31.5, 30.0, .3, 5.3), Shape.Box(37.0, 30.0, .3, 5.3), Shape.Box(31.5, 30.0, 5.8, .3), Shape.Box(31.5, 35.0, 5.8, .3))) w.addCover(CoverKind.BRICK_WALL, b)
        val m = w.foes[0]; w.goUntil { w.step != Step.RUN }; assertNull(w.me.spot); assertNull(w.me.plan!!.spot)
    }
    @Test fun `hits follow the common chance times his skill`() {
        for ((kind, level) in listOf(FoeKind.BANDOOKCHI to Difficulty.RANGROOT, FoeKind.BANDOOKCHI to Difficulty.SHERDIL, FoeKind.DHAAVA to Difficulty.COMMANDO)) { val w = man(kind = kind, level = level, metres = 14.0); var want = 0.0; var plain = 0.0; var v = 0.0; var hits = 0; var n = 0
            repeat(if (kind == FoeKind.DHAAVA) 80000 else 30000) { val g = w.gun(); val c = hitChance(w, w.foes[0], w.soldier, g.weapon, g.bloom); val z = hitChance(w, w.foes[0], w.soldier, g.weapon, 0.0); val s = tuned(kind, level).skill; w.go()
                val k = w.events.count { it is Event.Shot }; n += k; want += k * c * s; plain += k * z * s; v += k * c * s * (1 - c * s); hits += w.events.count { it is Event.Hit }
                for (e in w.events) if (e is Event.Hit) { assertEquals(g.serial, e.gun); assertEquals(100L, e.who); assertEquals(g.weapon, e.weapon) } }
            assertTrue(abs(hits - want) < 3.5 * sqrt(v), "$kind $level $hits $want") }
    }
    @Test fun `nobody moves faster than he can`() {
        for (c in listOf(low, high)) for (k in listOf(FoeKind.BANDOOKCHI, FoeKind.BHAARI)) { val w = man(c, kind = k); val m = w.foes[0]; var peeks = 0
            repeat(1500) { val a = m.pos; val s = w.step; w.go(); val d = distance(a, m.pos); assertTrue(d <= k.speed * DT + 1e-6, "$k $s $d"); if (s != Step.RUN && w.step != Step.RUN && d > 0) { peeks++; assertTrue(m.posture != Posture.OPEN || distance(m.pos, w.me.spot!!.at) < .01) } }
            if (c === high) assertTrue(peeks > 20) }
    }
    @Test fun `each choice is paid for`() {
        val w = man(low); w.goUntil { w.me.plan != null }; assertTrue(w.f.spentLastTick >= 40)
        val v = Scenario("k", Size(60.0, 60.0), open, listOf(low, ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(28.0, 34.5, 9.0, .4))), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(33.0, 38.0)))).world(1)
        v.go(); Force.combat(v, v.foes[0], open); v.goUntil { v.me.plan != null }; assertTrue(v.f.spentLastTick > 215, "${v.f.spentLastTick}")
    }
    @Test fun `the order in the list does not matter`() {
        fun world(back: Boolean): World { val w = Scenario("k", Size(60.0, 60.0), open, listOf(low), foes = List(6) { ScenarioFoe(100L + it, FoeKind.BANDOOKCHI, Vec2(27.0 + 2.5 * it, 36.0)) }).world(1); w.go(); if (back) w.foes.reverse(); for (m in w.foes.sortedBy { it.id }) Force.combat(w, m, open); repeat(40) { w.go() }; return w }
        val a = world(false); val b = world(true); assertEquals(a.foes.associate { it.id to a.f.spotOf(it) }, b.foes.associate { it.id to b.f.spotOf(it) })
    }
    @Test fun `standing down leaves nothing behind`() {
        for (s in Step.entries) { val w = man(high); w.goUntil { w.step == s }; val m = w.foes[0]; w.me.busy = true; w.me.blind = true; w.me.route.goal = open; w.f.standDown(m)
            assertEquals(Digest().also(Fighter()::digest).value, Digest().also(w.me::digest).value, "$s"); assertEquals(false to Posture.OPEN, m.aiming to m.posture) }
    }
    @Test fun `two men have two guns and far men do not fight`() {
        val w = Scenario("k", Size(60.0, 60.0), open, emptyList(), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(28.0, 30.0)), ScenarioFoe(101, FoeKind.DHAAVA, Vec2(32.0, 30.0)))).world(1); w.go()
        assertEquals(listOf(Weapon.AK, Weapon.SMG), w.foes.map { w.f.gunOf(w, it).weapon })
    }

    private fun lost(vararg c: ScenarioCover): World { val w = man(*c, ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 50.0, 12.0, .5)), ScenarioCover(CoverKind.BRICK_WALL, Shape.Box(12.0, 50.0, .5, 10.0))); w.goUntil { w.step == Step.DOWN && w.tick > 40 }; w.soldier.pos = Vec2(3.0, 57.0); return w }
    @Test fun `a blind order is used up`() {
        val w = man(); w.goUntil { w.step == Step.DOWN }; w.me.blind = true; w.goUntil { w.step == Step.TELL }; assertEquals(false, w.me.blind)
        val v = lost(); v.goUntil { v.me.plan!!.blind }; assertEquals(false, v.me.blind); assertEquals(1, v.me.plan!!.sprayed); v.soldier.pos = open; v.goUntil { v.step == Step.TELL && !v.me.plan!!.blind }; assertEquals(0, v.me.plan!!.sprayed)
        v.goUntil { v.step == Step.DOWN }; assertEquals(false, v.me.plan!!.blind)
    }
    @Test fun `after a blind burst the mark is gone`() { val v = lost(); v.goUntil { v.me.plan!!.blind }; v.goUntil { v.step == Step.DOWN }; assertEquals(false, v.me.plan!!.blind) }
    @Test fun `he does not spray into a wall`() { val w = lost(); w.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 20.0, 60.0, 1.0)); w.goUntil { mindOf(w, w.foes[0]).state is State.Lost }; w.goUntil { w.step == Step.DOWN }; repeat(150) { w.go(); if (w.events.any { it is Tell }) assertTrue(w.events.none { it is Tell && it.act == Act.SHOT }, "${w.tick}") } }
    @Test fun `a wall in the middle of a blind burst ends it`() { val w = lost(); w.goUntil { w.events.any { it is BlindShot } }; w.addCover(CoverKind.BRICK_WALL, Shape.Box(20.0, 20.0, 20.0, 1.0)); repeat(12) { w.go(); assertTrue(w.events.none { it is Event.Shot }) } }
    @Test fun `once he sees him the burst is aimed`() { val w = lost(); w.goUntil { w.me.plan!!.blind }; w.me.plan = w.me.plan!!.copy(unseen = 0); w.soldier.pos = open + Vec2(1.5, 0.0); var n = 0; repeat(25) { w.go(); if (w.step == Step.FIRE && Senses.of(w)[w.foes[0]].seesNow) { assertTrue(w.events.none { it is BlindShot }); n += w.events.count { it is Event.Shot } } }; assertTrue(n > 0) }
    @Test fun `busy in the middle of a burst`() { val w = man(); w.goUntil { w.events.any { it is Event.Shot } }; w.me.busy = true; w.go(); assertEquals(0, w.gun().burstShots); val t = w.tick; w.goUntil { w.step == Step.LOOK || w.step == Step.TELL }; assertTrue(w.tick - t >= 12, "${w.tick - t}") }

    @Test fun `an aimed burst that began as a blind warning shows that he aims`() { val w = lost(); w.goUntil { w.step == Step.TELL && w.me.plan!!.blind }; w.me.plan = w.me.plan!!.copy(unseen = 0); w.soldier.pos = open; var n = 0
        repeat(25) { w.go(); if (w.events.any { it is Event.Shot } && w.events.none { it is BlindShot }) { n++; assertTrue(w.foes[0].aiming, "tick ${w.tick} ${w.me.plan}") } }; assertTrue(n > 0) }
    @Test fun `a glimpse in a blind warning ends the blind burst`() { val w = lost(); w.goUntil { w.step == Step.TELL && w.me.plan!!.blind }; w.me.plan = w.me.plan!!.copy(unseen = 0); val away = w.soldier.pos; w.soldier.pos = open
        w.goUntil { Senses.of(w)[w.foes[0]].seesNow && w.me.plan!!.seen > 0 }; assertEquals(Step.TELL, w.step); w.soldier.pos = away; var n = 0; while (w.step == Step.TELL || w.step == Step.FIRE) { w.go(); n += w.events.count { it is Event.Shot } }; assertEquals(0, n) }
    @Test fun `nobody warns with an empty gun`() { for (after in 1..3) { val w = lost(); w.goUntil { w.me.plan!!.blind }; w.goUntil { w.step == Step.FIRE && w.me.plan!!.blind && w.me.plan!!.fired == 1 }; w.gun().rounds = after - 1; w.me.plan = w.me.plan!!.copy(unseen = 200); w.soldier.pos = open
        repeat(60) { val r = w.gun().rounds; w.go(); if (w.events.any { it is Tell }) assertTrue(w.gun().rounds > 0, "after $after tick ${w.tick} $r ${w.me.plan}") } } }

    @Test fun `the search for the nearest cover is paid for too`() {
        val v = Scenario("k", Size(60.0, 60.0), open, listOf(low, ScenarioCover(CoverKind.STONE_WALL_LOW, Shape.Box(28.0, 34.5, 9.0, .4))), foes = listOf(ScenarioFoe(100, FoeKind.BANDOOKCHI, Vec2(33.0, 38.0)))).world(1)
        v.go(); var flood = 0; assertNotNull(bestSpot(v, v.foes[0], open) { flood += it }); assertTrue(flood > 20); val b = v.f.owed; assertNotNull(v.f.choose(v, v.foes[0], open)); assertEquals(80 + flood, v.f.owed - b) }
    @Test fun `a far man does not fight`() { val w = man(); w.goUntil { w.step == Step.DOWN }; repeat(100) { Senses.of(w)[w.foes[0]].far = true; w.go(); assertNull(w.me.plan); assertTrue(w.events.none { it is Event.Shot }) } }

    @Test fun `seeing him again gives back both blind bursts`() { val v = lost(); v.goUntil { v.me.plan!!.blind }; v.goUntil { v.step == Step.DOWN }; assertEquals(1, v.me.plan!!.sprayed); v.soldier.pos = open; v.goUntil { v.step == Step.TELL }; assertEquals(false to 0, v.me.plan!!.run { blind to sprayed }) }
    @Test fun `a burst in the air is finished when his cover goes`() { val w = man(low); w.goUntil { w.events.any { it is Event.Shot } }; val r = w.gun().rounds; w.removeCover(w.cover[0].id); repeat(8) { w.go() }; assertEquals(r - 2, w.gun().rounds) }
    @Test fun `nobody fires beside the way he looks`() { for (at in listOf(Step.TELL, Step.FIRE)) { val w = man(); w.goUntil { w.step == at }; repeat(18) { w.foes[0].heading = headingOf(open - w.foes[0].pos) + .6; w.go(); assertTrue(w.events.none { it is Event.Shot }, "$at ${w.tick}") } } }
}
