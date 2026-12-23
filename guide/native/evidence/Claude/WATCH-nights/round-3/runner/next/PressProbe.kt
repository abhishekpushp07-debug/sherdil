package app.sherdil.ai.pressure
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.ai.senses.*
import app.sherdil.rules.*

/** For my measurements only: how far each man gets towards a flank, a rush or a grenade. It changes nothing. */
private val SHOT = setOf("shotHeard", "shotButAlarmedElsewhere", "shotElsewhereNoQuarry", "quarryAfterShot", "noQuarryAfterShot")
class PressProbe(private val guards: Set<Long>) {
    val n = sortedMapOf<String, Double>()
    private class Man(val role: String, val grenade: Boolean) { val seen = linkedSetOf<String>(); var running = false; var pushing = false; var flankedAt = false; var dead = false; var since = 0L; var goal: Vec2? = null; var shot: Vec2? = null; var shotTick = -99L; var from = Vec2(0.0, 0.0) }
    private val men = sortedMapOf<Long, Man>()
    private var push: Long? = null
    private fun add(k: String, v: Double = 1.0) { n[k] = (n[k] ?: 0.0) + v }
    private fun line(w: World, f: Foe) = lineOfSight(w, f.pos, f.raised + Stance.STAND.row.eyes, w.soldier.pos, w.soldier.eyes)
    /** Why quarry() is null for him. */
    private fun why(w: World, f: Foe): String {
        val st = Minds.of(w)[f].state
        return if (f.id in Pressure.of(w).hurt) "fellBack" else if (!canFight(w, f)) "outOrFar" else if (st is State.Alert) "heardElsewhere_blur" + (Senses.of(w)[f].heard?.blur?.toInt() ?: "none") else st::class.simpleName!!
    }
    fun tick(w: World) {
        val p = Pressure.of(w)
        if (p.hold) add("holdTicks")
        var ready = 0
        for (f in w.foes) if (f.id !in guards) {
            val m = men.getOrPut(f.id) { Man(f.kind.squad.name, grenadesLeft(w, f) > 0) }
            if (f.hp <= 0.0) { if (!m.dead) { if (m.running) add("flankEnd_killed"); if (m.pushing) add("rushEnd_killed") }; m.dead = true; continue }
            val s = Senses.of(w)[f]
            // A shot whose place he heard exactly, and whether his alarm belongs to another place in the second after it.
            s.heard?.takeIf { it.tick == w.tick - 1 && it.blur == 0.0 && it.radius >= Hearing.ALARM_METRES && it.radius < Sound.BLAST.radius }?.let { m.shot = it.at; m.shotTick = w.tick; m.seen += "shotHeard" }
            val sh = m.shot; val st0 = Minds.of(w)[f].state
            if (sh != null && w.tick - m.shotTick < 30 && st0 is State.Alert && distance(sh, st0.lastKnown) > 2.0) { m.seen += "shotButAlarmedElsewhere"; if (quarry(w, f) == null) m.seen += "shotElsewhereNoQuarry" }
            if (sh != null && w.tick - m.shotTick in 1..29) { m.seen += if (quarry(w, f) != null) "quarryAfterShot" else "noQuarryAfterShot" }
            val known = quarry(w, f)?.at
            if (s.lastSeen != null) m.seen += "saw"
            if (known != null) {
                m.seen += "quarry"
                if (hideout(w, f) != null) {
                    m.seen += "hideout"
                    val d = distance(f.pos, hideout(w, f)!!.at)
                    if (d <= 30.0) { m.seen += "in30"; if (!buildingBetween(w, f.pos, hideout(w, f)!!.at)) m.seen += "free" }
                    if (isTired(w, hideout(w, f)!!)) { m.seen += "tired"; if (d <= 30.0) m.seen += "tiredIn30"; if (f.kind.squad == SquadRole.LINE) ready++ }
                }
            }
            val fl = p.flanks[f.id]
            if (fl != null && fl.goal == null) m.seen += "noGoal"
            val runs = fl?.runs == true
            if (runs && !m.running) { add("flankStart"); m.seen += "flank" }
            if (!runs && m.running) if (fl?.goal != null) { add("flankThere"); m.seen += "flankThere"; add("flankEnd_there"); if (line(w, f)) add("flankThereWithLine"); m.flankedAt = true } else { add("flankGivenUp"); add(if (known == null) "flankEnd_lost_" + why(w, f) else if (fl != null && inFrontArc(fl.front.at, fl.front.heading, f.pos)) "flankEnd_soldierFacesHim" else "flankEnd_noWay"); add("flankGivenUpTicks", (w.tick - m.since).toDouble()) }
            if (!runs && m.running && fl?.goal == null) { val near = p.strains[f.id]?.since?.let { it >= w.tick - 1 } == true
                add(if (w.events.any { it is Event.Hit && it.target == f.id }) "breakOff_hit" else if (near) "breakOff_roundNear" else if (w.tick - m.since >= 595) "breakOff_tooLong" else "breakOff_other") }
            if (runs && !m.running) { m.since = w.tick; m.from = f.pos }
            m.running = runs
            if (runs && line(w, f) && distance(f.pos, w.soldier.pos) < 45) m.seen += "flankLineOnWay"
            val pu = f.id in p.pushes
            if (pu && !m.pushing) { m.since = w.tick; m.from = f.pos; add("rushStartMetres", distance(f.pos, w.soldier.pos)); add("rushMen"); m.seen += "rush" }
            if (!pu && m.pushing) { if (distance(f.pos, w.soldier.pos) < 10) { add("rushThere"); if (line(w, f)) add("rushThereWithLine") } else { add("rushGivenUp"); val a = known?.let { distance(it, m.goal!!) }; add(if (known == null) "rushEnd_lost_" + why(w, f) else if (a!! > 10.0) "rushEnd_knowsNewPlace" else "rushEnd_noWay"); add("rushTicks", (w.tick - m.since).toDouble()); add("rushWalked", distance(m.from, f.pos)) } }
            p.pushes[f.id]?.let { m.goal = it.at }
            m.pushing = pu
        }
        val able = w.foes.filter { it.hp > 0.0 && grenadesLeft(w, it) > 0 && it.id !in guards }.filter { f -> hideout(w, f)?.at?.let { h -> distance(f.pos, h) > Frag.RADIUS + SCATTER && distance(f.pos, h) <= 30.0 && !buildingBetween(w, f.pos, h) } == true && isTired(w, hideout(w, f)!!) }
        if (able.isNotEmpty()) add(if (p.hold) "throwTicks_hold" else if (p.windUp != null) "throwTicks_winding" else if (p.pushes.isNotEmpty()) "throwTicks_rushRuns" else if (p.lastTry?.let { w.tick - it < 240 } == true) "throwTicks_pause" else "throwTicks_tellRefused")
        if (ready == 1) add("ticksOneManReady"); if (ready >= 2) add("ticksTwoReady")
        if (p.lastPush != push) { push = p.lastPush; add("rushStart") }
        for (e in w.events) when {
            e is Yell -> add("yell")
            e is Tell && e.act == Act.THROW -> add("windUp")
            e is Danger -> { add(if (p.live.any { it.by == e.by && it.from == it.landing }) "dropped" else "thrown") }
            e is Exploded -> if (distance(e.at, w.soldier.pos) < Frag.RADIUS) add("burstWithin6")
            e is Event.Hit && e.target == w.soldier.id && e.cause == Cause.BLAST -> { add("blastHits"); add("blastDamage", e.damage) }
            e is Event.Hit && e.target == w.soldier.id -> men[e.who]?.let { if (it.role == "FLANK" && (it.running || it.flankedAt)) add("flankDamage", e.damage) else if ("rush" in it.seen) add("rushDamage", e.damage) }
        }
    }
    fun text(): String {
        for ((_, m) in men) {
            if (m.role == "FLANK") { add("Fmen"); for (s in m.seen) if (s in setOf("saw", "quarry", "flank", "noGoal", "flankThere", "flankLineOnWay") + SHOT) add("F_$s"); if (m.dead && "flank" in m.seen && "flankThere" !in m.seen) add("F_diedOnWay") }
            if (m.role == "LINE") { add("Lmen"); for (s in m.seen) if (s in setOf("saw", "quarry", "hideout", "tired", "rush") + SHOT) add("L_$s") }
            if (m.grenade) { add("Gmen"); for (s in m.seen) if (s in setOf("saw", "quarry", "hideout", "in30", "free", "tired", "tiredIn30")) add("G_$s") }
        }
        return n.entries.joinToString(";") { "${it.key}=${"%.1f".format(it.value)}" }
    }
}
