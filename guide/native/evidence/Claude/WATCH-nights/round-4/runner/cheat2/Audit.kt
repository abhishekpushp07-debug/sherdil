package app.sherdil.ai.pressure
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.*
import app.sherdil.rules.*

/** For my measurements only. It counts how much of the new code a tick uses. */
class NewCode {
    val n = sortedMapOf<String, Int>()
    private val ran = hashMapOf<Long, Boolean>()
    private var pushed: Long? = null
    private var tried: Long? = null
    private fun add(k: String) { n[k] = (n[k] ?: 0) + 1 }
    fun tick(w: World) {
        val p = Pressure.of(w)
        add("ticks")
        for (f in w.foes) if (f.hp > 0.0) {
            dashOf(w, f.id)?.let { add("59 dash $it") }
            val shot = p.shots[f.id]
            if (shot != null) add("68 remembers a shot")
            val q = quarry(w, f)
            if (shot != null && q == shot) add("68 acts on a shot")
            val r = p.flanks[f.id]?.runs == true
            if (r) { add("69 runs"); if (shot != null && q == shot) add("69 runs after a shot") }
            if (!r && ran[f.id] == true) add(if (p.flanks[f.id]?.goal != null) "69 end there" else if (isStartled(w, f.id) || p.strains[f.id]?.since == w.tick) "69 end fired at" else "69 end other")
            ran[f.id] = r
        }
        if (p.lastPush != null && p.lastPush != pushed) { pushed = p.lastPush; add("pushes begun") }
        if (p.pushes.isNotEmpty()) add("ticks with a push")
        if (p.windUp != null && p.lastTry != tried) { tried = p.lastTry; add("throws begun") }
        for (e in w.events) if (e is BlindShot) add(if (keeps(w, e.who)) "58 kept rounds" else "58 blind rounds")
        if (w.soldier.action is Action.Heal) add("73 healing ticks")
    }
}

/** For my measurements only: every place that a man acts on must be one that his own eyes or ears gave him before. */
class Audit {
    val asked = sortedMapOf<String, Int>()
    val wrong = mutableListOf<String>()
    private val known = hashMapOf<Long, MutableSet<Vec2>>()
    private val his = hashSetOf<Vec2>()
    fun tick(w: World) {
        val p = Pressure.of(w)
        fun ask(what: String, who: Long, at: Vec2) {
            asked[what] = (asked[what] ?: 0) + 1
            if (at !in known.getValue(who) && at !in his) asked["not from him: $what"] = (asked["not from him: $what"] ?: 0) + 1
            else if (at !in known.getValue(who) && known.any { (mate, places) -> at in places && w.foe(mate)?.let { distance(it.pos, w.foe(who)!!.pos) <= 40.0 } == true }) asked["from a mate: $what"] = (asked["from a mate: $what"] ?: 0) + 1
            else if (at !in known.getValue(who)) wrong += "$what tick ${w.tick} foe $who acts on $at, he is at ${w.soldier.pos}, state ${w.foe(who)?.let { Minds.of(w)[it].state }}, heard ${Senses.of(w)[who].heard}, seen ${Senses.of(w)[who].lastSeen}"
        }
        his += w.soldier.pos
        for (f in w.foes) known.getOrPut(f.id) { hashSetOf() }.also { if (canSee(w, f, w.soldier)) it += w.soldier.pos }
        for (f in w.foes) { val s = Senses.of(w)[f]; s.lastSeen?.let { known.getValue(f.id) += it }; s.heard?.let { known.getValue(f.id) += it.at } }
        for (f in w.foes) {
            val k = known.getOrPut(f.id) { hashSetOf() }
            val s = Senses.of(w)[f]
            s.lastSeen?.let { k += it }
            s.heard?.let { k += it.at }
            // A glance that is too short to be sure still tells him the place.
            if (canSee(w, f, w.soldier)) k += w.soldier.pos
            if (f.hp <= 0.0) continue
            p.shots[f.id]?.let { ask("shot", f.id, it.at) }
            p.flanks[f.id]?.let { ask("flank", f.id, it.front.at) }
            when (val st = Minds.of(w)[f].state) { is State.Combat -> ask("fight", f.id, st.lastKnown); is State.Lost -> ask("lost", f.id, st.lastKnown); is State.Alert -> ask("alert", f.id, st.lastKnown); else -> {} }
        }
        p.windUp?.let { ask("throw", it.by, it.target) }
        for (e in w.events) if (e is BlindShot) ask("blind round", e.who, e.at)
    }
}

/** For my measurements only: one line for every run round the soldier, with its end. */
class RunLog(private val prefix: String, private val out: StringBuilder) {
    private class Run(val since: Long, val from: Vec2, var goal: Vec2) { val first = goal; val firstWay = distance(from, goal); var replans = 0; var ticks = 0; var line = 0; var inRange = 0; var seen = 0; var walked = 0.0; var last = from; var startLine = false }
    private val runs = sortedMapOf<Long, Run>()
    fun tick(w: World) {
        val p = Pressure.of(w)
        for (who in (runs.keys + p.flanks.keys).toList()) {
            val f = w.foe(who); val fl = p.flanks[who]; val old = runs[who]
            val alive = f != null && f.hp > 0.0
            if (alive && fl?.runs == true) {
                val r = old ?: Run(w.tick, f!!.pos, fl.goal!!).also { runs[who] = it }
                if (r.goal != fl.goal) { r.goal = fl.goal!!; r.replans++ }
                count(w, f!!, r)
            } else if (old != null) {
                if (f != null) count(w, f, old)
                val why = when {
                    !alive -> "killed"
                    fl?.goal != null -> if (distance(f!!.pos, old.goal) < 0.5) "arrived" else "sideSeen"
                    w.events.any { it is Event.Hit && it.target == who } -> "hit"
                    p.strains[who]?.since?.let { it >= w.tick - 1 } == true && isRecent(w, p, who) -> "roundNear"
                    fl == null && role(w, f!!) != SquadRole.FLANK -> "otherRole"
                    fl == null -> "lostHim"
                    old.ticks >= 590 -> "20s"
                    else -> "noWay"
                }
                val at = f?.pos ?: old.last
                out.append("G $prefix $who $why ticks ${old.ticks} way ${"%.1f".format(old.firstWay)} walked ${"%.1f".format(old.walked)} togoal ${"%.1f".format(distance(at, old.goal))} tosoldier ${"%.1f".format(distance(at, w.soldier.pos))} replans ${old.replans} line ${old.line} range ${old.inRange} visible ${old.seen} began ${old.since} front ${fl?.let { inFrontArc(w.soldier.pos, w.soldier.heading, at) }}\n")
                runs -= who
            }
        }
    }
    private fun isRecent(w: World, p: Pressure, who: Long) = p.strains.getValue(who).since == w.tick || p.strains.getValue(who).since == w.tick + 1 || p.strains.getValue(who).since == w.tick - 1
    private fun count(w: World, f: Foe, r: Run) {
        r.ticks++; r.walked += distance(r.last, f.pos); r.last = f.pos
        if (lineOfSight(w, w.soldier, f)) { r.line++; if (distance(w.soldier.pos, f.pos) <= 40.0) r.inRange++ }
        if (f.id in w.visible) r.seen++
    }
    fun end() { for ((who, r) in runs) out.append("G $prefix $who nightOver ticks ${r.ticks} way ${"%.1f".format(r.firstWay)} walked ${"%.1f".format(r.walked)} togoal ${"%.1f".format(distance(r.last, r.goal))} tosoldier -1 replans ${r.replans} line ${r.line} range ${r.inRange} visible ${r.seen} began ${r.since} front null\n") }
}
