package app.sherdil.firstnight
import app.sherdil.ai.fight.*
import app.sherdil.ai.minds.*
import app.sherdil.rules.*
import java.util.concurrent.*

private val SEE = mapOf("yard" to 3, "staysUp" to 2, "charges" to 5, "shelfPlayer" to 0, "varies" to 1, "waits" to 4, "moves" to 6, "bursts" to 7, "open" to 8, "rises" to 9, "shelf" to 10, "tank" to 11, "follows" to 12, "marks" to 13, "hut" to 14, "openEast" to 16, "openHut" to 17, "heals" to 19, "oneStays" to 20, "oneNever" to 21, "none" to 22)
private class Start(val pause: Int, val place: Vec2, val silent: Int)

private suspend fun SequenceScope<Input>.stand(me: Player, a: Attempt, kind: Int, rng: Rng, start: Start) {
    go(me, start.place)
    val begin = a.world.tick
    if (kind == 0) { repeat(start.silent) { yield(Input(holdFire = true)) }; hold(me, listOf(start.place)); return }
    var until = 0L
    val due = mutableListOf<Long>()
    while (me.playing && me.screen.step is Step.Defend) {
        val w = a.world
        val near = me.nearest?.let { distance(it.pos, me.at) } ?: 999.0
        val open = if (kind == 4) near < 25.0 else w.tick - begin >= start.silent
        val hit = w.events.any { it is Event.Hit && it.target == w.soldier.id }
        if (kind == 1 || kind == 3 || kind == 4) {
            for (e in w.events) if (e is Tell && e.act == Act.SHOT && e.who in w.visible) due += w.tick + 6 + (rng.next() * 24).toInt()
            if (due.removeAll { it <= w.tick } || hit) until = maxOf(until, w.tick + 15 + (rng.next() * 45).toInt())
        } else if (hit) until = maxOf(until, w.tick + 20)
        val empty = me.rounds == 0
        if (empty && me.spare == 0 && !me.reloading) yield(Input(holdFire = !open, aad = true, swap = me.other))
        else yield(Input(holdFire = !open, aad = me.reloading || empty || w.tick < until, reload = empty && !me.reloading && me.spare > 0))
    }
}
/**
 * Ducks like varies. After nine rounds, or when his man falls, he holds fire and goes 4 to 6 m along the trench, crouched behind the sandbags,
 * and then he fires again. The one who only bursts stays down in his place for as long as such a walk takes.
 */
private suspend fun SequenceScope<Input>.bursts(me: Player, a: Attempt, moves: Boolean, rng: Rng, start: Start, rises: Boolean = false) {
    go(me, start.place)
    val begin = a.world.tick
    var until = 0L
    var fired = 0
    var walked = 0.0
    val due = mutableListOf<Long>()
    while (me.playing && me.screen.step is Step.Defend) {
        val w = a.world
        val open = w.tick - begin >= start.silent
        val hit = w.events.any { it is Event.Hit && it.target == w.soldier.id }
        fired += w.events.count { it is Event.Shot && it.who == w.soldier.id }
        for (e in w.events) if (e is Tell && e.act == Act.SHOT && e.who in w.visible) due += w.tick + 6 + (rng.next() * 24).toInt()
        if (due.removeAll { it <= w.tick } || hit) until = maxOf(until, w.tick + 15 + (rng.next() * 45).toInt())
        if (w.events.any { it is Event.Kill && it.who == w.soldier.id }) fired = BURST
        if (fired >= BURST) {
            fired = 0
            val metres = 4 + rng.next() * 2
            val x = if (me.at.x > 84.0) maxOf(80.9, me.at.x - metres) else minOf(87.1, me.at.x + metres)
            val from = me.at
            val since = w.tick
            if (moves) go(me, Vec2(x, 114.3), stance = Stance.CROUCH, holdFire = true)
            else repeat((metres / 2.2 * 30).toInt()) { yield(Input(holdFire = true, aad = true)) }
            // Without this he stays crouched in the open guard behind the wall, sees nobody and does not fire.
            if (rises) repeat(8) { yield(Input(holdFire = true, aad = true)) }
            if (moves) MOVES.add(doubleArrayOf(distance(from, me.at), (a.world.tick - since).toDouble()))
            continue
        }
        val empty = me.rounds == 0
        if (empty && me.spare == 0 && !me.reloading) yield(Input(holdFire = !open, aad = true, swap = me.other))
        else yield(Input(holdFire = !open, aad = me.reloading || empty || w.tick < until, reload = empty && !me.reloading && me.spare > 0))
    }
}
/** He moves after so many rounds, or when his man falls. */
private val BURST = (System.getenv("SPY_BURST") ?: "9").toInt()
private val MOVES = java.util.Collections.synchronizedList(mutableListOf<DoubleArray>())

