package app.sherdil.ai.fight

import app.sherdil.ai.minds.Act
import app.sherdil.ai.minds.Acted
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.minds.Pose
import app.sherdil.ai.minds.State
import app.sherdil.ai.minds.Walk
import app.sherdil.ai.minds.cancelTell
import app.sherdil.ai.minds.face
import app.sherdil.ai.minds.mindOf
import app.sherdil.ai.minds.startTell
import app.sherdil.ai.senses.Senses
import app.sherdil.rules.DT
import app.sherdil.rules.Difficulty
import app.sherdil.rules.Digest
import app.sherdil.rules.Foe
import app.sherdil.rules.Gun
import app.sherdil.rules.Posture
import app.sherdil.rules.Stance
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.Vec2
import app.sherdil.rules.Weapon
import app.sherdil.rules.World
import app.sherdil.rules.bulletPath
import app.sherdil.rules.distance
import app.sherdil.rules.eyes
import app.sherdil.rules.headingOf
import app.sherdil.rules.hitChance
import app.sherdil.rules.minus
import app.sherdil.rules.pace
import app.sherdil.rules.shootAt
import app.sherdil.rules.times
import app.sherdil.rules.trigger
import app.sherdil.rules.tuned
import app.sherdil.rules.turn
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/** He shows himself this long before the first round of an aimed burst, so the player can answer. On an easier level it is longer. */
private val Difficulty.tellSeconds get() = when (this) {
    Difficulty.RANGROOT -> 1.1
    Difficulty.JAWAN -> 0.8
    Difficulty.COMMANDO -> 0.65
    Difficulty.SHERDIL -> 0.6
}

/** Before a blind burst. */
private const val BLIND_TELL_SECONDS = 0.5

/** The ticks of his warning before he aims. */
private fun tellTicks(world: World) = seconds(world.options.difficulty.tellSeconds)
private const val LEAST_DOWN = 0.8
private const val MOST_DOWN = 1.6

/** Without cover he goes on this soon while he sees the soldier. */
private const val OPEN_SECONDS = 0.4

/** On his way to cover he looks round so often, and goes to other cover that hides him this much sooner. */
private const val GLANCE_TICKS = 3L
private const val SOONER_SECONDS = 0.5

/** He looks this long for someone he does not see at once. */
private const val LOOK_TICKS = TICKS_PER_SECOND / 2

/** Ticks of a warning in which he must see the soldier, or else a soldier who ducks before the first round is safe. More than half. */
private fun earnedTicks(world: World, blind: Boolean) = (if (blind) seconds(BLIND_TELL_SECONDS) else tellTicks(world)) / 2 + 1

/** So often he fires blind of his own accord after he has lost sight of the soldier. */
private const val BLIND_BURSTS = 2

/** Up for so long without seeing the soldier, he needs his reaction time again. */
private const val FORGOTTEN_TICKS = 2 * TICKS_PER_SECOND

/** Metres that bring him nearer in one tick, or else something is in his way. */
private const val LEAST_STEP = 0.01

/** Nobody fires farther than this beside the way he looks. Five degrees. */
private const val AIMED_ANGLE = PI / 36

/** Nobody is sure to hit or to miss, as in the rules. */
private const val LEAST_CHANCE = 0.02
private const val MOST_CHANCE = 0.95

/** What he is doing: on his way to cover, hidden, up and looking, up with his warning running, or firing. */
internal enum class Step { RUN, DOWN, LOOK, TELL, FIRE }

/** Where one man stands in his fight. */
internal data class Plan(
    val step: Step,
    /** The cover he uses now, or null when he fights in the open until he finds some. A new order counts only once he is down. */
    val spot: Spot? = null,
    /** What is left of a wait. */
    val ticks: Int = 0,
    /** The rounds of this burst that are gone. */
    val fired: Int = 0,
    /** This burst goes to the last place he knew, unless he sees the soldier in time. */
    val blind: Boolean = false,
    /** Blind bursts since he last saw the soldier. */
    val sprayed: Int = 0,
    /** Ticks he was up or in the open and did not see the soldier. Time down behind cover does not count. */
    val unseen: Int = 0,
    /** Ticks of this warning in which he saw the soldier. */
    val seen: Int = 0,
    /** He finishes this burst. While he does not see the soldier, it goes to the place where he saw him last. */
    val kept: Boolean = false,
    /** He chose this cover himself, for want of a good place, so on his way there he may choose another. */
    val own: Boolean = false,
    /** Before this tick he does not fire at all. */
    val ready: Long,
) {
    fun digest(into: Digest) = with(into) {
        add(step)
        addOptional(spot) { it.digest(this) }
        add(own)
        add(ticks)
        add(fired)
        add(blind)
        add(sprayed)
        add(unseen)
        add(seen)
        add(kept)
        add(ready)
    }
}

