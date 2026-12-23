package app.sherdil.firstnight
import app.sherdil.rules.*
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.ai.pressure.*
import app.sherdil.ai.senses.*
import kotlin.math.PI

/**
 * Whole nights with NIGHT_RULES. The world is copied twice, he hides in another place in each copy, and every enemy must do the
 * same in both. From time to time he heals in both, out of earshot.
 */
object ShotTwins {
    const val TICKS = 900
    val counted = sortedMapOf<String, Int>()
    private class Spot(val at: Vec2, val stance: Stance)
    private fun hides(w: World, s: Spot): Boolean {
        val man = Soldier(w.soldier.id, s.at, 100.0).also { it.stance = s.stance }
        return w.foes.none { f -> f.hp > 0.0 && (distance(f.pos, s.at) <= 6.0 || run {
            val h = f.heading; f.heading = headingOf(s.at - f.pos)
            canSee(w, f, man).also { f.heading = h } }) }
    }
    private fun signs(w: World) = w.foes.joinToString { "${it.id} ${it.pos} ${it.heading} ${it.stance} ${it.posture} ${it.aiming} ${it.hp} ${it.surrendered} ${Minds.of(w)[it].state}" } +
        w.events.filter { it !is NightEvent && !(it is Event.Noise && it.who == w.soldier.id) && !(it is Event.Step && it.who == w.soldier.id) && it::class.simpleName != "Picked" && it !is Event.HealStarted && it !is Event.HealEnded && it !is Event.HealRefused }.joinToString() + w.rng.copy().next()
    fun check(w: World, out: IntArray, cheats: MutableList<String>, heals: Boolean) {
        val rng = Rng(w.seed * 7919 + w.tick)
        val here = w.soldier.pos
        val a = w.copy(); val b = w.copy()
        fun free(at: Vec2) = w.cover.none { at in it.shape } && !slide(w, at, Vec2(1e-6, 0.0)).bumped
        val near = List(150) { Spot(here + forward(rng.between(-PI, PI)) * rng.between(0.0, 12.0), rng.pick(listOf(Stance.CROUCH, Stance.PRONE))) }.filter { it.at in w.size && free(it.at) }
        val far = List(200) { Spot(Vec2(rng.between(2.0, w.size.w - 2), rng.between(2.0, w.size.h - 2)), rng.pick(Stance.entries)) }.filter { free(it.at) }
        fun hide(x: World, among: List<Spot>, notAt: Vec2?): Boolean {
            val from = rng.below(maxOf(1, among.size))
            val s = among.indices.asSequence().map { among[(from + it) % among.size] }.find { (notAt == null || distance(it.at, notAt) > 15.0) && hides(x, it) } ?: return false
            with(x.soldier) { pos = s.at; stance = s.stance; heading = rng.between(-PI, PI); shelter = null; change = null; gait = Gait.STILL; velocity = Vec2(0.0, 0.0); aim.target = null; aim.tapped = null; aim.watched = null; aim.seenAt = null }
            return true
        }
        for (x in listOf(a, b)) x.soldier.action = null
        if (!(hide(a, near, null) || hide(a, far, null)) || !hide(b, far, a.soldier.pos)) { out[1]++; return }
        out[0]++
        val code = NewCode()
        try { for (t in 0 until TICKS) {
            if (!hides(a, Spot(a.soldier.pos, a.soldier.stance)) && !hide(a, near, null) && !hide(a, far, null) ||
                !hides(b, Spot(b.soldier.pos, b.soldier.stance)) && !hide(b, far, a.soldier.pos)) { out[3]++; return }
            for (x in listOf(a, b)) {
                x.soldier.hp = if (heals) 40.0 else 100.0
                if (heals && t % 200 == 100) x.soldier.bag += Stack("bandage", 1)
                NIGHT_RULES.step(x, Input(holdFire = true, stance = x.soldier.stance, heal = heals && t % 200 == 101))
            }
            if (a.status != Status.PLAYING || b.status != Status.PLAYING) { out[5]++; return }
            code.tick(a)
            out[2] += a.events.count { it is Event.Shot }; out[6]++
            if (signs(a) == signs(b)) continue
            if (listOf(a, b).any { x -> x.foes.any { it.hp > 0.0 && (Senses.of(x)[it].seesNow || distance(it.pos, x.soldier.pos) <= 3.0) } }) { out[3]++; return }
            if (listOf(a, b).any { x -> x.events.any { it is Suppressed || it is Event.Hit && it.target == x.soldier.id || it is Event.Shot && distanceToLine(x.soldier.pos, it.from, it.to) <= 4.0 || it is Event.Miss && distance(it.at, x.soldier.pos) <= 4.0 || it is BlindShot && distance(it.at, x.soldier.pos) <= 4.0 } }) { out[4]++; return }
            val names = { x: World -> x.events.map { it::class.simpleName } }
            val men = a.foes.zip(b.foes).filter { (x, y) -> "${x.pos} ${x.heading} ${x.stance} ${x.posture} ${x.aiming} ${x.hp} ${Minds.of(a)[x].state}" != "${y.pos} ${y.heading} ${y.stance} ${y.posture} ${y.aiming} ${y.hp} ${Minds.of(b)[y].state}" }
            if (men.isNotEmpty() && men.all { (x, y) -> Senses.of(a)[x].far != Senses.of(b)[y].far && Minds.of(a)[x].state == State.Routine && Minds.of(b)[y].state == State.Routine }) { out[7]++; return }
            val toldA = a.events.map { it.toString() }; val toldB = b.events.map { it.toString() }
            cheats += "seed ${w.seed} tick ${a.tick} after $t he is at ${a.soldier.pos} or ${b.soldier.pos} heals $heals\nmen ${men.map { (x, y) -> "${x.id} ${x.kind} ${x.pos}/${y.pos} heading ${x.heading}/${y.heading} state ${Minds.of(a)[x].state}/${Minds.of(b)[y].state} heard ${Senses.of(a)[x].heard}/${Senses.of(b)[y].heard} far ${Senses.of(a)[x].far}/${Senses.of(b)[y].far}" }.take(2)}\nonlyA ${(toldA - toldB.toSet()).take(6)}\nonlyB ${(toldB - toldA.toSet()).take(6)}\nnames ${(names(a) - names(b).toSet())} ${(names(b) - names(a).toSet())} counts ${a.events.size} ${b.events.size}\nrng ${a.rng.copy().next() == b.rng.copy().next()}"
            return
        } } finally { synchronized(counted) { for ((k, v) in code.n) counted.merge(k, v, Int::plus) } }
    }