private val TWINS = IntArray(4)
private val CHEATS = mutableListOf<String>()

/** Runs at every man he sees. */
private suspend fun SequenceScope<Input>.charge(me: Player) {
    while (me.playing && me.screen.step is Step.Defend) {
        val foe = me.nearest
        if (foe == null || distance(foe.pos, me.at) < 12.0) yield(Input(reload = me.rounds == 0 && !me.reloading && me.spare > 0))
        else { val d = distance(foe.pos, me.at); yield(Input(mx = (foe.pos.x - me.at.x) / d, my = (foe.pos.y - me.at.y) / d)) }
    }
}
/** What one man went through until he died. */
private class Life {
    var born = -1L; var shotAt = -1L; var saw = -1L; var fought = -1L; var warned = 0; var ended = 0; var pending = false; var rounds = 0; var last: Glimpse? = null; var closest = 1e9
    var inReach = 0; var noLine = 0; var noCone = 0; var ticksDown = 0; var ticksSee = 0; var hits = 0; var alarmed = -1L; var from = Vec2(0.0, 0.0)
    fun why(): String { val g = last ?: return "gone"; return when {
        rounds > 0 -> "FIRED"
        saw < 0 && inReach == 0 -> "1_beyond_his_sight"
        saw < 0 && noLine >= noCone -> "2_near_but_no_line"
        saw < 0 -> "3_near_but_looked_away"
        fought < 0 -> "4_saw_him_not_yet_sure"
        pending -> "7_died_in_the_warning"
        ended > 0 -> "8_warning_ended_silent"
        g.waitsToReact -> "5_within_reaction"
        g.step == "RUN" -> "6_ran_to_cover"
        g.step == "DOWN" -> "9_in_the_pause"
        else -> "10_up_without_chance" } }
}
private fun night(level: Difficulty, name: String, kind: Int, seed: Long, vary: Boolean): String {
    val a = if (System.getenv("SPY_NODOOR") != null) Attempt(chowki7(), NIGHT_RULES, seed, Options(level)) else FirstNight.attempt(seed, Options(level)); val me = Player(a)
    val real = chowki7().atLevel(seed, level); val guards = real.scenario.foes.map { it.id }.toSet()
    val groups = real.steps.filterIsInstance<Step.Defend>().single().probes.zip(listOf("S", "SE", "W")).flatMap { (p, g) -> p.men.map { it.id to g } }.toMap(); val west = groups.filterValues { it == "W" }.keys
    val rng = Rng(seed * 77 + kind)
    val post = Vec2(System.getenv("SPY_X")?.toDouble() ?: 84.0, if (kind == 3) 108.0 else 114.3)
    val v = Rng(seed * 1009 + 5)
    val start = if (!vary) Start(0, post, 0) else Start((v.next() * 180).toInt(),
        post + if (kind == 3) Vec2(v.between(-5.0, 5.0), v.between(-3.0, 3.0)) else Vec2(v.between(-3.0, 3.0), 0.0), (v.next() * 300).toInt())
    val plan: Plan = { repeat(start.pause) { yield(Input()) }; clearYard(me); equip(me); place(me); secondRifle(me); if (kind == 5) charge(me) else if (kind == 9) bursts(me, a, true, rng, start, rises = true) else if (kind >= 6) bursts(me, a, kind == 6, rng, start) else stand(me, a, kind, rng, start) }
    // M19's pilot in the open, as it is without SPY_VARY.
    val pilot: Plan = if (kind in 10..15 || kind in 19..22) ({ repeat(start.pause) { yield(Input()) }; (if (kind == 19) beginnerHeals else if (kind == 20) beginnerForgetsQuiet else if (kind == 21) beginnerWhoNeverComesBack else if (kind == 22) beginnerNoDevice else if (kind == 10) shelf else if (kind == 11) tank else if (kind == 13) beginnerByTheMarks else if (kind == 14) beginnerByTheHut else knowsTheMap)(me) }) else if (kind != 8 && kind < 16) plan else if (!vary) inTheOpen else ({
        repeat(start.pause) { yield(Input()) }
        go(me, ARMOURY); equip(me); place(me)
        val at = if (kind == 16) Vec2(98.0, 107.0) else if (kind == 17) Vec2(88.6, 96.1) else Vec2(84.0 + v.between(-5.0, 5.0), 108.0 + v.between(-3.0, 3.0))
        go(me, at)
        repeat(start.silent) { yield(Input(holdFire = true)) }
        while (me.screen.step is Step.Defend) yield(Input())
        finish(me)
    })
    val controls = iterator { pilot(me) }
    val fired = hashSetOf<Long>(); val saw = hashSetOf<Long>(); val dead = hashSetOf<Long>(); var rounds = 0; var tells = 0; var lost = 0.0; var hp = 100.0; var mine = 0; var near = 0.0
    val by = sortedMapOf<String, Int>()
    val dev = sortedMapOf<Int, IntArray>(); val in12 = hashMapOf<Int, HashSet<Long>>(); val first = sortedMapOf<Long, String>()
    val press = app.sherdil.ai.pressure.PressProbe(guards)
    var lastMine = 0L; val seenEver = hashSetOf<Long>()
    val prone = sortedMapOf<Long, IntArray>()
    val told = sortedMapOf<String, Int>()
    val lives = sortedMapOf<Long, Life>(); val shotLog = StringBuilder()
    val was = hashMapOf<Long, Vec2>(); val still = hashMapOf<Long, Int>(); val steps = mutableListOf<String>(); var openTicks = 0; var flatOpen = 0; var foeTicks = 0; var movingTicks = 0
    val firsts = sortedMapOf<Long, Array<String?>>()
    val leavers = sortedMapOf<Long, Leaver>(); var held = -1L; var hints = 0; var hintOn = false; var hintTicks = 0; val heal = IntArray(3)
    var sent = -1L; var trench = -1L; var hutLow = 1e9; var westNear = -1L; var westNearest = 1e9; var westAtEnd = -1; var allAtEnd = -1
    val hut = { Night.of(a.world).hutHealth }
    while (me.playing && a.world.tick < 40000 && (kind in setOf(8, 10, 11, 12, 13, 14, 15, 16, 17, 19, 20, 21, 22) || a.view().step !is Step.Collect)) {
        val dim = System.getenv("SPY_DIM") != null && Night.of(a.world).pressure.let { it != null && a.world.tick - it < 605 }
        a.step((if (controls.hasNext()) controls.next() else Input()).let { if (dim) it.copy(holdFire = true) else it })
        val w = a.world
        for (f in w.foes) if (f.id !in guards) {
            val l = lives.getOrPut(f.id) { Life().also { it.born = w.tick } }
            if (l.last != null && f.hp <= 0.0 && l.closest < 0) continue
            val g = glimpse(w, f)
            if (f.hp > 0.0) {
                l.last = g; l.closest = minOf(l.closest, g.metres); l.from = f.pos
                if (g.sees) { l.ticksSee++; if (l.saw < 0) l.saw = w.tick }
                if (l.alarmed < 0 && g.state != "Routine") l.alarmed = w.tick
                if (l.fought < 0 && (g.state == "Combat" || g.state == "Lost")) l.fought = w.tick
                if (g.metres <= g.reach) { l.inReach++; if (!g.line) l.noLine++ else if (!g.inCone) l.noCone++ }
                if (g.step == "DOWN") l.ticksDown++
            }
        }
        press.tick(w)
        // U line: the signal hut and the West group.
        hutLow = minOf(hutLow, hut())
        run { val n = Night.of(w); val box = n.defend.hut.walls
            fun atHut(f: Foe) = n.isAtHut(f.pos)
            if (n.postHeld && held < 0) { held = w.tick; shotLog.append("K0 $level $name $seed held ${w.tick - (n.pressure ?: 0)} attackers ${w.foes.count { it.id in groups && it.hostile }} atHut ${w.foes.count { it.id in groups && it.hostile && atHut(it) }} fighting ${w.foes.count { it.id in groups && it.hostile && Minds.of(w)[it].state.let { s -> s is State.Combat || s is State.Lost } }}\n") }
            for (e in w.events) if (e is NightEvent.BrokeOff) for (id in e.men) w.foe(id)?.let { f -> leavers[id] = Leaver(w.tick, f.pos, distance(f.pos, w.soldier.pos), f.hp).also { l -> l.atHut = atHut(f); l.minD = l.d0 } }
            for ((id, l) in leavers) if (l.end == null) { val f = w.foe(id)
                val killed = w.events.any { it is Event.Kill && it.target == id }
                if (f == null || killed || !f.hostile) { l.end = if (killed) "killed" else if (f == null) "gone" else "gaveUp"; l.till = w.tick; continue }
                val d = distance(f.pos, w.soldier.pos); l.minD = minOf(l.minD, d); l.walked += distance(l.last, f.pos); l.last = f.pos
                if (lineOfSight(w, w.soldier, f)) { l.line++; if (d <= 40.0) l.range++; if (kotlin.math.abs(turn(w.soldier.heading, headingOf(f.pos - w.soldier.pos))) <= 0.26 && d <= 40.0) l.inFire++ }
                if (w.events.any { it is Event.Shot && it.who == id }) l.shots++
                if (w.events.any { it is Event.Hit && it.target == id && it.who == w.soldier.id }) l.hits++
                l.out = f.leaving }
            if (w.healHint != null) { if (!hintOn) hints++; hintOn = true; hintTicks++ } else hintOn = false
            for (e in w.events) { if (e is Event.HealStarted) heal[0]++; if (e is Event.HealEnded) heal[if (e.done) 1 else 2]++ } }
        if (a.view().word == Word.TRENCH && sent < 0) sent = w.tick
        if (sent >= 0 && trench < 0 && distance(w.soldier.pos, Vec2(84.0, 114.3)) <= 2.0) trench = w.tick
        val since = Night.of(w).pressure
        for (f in w.foes) if (f.id in west && f.hp > 0.0 && since != null) {
            val d = kotlin.math.hypot(maxOf(81.0 - f.pos.x, 0.0, f.pos.x - 87.0), maxOf(93.0 - f.pos.y, 0.0, f.pos.y - 99.0))
            westNearest = minOf(westNearest, d)
            if (d <= 15.0 && westNear < 0) westNear = w.tick - since
        }
        if (since != null && allAtEnd < 0 && a.view().step !is Step.Defend) { westAtEnd = w.foes.count { it.id in west && it.hostile }; allAtEnd = w.foes.count { it.id !in guards && it.hostile } }
        // I line: men who begin to move in the same tick after half a second of standing, and men flat in the open.
        val begins = mutableListOf<Long>()
        for (f in w.foes) if (f.id !in guards && f.hp > 0.0 && !f.surrendered) {
            val moved = was[f.id]?.let { distance(it, f.pos) > 0.01 } ?: false
            if (moved) { if ((still[f.id] ?: 0) >= 15) begins += f.id; still[f.id] = 0 } else still.merge(f.id, 1, Int::plus)
            was[f.id] = f.pos
            val g = glimpse(w, f)
            if (Night.of(w).pressure != null) { foeTicks++; if (moved) movingTicks++; if (!g.cover && !moved) { openTicks++; if (f.stance == Stance.PRONE) flatOpen++ } }
        }
        if (begins.size >= 3) steps += "${w.tick}:${begins.size}"
        if (System.getenv("SPY_TWINS") != null && Night.of(w).pressure != null && w.events.any { it is Event.Shot && it.who == w.soldier.id } && mine % 8 == 0) {
            val o = IntArray(4); val c = mutableListOf<String>(); ShotTwins.check(w, o, c)
            synchronized(TWINS) { for (i in 0..3) TWINS[i] += o[i]; CHEATS += c }
        }
        Night.of(w).let { n -> n.plant.spots.forEachIndexed { i, spot ->
            val d = dev.getOrPut(i) { IntArray(8) }
            if (n.spots[i] == SpotState.ARMED) { if (d[0] == 0) d[0] = 1
                for (f in w.foes) if (f.id !in guards && f.hostile && f.hp > 0.0) {
                    val m = distance(spot.at, f.pos)
                    if (d[1] == 0 || m * 10 < d[1]) d[1] = (m * 10).toInt()
                    if (m <= 12.0) { if (f.id !in in12.getOrPut(i) { hashSetOf() }) { in12[i]!! += f.id; d[2]++ }
                        val cone = kotlin.math.abs(turn(spot.heading, headingOf(f.pos - spot.at))) <= Math.PI / 6
                        if (!cone) d[3]++ else if (!lineOfSight(w, spot.at, 0.3, f.pos, f.eyes)) d[4]++ else d[5]++ } } }
            if (w.events.any { it is NightEvent.DeviceFired && it.spot == spot.id }) { d[6] = 1
                val near = w.events.filterIsInstance<Event.Kill>().mapNotNull { k -> w.foes.find { it.id == k.target } }.filter { distance(it.pos, spot.at) <= 13.0 }
                d[7] = near.size
                shotLog.append("X $level $name $seed ${spot.id} fired ${w.tick - (Night.of(w).pressure ?: 0)} killed ${near.size} ${near.joinToString(",") { groups[it.id] ?: "guard" }}\n") }
        } }
        for (f in w.foes) if (f.id !in guards && f.hp > 0.0 && f.id !in first && app.sherdil.ai.senses.Senses.of(w)[f].seesNow) first[f.id] = "${"%.1f,%.1f".format(f.pos.x - w.soldier.pos.x, f.pos.y - w.soldier.pos.y)}"
        val p0 = Night.of(w).pressure
        if (System.getenv("SPY_TRACE") != null && p0 != null && (w.tick - p0) % 15 == 0L) for (f in w.foes) if (f.id !in guards && f.hp > 0.0) {
            val g = glimpse(w, f); val h = app.sherdil.ai.senses.Senses.of(w)[f].heard
            val block = if (g.line) "-" else bulletPath(w, w.soldier, f, 0).let { it.stoppedBy?.id?.toString() ?: "ground" }
            shotLog.append("T $level $name $seed ${w.tick - p0} ${f.id} ${"%.1f %.1f d %.1f reach %.1f".format(f.pos.x, f.pos.y, g.metres, g.reach)} line ${g.line} $block cone ${g.inCone} sees ${g.sees} ${g.state} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)} ${w.soldier.stance} ${w.soldier.guard} heard ${h?.let { "%.1f,%.1f r%.0f b%.1f t%d".format(it.at.x, it.at.y, it.radius, it.blur, it.tick - p0) }} lit ${w.lit(w.soldier.pos)}\n")
        }
        for (e in w.events) {
            if (e is Tell && e.act == Act.SHOT) lives[e.who]?.let { it.warned++; it.pending = true }
            if (e is Acted && e.act == Act.SHOT) lives[e.who]?.let { it.pending = false; it.ended++ }
            if (e is Event.Shot && e.who == w.soldier.id) lives[e.target]?.let { if (it.shotAt < 0) it.shotAt = w.tick }
            if (e is Event.Shot && e.who != w.soldier.id) lives[e.who]?.let { l -> l.rounds++
                shotLog.append("R $level $name $seed ${w.tick} ${e.who} ${"%.1f %.1f %.1f".format(distance(e.from, w.soldier.pos), e.from.x, e.from.y)} ${w.soldier.stance} ${w.soldier.guard} ${w.events.any { it is BlindShot && it.who == e.who }} ${w.events.any { it is Event.Hit && it.target == w.soldier.id && it.who == e.who }}\n${if (w.events.any { it is BlindShot && it.who == e.who }) "J $level $name $seed ${w.tick} ${e.who} planned ${plannedBlind(w, e.who)}\n" else ""}") }
        }
        for (e in w.events) if (e is Event.Shot && e.who == w.soldier.id) lastMine = w.tick
        // O line: whether he could answer at the moment of each round fired at him. Y line: the first time of each thing for each man.
        val him = w.soldier; val now = w.tick - (Night.of(w).pressure ?: 0)
        for (f in w.foes) if (f.id !in guards && (f.hp > 0.0 || w.events.any { it is Event.Kill && it.target == f.id })) {
            val y = firsts.getOrPut(f.id) { arrayOfNulls(8) }
            fun mark(i: Int) { if (y[i] == null) y[i] = "$now@${"%.1f".format(distance(f.pos, him.pos))}m(${"%.1f,%.1f".format(f.pos.x, f.pos.y)})" }
            if (f.hp > 0.0) {
                if (lineOfSight(w, f, him) && lineOfSight(w, him, f)) mark(0)
                if (app.sherdil.ai.senses.Senses.of(w)[f].seesNow) mark(1)
                val st = Minds.of(w)[f].state
                if (st !is State.Routine) mark(2)
                if (st is State.Combat) mark(3)
                if (him.aim.target == f.id) mark(4)
            }
            if (w.events.any { it is Event.Shot && it.who == him.id && it.target == f.id }) mark(5)
            if (w.events.any { it is Event.Shot && it.who == f.id }) mark(6)
            if (f.hp <= 0.0) mark(7)
        }
        for (e in w.events) if (e is Event.Shot && e.who != him.id) w.foes.find { it.id == e.who }?.let { f ->
            val gun = him.gun
            shotLog.append("O $level $name $seed $now ${f.id} at ${"%.1f,%.1f".format(f.pos.x, f.pos.y)} d ${"%.1f".format(distance(f.pos, him.pos))} line ${lineOfSight(w, him, f)} visible ${f.id in w.visible} inlight ${gun != null && distance(f.pos, him.pos) <= sightLimit(w, gun.weapon, f.pos)} chance ${gun?.let { "%.2f".format(hitChance(w, him, f, it.weapon)) }} aims ${him.aim.target} act ${him.action?.let { it::class.simpleName } ?: "none"} rounds ${gun?.rounds} step ${a.view().step?.let { it::class.simpleName }} gait ${him.gait} stance ${him.stance} ${him.guard}\n")
        }
        seenEver += w.visible
        for (e in w.events) if (e is Event.Hit && e.target == w.soldier.id) {
            val f = w.foes.find { it.id == e.who }; val s = w.soldier
            shotLog.append("Z $level $name $seed ${w.tick} ${Night.of(w).pressure?.let { p -> w.tick - p } ?: -1} ${a.view().step?.let { it::class.simpleName }} by ${e.who} ${e.cause} dist ${f?.let { "%.1f".format(distance(it.pos, s.pos)) } ?: "-1"} seen ${e.who in w.visible} ever ${e.who in seenEver} blind ${w.events.any { it is BlindShot && it.who == e.who }} ${s.stance} ${s.guard} act ${s.action?.let { it::class.simpleName } ?: "none"} moves ${s.velocity.length > 0.3} rounds ${s.gun?.rounds} left ${me.left} aimsAt ${s.aim.target} sinceMyShot ${w.tick - lastMine} hp ${"%.0f".format(s.hp)} me ${"%.1f,%.1f".format(s.pos.x, s.pos.y)} foe ${f?.let { "%.1f,%.1f".format(it.pos.x, it.pos.y) }} seeing ${w.foes.count { it.hostile && it.hp > 0 && app.sherdil.ai.senses.Senses.of(w)[it].seesNow }} visible ${w.visible.size} lit ${w.lit(s.pos)} gait ${s.gait} canAnswer ${f != null && s.gun?.let { hitChance(w, s, f, it.weapon) > 0.0 } == true}\n")
        }
        if (System.getenv("SPY_LOG") != null) for (e in w.events) {
            val t = w.tick - 1 - (Night.of(w).pressure ?: 0)
            val me0 = w.soldier.id
            if (e is Event.Shot) shotLog.append("L $seed $t ${if (e.who == me0) "HE_FIRES_AT ${e.target}" else "ROUND_FROM ${e.who}"} ${"%.1f".format(distance(e.from, e.to))} m foe at ${(w.foes.find { it.id == if (e.who == me0) e.target else e.who })?.pos?.let { "%.1f,%.1f".format(it.x, it.y) }} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)}\n")
            if (e is Event.Hit && e.target == me0) shotLog.append("L $seed $t HIT_BY ${e.who} ${"%.0f".format(e.damage)} hp ${"%.0f".format(w.soldier.hp)}\n")
            if (e is Event.Kill) shotLog.append("L $seed $t KILL ${e.target}\n")
            if (e is Tell && e.act == Act.SHOT) shotLog.append("L $seed $t WARNING ${e.who}\n")
            if (e is app.sherdil.ai.minds.Changed && e.who !in guards) shotLog.append("L $seed $t STATE ${e.who} ${e.to::class.simpleName} ${e.why}\n")
        }
        for (e in w.events) if (e is Event.Kill) lives[e.target]?.let { l ->
            shotLog.append("M $level $name $seed ${e.target} ${w.tick} ${l.why()} dist ${"%.1f".format(l.last!!.metres)} reach ${"%.1f".format(l.last!!.reach)} afterfirst ${if (l.shotAt < 0) -1 else w.tick - l.shotAt} aftersaw ${if (l.saw < 0) -1 else w.tick - l.saw} warned ${l.warned} at ${"%.1f,%.1f".format(l.from.x, l.from.y)} ${l.last!!.state} ${l.last!!.step} cover ${l.last!!.cover} see ${l.ticksSee} noline ${l.noLine} nocone ${l.noCone} inreach ${l.inReach}\n")
        }
        if (w.events.any { it is Event.Shot && it.who == w.soldier.id }) for (f in w.foes) {
            val sense = app.sherdil.ai.senses.Senses.of(w)[f]
            if (f.id in guards || !f.hostile || sense.seesNow) continue
            val d = distance(f.pos, w.soldier.pos)
            val key = if (sense.far) "far" else if (d > f.kind.sight) "over45" else {
                val line = lineOfSight(w, f, w.soldier); val cone = app.sherdil.ai.senses.looksAt(f, w.soldier.pos)
                val h = sense.heard?.takeIf { it.tick == w.tick - 1 }
                "line${if (line) 1 else 0}cone${if (cone) 1 else 0}sleep${if (sense.asleep) 1 else 0}blur${h?.blur?.toInt() ?: "none"}"
            }
            told.merge(key, 1, Int::plus)
        }
        for (f in w.foes) if (f.id !in guards && f.hp > 0.0) {
            val p = prone.getOrPut(f.id) { IntArray(3) }
            if (f.stance == Stance.PRONE) { p[0]++; p[1]++; p[2] = maxOf(p[2], p[1]) } else p[1] = 0
        }
        if (w.soldier.hp < hp) lost += hp - w.soldier.hp
        hp = w.soldier.hp
        for (e in w.events) when {
            e is Tell && e.act == Act.SHOT -> tells++
            e is Event.Shot && e.who == w.soldier.id -> { mine++; if ((e.target != 0L && e.target !in guards)) near = maxOf(near, distance(e.from, e.to)) }
            e is Event.Shot -> { rounds++; fired += e.who
                val n = Night.of(w); val light = if (n.pressure != null && w.tick - n.pressure!! < FLARE_TICKS) "flare" else if (n.pressure == null) "before" else "dark"
                by.merge((groups[e.who] ?: "guard") + light, 1, Int::plus) }
            e is Event.Kill && (e.target != 0L && e.target !in guards) -> dead += e.target
        }
    }
    val w = a.world
    val end = when { w.soldier.hp <= 0.0 -> "DEAD"; w.status == Status.LOST -> "HUT"; w.status == Status.WON -> "WON"; a.view().step is Step.Collect -> "HELD"; else -> "TIMEOUT" }
    for ((id, l) in leavers) shotLog.append("K $level $name $seed $id ${groups[id]} after ${l.since - held} end ${l.end ?: "still"} ticks ${(if (l.till < 0) w.tick else l.till) - l.since} from ${"%.1f,%.1f".format(l.from.x, l.from.y)} d0 ${"%.1f".format(l.d0)} min ${"%.1f".format(l.minD)} walked ${"%.1f".format(l.walked)} line ${l.line} range ${l.range} infire ${l.inFire} shots ${l.shots} hits ${l.hits} athut ${l.atHut} last ${"%.1f,%.1f".format(l.last.x, l.last.y)} leaving ${l.out}\n")
    shotLog.append("Q $level $name $seed hints $hints hintticks $hintTicks begun ${heal[0]} done ${heal[1]} broken ${heal[2]}\n")
    return "$level $name $seed $end ${w.tick} $rounds $tells ${"%.1f".format(lost)} ${"%.1f".format(hp)} ${dead.size} ${dead.count { it !in fired }} ${w.foes.count { it.hostile && it.id !in guards }} $mine ${"%.1f".format(near)} ${"%.0f".format(hut())} ${w.fingerprint()} ${w.foes.count { it.surrendered }} ${w.foes.size} ${start.pause},${"%.1f".format(start.place.x)},${start.silent},${Night.of(w).pressure} ${by.entries.joinToString(";").ifEmpty { "-" }}\nD $level $name $seed ${dev.entries.joinToString(";") { "${it.key}=${it.value.joinToString(",")}" }}\nV $level $name $seed ${first.entries.joinToString(";") { "${it.key}=${it.value}" }.ifEmpty { "-" }}\nN $level $name $seed ${press.text()}\nE $level $name $seed $end ${a.view().step?.let { it::class.simpleName }} after ${Night.of(w).pressure?.let { w.tick - it }} me ${"%.1f,%.1f".format(w.soldier.pos.x, w.soldier.pos.y)} rounds ${w.soldier.gun?.rounds} left ${me.left} alive ${w.foes.count { it.hostile && it.hp > 0 && it.id !in guards }}\nF $level $name $seed ${prone.entries.joinToString(";") { "${it.key}=${it.value[0]},${it.value[2]}" }.ifEmpty { "-" }}\nI $level $name $seed foeticks $foeTicks moving $movingTicks openstill $openTicks flat $flatOpen steps ${steps.joinToString(";").ifEmpty { "-" }}\nY $level $name $seed ${firsts.entries.joinToString(";") { "${it.key}=${it.value.joinToString("|") { v -> v ?: "-" }}" }}\nU $level $name $seed hutlow ${"%.0f".format(hutLow)} fell ${w.status == Status.LOST && w.soldier.hp > 0.0} westnear $westNear nearest ${"%.1f".format(westNearest)} westatend $westAtEnd allatend $allAtEnd sent ${if (sent < 0) -1 else sent - (Night.of(w).pressure ?: 0)} trench ${if (trench < 0) -1 else trench - (Night.of(w).pressure ?: 0)}\nB $level $name $seed ${groups.entries.joinToString(";") { "${it.key}=${it.value}" }}\nH $level $name $seed ${told.entries.joinToString(";")}\n$shotLog".trimEnd()
}
object Spy { @JvmStatic fun main(args: Array<String>) {
    val only = System.getenv("SPY_ONLY")?.split(" "); val vary = System.getenv("SPY_VARY") != null
    val pool = Executors.newFixedThreadPool(4)
    val runs = Difficulty.entries.flatMap { level -> SEE.filterKeys { only == null || it in only }.filter { System.getenv("SPY_LEVELS")?.contains(level.name) ?: true }.flatMap { (name, kind) ->
        (args[0].toLong()..args[1].toLong()).map { seed -> pool.submit(Callable { night(level, name, kind, seed, vary) }) } } }
    runs.forEach { println(it.get()) }
    pool.shutdown()
    if (System.getenv("SPY_TWINS") != null) println("W twins played ${TWINS[0]} skipped ${TWINS[1]} enemyRounds ${TWINS[2]} endedInView ${TWINS[3]} cheats ${CHEATS.size}")
    CHEATS.take(3).forEach { println("C " + it.take(3000).replace("\n", "\nC ")) }
    if (MOVES.isNotEmpty()) println("W moves ${MOVES.size} metres ${"%.1f".format(MOVES.map { it[0] }.average())} ticks ${"%.0f".format(MOVES.map { it[1] }.average())}")
} }


private class Leaver(val since: Long, val from: Vec2, val d0: Double, val hp: Double) { var minD = 1e9; var last = from; var walked = 0.0; var line = 0; var range = 0; var inFire = 0; var shots = 0; var hits = 0; var end: String? = null; var till = -1L; var atHut = false; var out = false }