internal fun seconds(seconds: Double) = (seconds * TICKS_PER_SECOND).roundToInt()

/** One tick of a man who is near and may fight. Everything he does follows from the last place he knew. */
internal fun fight(world: World, fighting: Fighting, foe: Foe) {
    val mind = mindOf(world, foe)
    val threat = threatTo(world, foe)
    if (threat == null) {
        fighting.standDown(foe)
        return
    }
    mind.taken = true
    foe.velocity = Vec2(0.0, 0.0)
    val fighter = fighting[foe]
    if (fighter.busy) {
        pause(world, fighting, foe, threat)
        return
    }
    if ((world.tick + foe.id) % GLANCE_TICKS == 0L && fighting.mayGlance(world)) glance(world, fighting, foe, threat)
    val old = fighter.plan
    // An order that is no good changes nothing for him.
    if (old != null && fighter.spot != old.spot && fighter.spot?.let { isGood(world, foe, threat, it) } == false) fighter.spot = old.spot
    val alert = mind.state is State.Alert
    val covered = alert && old?.step == Step.DOWN && old.spot == fighter.spot &&
        if (old.spot != null) distance(foe.pos, old.spot.at) <= THERE_METRES else hides(world, foe.pos, threat)
    if (covered && !mind.slowed) moveUp(world, fighting, foe, threat)
    val again = when {
        old == null -> true
        // Every far shot is heard at a slightly different place. He finishes his run, or he would go to and fro.
        alert && old.step == Step.RUN && old.spot != null && old.spot == fighter.spot && world.cover.any { it.id == old.spot.cover } -> false
        // A burst in the air is finished and a warning is not.
        old.spot != null && !protects(world, threat, old.spot) -> old.step != Step.FIRE
        // Without a new place he is told to choose again, and he keeps his own until it is his turn.
        // In the open an order also finds a man who only looks.
        old.spot != fighter.spot -> (old.step !in UP || old.spot == null && old.step == Step.LOOK) && (fighter.spot != null || fighting.mayChoose(world, foe, threat))
        else -> old.spot == null && old.step != Step.TELL && old.step != Step.FIRE && fighting.mayChoose(world, foe, threat)
    }
    val gun = fighting.gunOf(world, foe)
    val plan = (if (again) begin(world, fighting, foe, threat) else checkNotNull(old)).look(world, foe, fighter, gun)
        // Nobody fires at a man he has not even noticed. His reaction time begins when he does.
        .let { if (alert) it.copy(step = if (it.step in UP) Step.DOWN else it.step, unseen = 0, ready = world.tick + maxOf(reaction(world, foe), tellTicks(world) + 1)) else it }
    // The first round of a burst leaves in the tick in which his warning ends.
    val fires = plan.step == Step.FIRE || plan.step == Step.TELL && world.events.any { it == Acted(foe.id, Act.SHOT) }
    if (!fires) trigger(gun, held = false)
    // Far shots reach him where he has found no cover.
    val open = plan.step == Step.DOWN && plan.spot == null
    val exposed = open && alert
    val dashes = open && !covered && fighter.tried != null && (alert || !Senses.of(world)[foe].seesNow && isUnderFarFire(world, foe, threat)) &&
        !hides(world, foe.pos, threat)
    if (!dashes && !covered) fighter.dash = null
    val runs = dashes && dash(world, fighting, foe, threat)
    fighter.plan = plan
    if (!runs && plan.step != Step.RUN && threat != foe.pos) face(world, foe, headingOf(threat - foe.pos))
    fighter.plan = if (runs) plan else when (plan.step) {
        // His mind has already moved him in the tick in which the fight takes him over. A dash never begins with a step.
        Step.RUN -> if (alert && old == null) plan else run(world, foe, fighter, plan, threat)
        Step.DOWN -> hide(world, fighting, foe, plan, gun, threat)
        Step.LOOK -> look(world, foe, fighter, plan, gun, threat)
        Step.TELL -> if (fires) fire(world, foe, fighter, plan.copy(step = Step.FIRE, kept = plan.seen >= earnedTicks(world, plan.blind) || shotChance(world, foe, gun) > 0.0), gun, threat) else plan
        Step.FIRE -> fire(world, foe, fighter, plan, gun, threat)
    }
    val now = fighter.plan
    val hidden = now?.step == Step.DOWN && now.spot != null && distance(foe.pos, now.spot.at) <= THERE_METRES
    // In the open he kneels between his bursts.
    val low = hidden || !runs && now?.step == Step.DOWN && now.spot == null
    val flat = exposed && !runs
    mind.pose = if (flat) Pose.LIE else if (low) Pose.KNEEL else Pose.AIM
    foe.stance = if (flat) Stance.PRONE else if (low) Stance.CROUCH else Stance.STAND
    // He can be hit beside his cover until he is behind it again.
    foe.posture = if (now?.spot != null && now.step != Step.RUN && !hidden) Posture.PEEK else Posture.OPEN
}

