package app.sherdil.ai.fight

import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.*
import kotlin.math.*
import kotlin.test.*

class BreakFightTest {
    private val rules = Rules.BASE.withFighting()
    private val quiet = Input(holdFire = true)

    private fun one(vararg cover: ScenarioCover, foe: Vec2 = Vec2(30.0, 35.0), kind: FoeKind = FoeKind.BANDOOKCHI, extra: List<ScenarioFoe> = emptyList(), size: Size = Size(60.0, 60.0)) = Scenario("one", size, Vec2(30.0, 10.0), cover.toList(),
        foes = listOf(ScenarioFoe(100, kind, foe, Routine.Patrol(listOf(foe, Vec2(foe.x, foe.y - 2))))) + extra)
    private val bags = ScenarioCover(CoverKind.SANDBAG_WALL, Shape.Box(34.0, 30.0, 3.0, .8))
    private fun World.until(ticks: Int = 900, stop: () -> Boolean): Boolean { repeat(ticks) { if (stop()) return true; soldier.hp = 1e6; status = Status.PLAYING; rules.step(this, quiet) }; return stop() }
    private fun World.plan(f: Foe = foes[0]) = Fighting.of(this)[f].plan

    @Test fun `nobody shoots a dead man`() {
        var extra = 0; var kills = 0
        for (seed in 1L..30L) { val w = one(extra = List(8) { ScenarioFoe(200L + it, FoeKind.MACHINEGUN, Vec2(20.0 + it * 2.5, 32.0)) }).world(seed); w.soldier.hp = 3.0
            repeat(900) { if (w.status == Status.PLAYING) { rules.step(w, quiet); val k = w.events.indexOfFirst { it is Event.Kill }; if (k >= 0) { kills++; extra += w.events.drop(k).count { it is Event.Shot } } } } }
        assertTrue(kills > 20); assertEquals(0, extra)
    }

    @Test fun `only his own shot order counts`() {
        for (act in Act.entries) for (who in listOf(100L, 101L)) { if (act == Act.SHOT && who == 100L) continue
            val rr = Rules.BASE.with(Stage.SENSES) { it.events += Acted(who, act) }.withFighting(); val w = one(bags).world(2); var tell = -99L; var shots = 0
            repeat(900) { w.soldier.hp = 1e6; rr.step(w, quiet); if (w.events.any { it is Tell }) tell = w.tick; if (w.events.any { it is Event.Shot }) { shots++; assertTrue(w.tick - tell >= 15, "$act $who") } }; assertTrue(shots > 5) }
    }
    @Test fun `the length of each wait`() {
        val w = one(bags).world(2); w.until { w.plan()?.step == Step.TELL }; val downs = mutableListOf<Int>(); var n = 0; val turns = mutableListOf<Double>()
        repeat(4000) { w.soldier.hp = 1e6; rules.step(w, quiet); if (w.plan()!!.step == Step.DOWN && Fighting.attach(w).gunOf(w, w.foes[0]).rounds > 0) n++ else { if (n > 0) downs += n; n = 0 } }
        assertTrue(downs.toSet().size > 8 && downs.min() < 30 && downs.max() > 40)
        w.addCover(CoverKind.BRICK_WALL, Shape.Box(0.0, 20.0, 60.0, 1.0)); w.until { w.plan()?.step == Step.DOWN }; val looks = mutableListOf<Int>(); n = 0
        repeat(150) { w.soldier.hp = 1e6; rules.step(w, quiet); if (w.plan()?.step == Step.LOOK) n++ else { if (n > 0) looks += n; n = 0 } }
        assertTrue(looks.isNotEmpty() && looks.all { it in 14..16 })
        val v = one(bags).world(2); v.until { v.plan()?.step == Step.DOWN }; val foe = v.foes[0]; val aim = headingOf(v.soldier.pos - foe.pos); foe.heading = aim + PI - .01; var last = foe.heading; var k = 0
        while (abs(turn(foe.heading, aim)) > .02 && k++ < 100) { v.soldier.hp = 1e6; rules.step(v, quiet); turns += abs(turn(last, foe.heading)); last = foe.heading }
        assertTrue(k in 21..25)
    }
}