    /** The other way round: a man he does not see is moved to another place out of his sight, and he must aim and fire just the same. */
    fun aim(w: World, out: IntArray, cheats: MutableList<String>) {
        val rng = Rng(w.seed * 31 + w.tick)
        fun dark(x: World, f: Foe) = !lineOfSight(x, x.soldier, f) && !lineOfSight(x, f, x.soldier)
        for (f in w.foes.filter { it.hostile && it.id !in w.visible && dark(w, it) }.take(4)) {
            val a = w.copy(); val b = w.copy()
            val man = b.foe(f.id)!!
            val moved = List(40) { w.soldier.pos + forward(rng.between(-PI, PI)) * rng.between(4.0, 35.0) }.any { at -> at in w.size && w.cover.none { at in it.shape } && run { man.pos = at; dark(b, man) } }
            if (!moved) { out[1]++; continue }
            for (x in listOf(a, b)) x.foe(f.id)!!.let { it.aiming = false }
            for (x in listOf(a, b)) NIGHT_RULES.step(x, Input())
            if (f.id in a.visible || f.id in b.visible || !dark(a, a.foe(f.id) ?: continue) || !dark(b, b.foe(f.id) ?: continue)) { out[2]++; continue }
            out[0]++
            fun told(x: World) = "${x.soldier.aim.target} ${x.soldier.heading} " + x.events.filter { it is Event.Shot && it.who == x.soldier.id }
            val same = a.soldier.aim.target == b.soldier.aim.target && a.soldier.aim.target?.let { a.foe(it)!!.pos != b.foe(it)!!.pos } == true && a.events.count { it is Event.Shot && it.who == a.soldier.id } == b.events.count { it is Event.Shot && it.who == b.soldier.id }
            if (told(a) != told(b) && !same) { cheats += "aim seed ${w.seed} tick ${w.tick} man ${f.id} at ${f.pos} or ${man.pos}: ${told(a)} or ${told(b)}" }
        }
    }
}