/** What his eyes change in his plan before he does anything. */
private fun Plan.look(world: World, foe: Foe, fighter: Fighter, gun: Gun): Plan {
    if (!Senses.of(world)[foe].seesNow) return if (foe.stance == Stance.STAND || spot == null) copy(unseen = unseen + 1) else this
    // Once he sees the soldier, whatever he meant to fire blind is an ordinary burst, and an order for more is over.
    val drops = blind && shotChance(world, foe, gun) > 0.0
    if (drops) {
        fighter.blind = false
        foe.aiming = true
    }
    val aimed = (if (drops) copy(blind = false, sprayed = 0) else this).let { if (step == Step.TELL) it.copy(seen = seen + 1) else it }
    if (unseen < FORGOTTEN_TICKS) return aimed.copy(unseen = 0)
    // After so long it is as if he noticed him for the first time, and an old warning is worth nothing.
    if (step in UP) foe.aiming = false
    return aimed.copy(step = if (step in UP) Step.LOOK else step, fired = 0, blind = false, unseen = 0, seen = 0, ready = world.tick + reaction(world, foe))
}

private fun reaction(world: World, foe: Foe) = seconds(tuned(foe.kind, world.options.difficulty).react)

private val UP = setOf(Step.LOOK, Step.TELL, Step.FIRE)

/** He stands with his hands full. Whatever he had begun above his cover is over, and a run waits. */
private fun pause(world: World, fighting: Fighting, foe: Foe, threat: Vec2) {
    val fighter = fighting[foe]
    fighter.busy = false
    if (fighter.plan?.spot?.let { protects(world, threat, it) } == false) {
        fighter.spot = null
        fighter.blind = false
        fighter.plan = fighter.plan?.copy(spot = null)
    }
    fighter.plan = fighter.plan?.let { if (it.step in UP) it.copy(step = Step.DOWN, ticks = seconds(LEAST_DOWN), fired = 0, blind = false, seen = 0) else it }
    trigger(fighting.gunOf(world, foe), held = false)
    foe.stance = Stance.STAND
    foe.posture = Posture.OPEN
    foe.aiming = false
}

/** He goes where he was sent, or else to the best cover he finds himself. If there is none he fights on where he is. */
private fun begin(world: World, fighting: Fighting, foe: Foe, threat: Vec2): Plan {
    val fighter = fighting[foe]
    val old = fighter.plan
    val ordered = fighter.spot?.takeIf { isGood(world, foe, threat, it) }
    val spot = ordered ?: if (fighting.mayChoose(world, foe, threat)) fighting.choose(world, foe, threat) else null
    fighter.spot = spot
    if (spot == null && old != null && old.spot == null) return old
    // Whoever was told to leave a good place does not turn back to it.
    val leaves = old?.spot != null && protects(world, threat, old.spot)
    if (old?.step == Step.TELL) cancelTell(world, foe)
    if (old?.spot != null && ordered == null) fighter.blind = false
    foe.aiming = false
    return Plan(
        if (spot != null) Step.RUN else Step.DOWN, spot, own = ordered == null && !leaves, ready = old?.ready ?: (world.tick + reaction(world, foe)),
        sprayed = old?.sprayed ?: 0, unseen = old?.unseen ?: 0,
    )
}

