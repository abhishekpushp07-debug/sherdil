package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Digest
import app.sherdil.rules.Feed
import app.sherdil.rules.Foe
import app.sherdil.rules.Gun
import app.sherdil.rules.Posture
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.World
import app.sherdil.rules.distance
import app.sherdil.rules.headingOf
import app.sherdil.rules.hitChance
import app.sherdil.rules.minus
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import app.sherdil.rules.trigger
import app.sherdil.rules.tuned
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sign

/** He shows himself this long before his first shot, so the player can answer. */
private const val TELL_SECONDS = 0.5
private const val LEAST_DOWN = 0.8
private const val MOST_DOWN = 1.6

/** He looks this long for someone he does not see at once. */
private const val LOOK_TICKS = TICKS_PER_SECOND / 2

/** So often he fires blind of his own accord after he has lost sight of the soldier. */
private const val BLIND_BURSTS = 2

/** Half a turn takes a second, as in N022. */
private const val TURN_PER_TICK = PI / TICKS_PER_SECOND

/** What he is doing: on his way to cover, hidden, up and looking, up with his warning running, or firing. */
internal enum class Step { RUN, DOWN, LOOK, TELL, FIRE }

/** Where one man stands in his fight. */
internal data class Plan(
    val step: Step,
    /** The cover he uses now, or null when he fights in the open. A new order counts only once he is down. */
    val spot: Spot? = null,
    /** What is left of a wait. */
    val ticks: Int = 0,
    /** It is not his turn to choose cover yet, so he fights from where he stands until then. */
    val waits: Boolean = false,
    /** The rounds of this burst that are gone. */
    val fired: Int = 0,
    /** This burst goes to the last place he knew, unless he sees the soldier in time. */
    val blind: Boolean = false,
    /** Blind bursts since he last saw the soldier. */
    val sprayed: Int = 0,
    /** Before this tick he does not fire at all. */
    val ready: Long,
) {
    fun digest(into: Digest) = with(into) {
        add(step)
        addOptional(spot) { it.digest(this) }
        add(ticks)
        add(waits)
        add(fired)
        add(blind)
        add(sprayed)
        add(ready)
    }
}

private fun seconds(seconds: Double) = (seconds * TICKS_PER_SECOND).roundToInt()

/** One tick of a man who is near and may fight. Everything he does follows from the last place he knew. */
internal fun fight(world: World, fighting: Fighting, foe: Foe) {
    val mind = mindOf(world, foe)
    val threat = when (val state = mind.state) {
        is State.Combat -> state.lastKnown
        is State.Lost -> state.lastKnown
        else -> null
    }
    if (threat == null) {
        fighting.standDown(foe)
        return
    }
    mind.taken = true
    foe.velocity = Vec2(0.0, 0.0)
    val fighter = fighting[foe]
    if (fighter.busy) {
        pause(world, fighting, foe)
        return
    }
    val old = fighter.plan
    val again = old == null || old.step !in UP && (old.spot != fighter.spot || old.waits && fighting.canChoose)
    val plan = if (again) begin(world, fighting, foe, threat) else checkNotNull(old)
    val gun = fighting.gunOf(world, foe)
    if (plan.step != Step.FIRE) trigger(gun, held = false)
    if (plan.step != Step.RUN && threat != foe.pos) face(foe, headingOf(threat - foe.pos))
    fighter.plan = when (plan.step) {
        Step.RUN -> run(world, foe, fighter, plan, gun)
        Step.DOWN -> hide(world, foe, plan, gun)
        Step.LOOK -> look(world, foe, fighter, plan, gun, threat)
        Step.TELL -> if (world.events.any { it == Acted(foe.id, Act.SHOT) }) fire(world, foe, fighter, plan.copy(step = Step.FIRE), gun, threat) else plan
        Step.FIRE -> fire(world, foe, fighter, plan, gun, threat)
    }
    val down = fighter.plan?.run { step == Step.DOWN && spot != null } == true
    mind.pose = if (down) Pose.KNEEL else Pose.AIM
    foe.stance = if (down) Stance.CROUCH else Stance.STAND
    foe.posture = if (fighter.plan?.run { step in UP && spot != null } == true) Posture.PEEK else Posture.OPEN
}

private val UP = setOf(Step.LOOK, Step.TELL, Step.FIRE)

/** He stands with his hands full. Whatever he had begun above his cover is over, and a run waits. */
private fun pause(world: World, fighting: Fighting, foe: Foe) {
    val fighter = fighting[foe]
    fighter.busy = false
    fighter.plan = fighter.plan?.let { if (it.step in UP) it.copy(step = Step.DOWN, ticks = seconds(LEAST_DOWN), fired = 0, blind = false) else it }
    trigger(fighting.gunOf(world, foe), held = false)
    foe.stance = Stance.STAND
    foe.posture = Posture.OPEN
    foe.aiming = false
}