/** On his way to cover that he chose himself he may see better cover. Whoever keeps out of a man's front goes on. */
private fun glance(world: World, fighting: Fighting, foe: Foe, threat: Vec2) {
    val fighter = fighting[foe]
    val plan = fighter.plan ?: return
    if (plan.step != Step.RUN || !plan.own || plan.spot == null || plan.spot != fighter.spot || fighter.avoid != null) return
    val spot = fighting.chooseSooner(world, foe, threat, plan.spot, SOONER_SECONDS) ?: return
    fighter.spot = spot
    fighter.plan = plan.copy(spot = spot)
}

private fun run(world: World, foe: Foe, fighter: Fighter, plan: Plan, threat: Vec2): Plan {
    val spot = plan.spot ?: return duck(world, foe, fighter, plan)
    return when (followPath(world, foe, spot.at, foe.kind.speed)) {
        Walk.WALKING -> plan
        Walk.ARRIVED -> duck(world, foe, fighter, plan)
        Walk.STUCK -> {
            fighter.spot = null
            fighter.tried = Tried(world.tick, threat)
            duck(world, foe, fighter, plan.copy(spot = null))
        }
    }
}

/** Down for a while. */
private fun duck(world: World, foe: Foe, fighter: Fighter, plan: Plan): Plan {
    foe.aiming = false
    val rest = seconds(if (fighter.holds) LEAST_DOWN else world.rng.between(LEAST_DOWN, MOST_DOWN))
    return plan.copy(step = Step.DOWN, ticks = rest, fired = 0, blind = false, seen = 0)
}

/** Hidden, or on his knee in the open, he waits and changes an empty magazine. He never rises with an empty gun. */
private fun hide(world: World, fighting: Fighting, foe: Foe, plan: Plan, gun: Gun, threat: Vec2): Plan {
    // His time down begins on the tick after he is behind his cover.
    val from = foe.pos
    if (plan.spot != null) {
        val there = step(world, foe, plan.spot.at)
        if (!there) return plan
        // Something stands in his way, so he looks for another place and stays low here until then.
        if (distance(foe.pos, plan.spot.at) > THERE_METRES) {
            fighting[foe].spot = null
            return plan.copy(spot = null)
        }
        if (foe.pos != from) return plan
    }
    val loaded = gun.rounds > 0 || fighting.reload(world, foe, gun)
    val sees = Senses.of(world)[foe].seesNow
    val left = if (plan.spot == null && sees) min(plan.ticks, seconds(OPEN_SECONDS)) else plan.ticks
    // The first shot waits for his reaction, and the warning before it is part of that.
    // While rounds keep him down he does not rise.
    if (!loaded || left > 1 || mindOf(world, foe).slowed || world.tick + tellTicks(world) < plan.ready) return plan.copy(ticks = left - 1)
    return look(world, foe, fighting[foe], plan.copy(step = Step.LOOK, ticks = LOOK_TICKS), gun, threat)
}

/** Up beside or above his cover. He warns only when he sees someone he can hit. */
private fun look(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun, threat: Vec2): Plan {
    val spot = plan.spot
    if (gun.rounds == 0) return duck(world, foe, fighter, plan)
    if (spot != null && !step(world, foe, spot.peek)) return plan
    foe.stance = Stance.STAND
    // A slow man may never catch up with someone who walks round him, so he goes on turning in cover.
    if (!faces(foe, threat)) return if (plan.ticks > 1) plan.copy(ticks = plan.ticks - 1) else duck(world, foe, fighter, plan)
    if (Senses.of(world)[foe].seesNow && world.tick + tellTicks(world) < plan.ready) return plan
    // As long as he waits for his first turn to look for cover he begins nothing that would keep him here.
    if (spot == null && fighter.tried == null) return plan
    if (shotChance(world, foe, gun) > 0.0 && startTell(world, foe, Act.SHOT, world.options.difficulty.tellSeconds)) {
        foe.aiming = true
        fighter.blind = false
        return plan.copy(step = Step.TELL, sprayed = 0)
    }
    if (plan.ticks > 1) return plan.copy(ticks = plan.ticks - 1)
    val lost = mindOf(world, foe).state is State.Lost
    val sprays = !Senses.of(world)[foe].seesNow && (fighter.blind || fighter.holds || lost && plan.sprayed < BLIND_BURSTS)
    if (!sprays || blindChance(world, foe, gun, threat) <= 0.0 || !startTell(world, foe, Act.SHOT, BLIND_TELL_SECONDS)) {
        return duck(world, foe, fighter, plan)
    }
    fighter.blind = false
    return plan.copy(step = Step.TELL, blind = true, sprayed = plan.sprayed + 1)
}