/** He goes where he was sent, or else to the best cover he finds himself. */
private fun begin(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Plan {
    val fighter = fighting[foe]
    val ordered = fighter.spot?.takeIf { isGood(world, foe, threat, it) }
    val waits = ordered == null && !fighting.canChoose
    val spot = ordered ?: if (waits) null else fighting.choose(world, foe, threat)
    fighter.spot = spot
    foe.aiming = false
    val ready = fighter.plan?.ready ?: (world.tick + seconds(tuned(foe.kind, world.options.difficulty).react))
    return Plan(if (spot != null) Step.RUN else Step.DOWN, spot, waits = waits, ready = ready)
}

private fun run(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun): Plan {
    val spot = plan.spot ?: return duck(world, foe, fighter, plan, gun)
    return when (followPath(world, foe, spot.at, foe.kind.speed)) {
        Walk.WALKING -> plan
        Walk.ARRIVED -> duck(world, foe, fighter, plan, gun)
        Walk.STUCK -> {
            fighter.spot = null
            duck(world, foe, fighter, plan.copy(spot = null), gun)
        }
    }
}

/** Down for a while, and at least until an empty magazine is changed. */
private fun duck(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun): Plan {
    foe.aiming = false
    val rest = seconds(if (fighter.holds) LEAST_DOWN else world.rng.between(LEAST_DOWN, MOST_DOWN))
    val refill = if (gun.rounds > 0) 0 else seconds(gun.weapon.run { if (feed == Feed.PER_ROUND) reload * magazine else reload })
    return plan.copy(step = Step.DOWN, ticks = max(rest, refill), fired = 0, blind = false)
}

private fun hide(world: World, foe: Foe, plan: Plan, gun: Gun): Plan {
    plan.spot?.let { step(world, foe, it.at) }
    // The first shot waits for his reaction, and the warning before it is part of that.
    if (plan.ticks > 1 || world.tick + seconds(TELL_SECONDS) < plan.ready) return plan.copy(ticks = plan.ticks - 1)
    if (gun.rounds == 0) {
        gun.rounds = gun.weapon.magazine
        gun.warned = false
    }
    return plan.copy(step = Step.LOOK, ticks = LOOK_TICKS)
}

/** Up beside or above his cover. He warns only when he sees someone he can hit. */
private fun look(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun, threat: Vec2): Plan {
    val spot = plan.spot
    if (spot != null && !step(world, foe, spot.peek)) return plan
    foe.stance = Stance.STAND
    if (chance(world, foe, gun) > 0.0 && startTell(world, foe, Act.SHOT, TELL_SECONDS)) {
        foe.aiming = true
        fighter.blind = false
        return plan.copy(step = Step.TELL, sprayed = 0)
    }
    if (plan.ticks > 1) return plan.copy(ticks = plan.ticks - 1)
    val lost = mindOf(world, foe).state is State.Lost
    val sprays = !Senses.of(world)[foe].seesNow && (fighter.blind || fighter.holds || lost && plan.sprayed < BLIND_BURSTS)
    if (!sprays || blindChance(world, foe, gun, threat) <= 0.0 || !startTell(world, foe, Act.SHOT, TELL_SECONDS)) {
        return duck(world, foe, fighter, plan, gun)
    }
    fighter.blind = false
    return plan.copy(step = Step.TELL, blind = true, sprayed = plan.sprayed + 1)
}

/** One tick of a burst with the common trigger. He ducks on the tick after it. It ends early when he has nobody to hit or nothing to fire. */
private fun fire(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun, threat: Vec2): Plan {
    val chance = chance(world, foe, gun)
    var left = gun.weapon.burstRounds - plan.fired
    val blind = plan.blind && chance <= 0.0 && blindChance(world, foe, gun, threat) > 0.0
    if (left == 0 || chance <= 0.0 && !blind || gun.rounds == 0) {
        trigger(gun, held = false)
        return duck(world, foe, fighter, plan, gun)
    }
    trigger(gun, held = true) {
        gun.rounds--
        left--
        if (blind) blindRound(world, foe, gun, threat) else shootAt(world, foe, gun.weapon, world.soldier, chance, gun.serial)
        left > 0 && gun.rounds > 0 && world.soldier.hp > 0.0
    }
    return plan.copy(fired = gun.weapon.burstRounds - left)
}

/** The common accuracy rule times his skill. Zero when he does not see a living man there. */
private fun chance(world: World, foe: Foe, gun: Gun): Double {
    if (!Senses.of(world)[foe].seesNow || world.soldier.hp <= 0.0) return 0.0
    return hitChance(world, foe, world.soldier, gun.weapon, gun.bloom) * tuned(foe.kind, world.options.difficulty).skill
}

/** Steps sideways without turning. True once he is there. */
private fun step(world: World, foe: Foe, to: Vec2): Boolean {
    val rest = distance(foe.pos, to)
    if (rest <= THERE_METRES) return true
    return !sidestep(world, foe, to, min(1.0, foe.kind.speed * DT / rest)) || distance(foe.pos, to) <= THERE_METRES
}

private fun face(foe: Foe, heading: Double) {
    val rest = turn(foe.heading, heading)
    foe.heading = if (abs(rest) <= TURN_PER_TICK) heading else foe.heading + sign(rest) * TURN_PER_TICK
}