/**
 * One tick of a burst with the common trigger. He ducks on the tick after it. It ends early when he has nobody to hit or
 * nothing to fire. A soldier who ducks after the first round or late in the warning does not end it.
 */
private fun fire(world: World, foe: Foe, fighter: Fighter, plan: Plan, gun: Gun, threat: Vec2): Plan {
    val chance = shotChance(world, foe, gun)
    var left = gun.weapon.burstRounds - plan.fired
    val blind = (plan.blind || plan.kept && world.soldier.hp > 0.0) && chance <= 0.0 && blindChance(world, foe, gun, threat) > 0.0
    if (left == 0 || !faces(foe, threat) || chance <= 0.0 && !blind || gun.rounds == 0) {
        trigger(gun, held = false)
        return duck(world, foe, fighter, plan)
    }
    trigger(gun, held = true) {
        gun.rounds--
        left--
        if (blind) blindRound(world, foe, gun, threat) else shootAt(world, foe, gun.weapon, world.soldier, chance, gun)
        left > 0 && gun.rounds > 0 && world.soldier.hp > 0.0
    }
    return plan.copy(fired = gun.weapon.burstRounds - left)
}

/** Whether he looks at a place closely enough to fire at it. */
private fun faces(foe: Foe, at: Vec2) = at == foe.pos || abs(turn(foe.heading, headingOf(at - foe.pos))) <= AIMED_ANGLE

/** The barrel of a standing man is lower than his eyes. */
private const val MUZZLE_METRES = 1.4

/**
 * Whether a round from his barrel gets over what stands between them, so that nobody fires into the wall that he looks over.
 * On a raised floor his barrel leans over the edge with him.
 */
internal fun muzzleIsFree(world: World, foe: Foe, weapon: Weapon): Boolean {
    val soldier = world.soldier
    if (foe.stance != Stance.STAND || foe.raised != 0.0 || soldier.raised != 0.0) return true
    return !bulletPath(world, foe.pos, MUZZLE_METRES, soldier.pos, soldier.eyes, weapon.penetration).blocked
}

/** The common accuracy rule times his skill. Zero when he does not see a living man there or his barrel is blocked. */
internal fun shotChance(world: World, foe: Foe, gun: Gun): Double {
    if (!Senses.of(world)[foe].seesNow || world.soldier.hp <= 0.0 || !muzzleIsFree(world, foe, gun.weapon)) return 0.0
    val chance = hitChance(world, foe, world.soldier, gun.weapon, gun.bloom) * tuned(foe.kind, world.options.difficulty).skill
    return if (chance > 0.0) chance.coerceIn(LEAST_CHANCE, MOST_CHANCE) * steadiness(world, foe) else 0.0
}

/** A man whom rounds keep down hits half as often. */
internal fun steadiness(world: World, foe: Foe) = if (Minds.of(world)[foe].slowed) 0.5 else 1.0

/** Steps sideways without turning. True once he is there. */
private fun step(world: World, foe: Foe, to: Vec2): Boolean {
    val rest = distance(foe.pos, to)
    if (rest <= THERE_METRES) return true
    sidestep(world, foe, to, min(1.0, world.pace(foe, foe.kind.speed) * DT / rest))
    // Something that blocks him can still let him slide to and fro.
    return distance(foe.pos, to).let { it <= THERE_METRES || it > rest - LEAST_STEP }
}
