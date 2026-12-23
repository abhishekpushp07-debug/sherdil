package app.sherdil.rules

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/** How far a piece of cover may be from the soldier's centre to its edge for him to use it, in metres. */
const val COVER_REACH = 0.8

/** The time to rise and to duck. */
val PEEK_TICKS = ceil(0.2 * TICKS_PER_SECOND).toInt()
val DUCK_TICKS = ceil(0.15 * TICKS_PER_SECOND).toInt()

/** How far he steps out past high cover, in metres. */
private const val STEP_ASIDE = 0.6
private val SIDES = intArrayOf(1, -1)

/** What is left of his hit chance when he only holds the gun out. */
private const val BLIND = 0.3

/** Cover protects this far to either side of its front, in radians. */
internal const val HALF_ARC = PI / 3

/** How a soldier uses cover: not at all, hidden behind it, or up to look and shoot. */
enum class Guard { OPEN, DUCKED, PEEKING }

/** What his hands can do, and whether he can do it without showing himself. Healing and throwing ask here once they exist. */
enum class Handwork(val allowedDucked: Boolean) { RELOAD(true), SWAP(true), HEAL(true), THROW(false) }

/** How the soldier uses the piece of cover he is behind. */
data class Shelter(
    val cover: Long,
    /** From him to the piece. This side is protected, wherever he looks. */
    val heading: Double,
    val guard: Guard,
    /** How long he has been rising or ducking. */
    val ticks: Int = 0,
    /** How he stood before he ducked. He goes back to it when he leaves. */
    val before: Stance = Stance.STAND,
    /** The last foe he aimed at. */
    val mark: Long? = null,
    /** Which way he steps out past high cover: 1 to the right of the heading, -1 to the left, 0 not at all. */
    val side: Int = 0,
    /** How far he has stepped out so far. */
    val lean: Vec2 = Vec2(0.0, 0.0),
    /** He rolled in here without the button, so he stays down until it is pressed and let go. */
    val waits: Boolean = false,
) {
    internal fun digest(into: Digest) = with(into) {
        add(cover)
        add(heading)
        add(guard)
        add(ticks)
        add(before)
        addOptional(mark) { add(it) }
        add(side)
        add(lean)
        add(waits)
    }
}

val Soldier.guard get() = shelter?.guard ?: Guard.OPEN

/**
 * He is down, or on his way down since the button was pressed, so he aims at nobody. He can be hit as before until he is down,
 * and only then does he fire blind.
 */
internal val Soldier.goesDown get() = shelter?.let { it.guard == Guard.DUCKED || it.ticks > 0 } == true

/** A piece of cover close enough to use, and the direction to its nearest point, one metre long. */
class Reach(val piece: Cover, val front: Vec2)

/** Whether it rises at least as far above his feet as low cover does. On a roof the walls below him do not. */
private fun Cover.shields(raised: Double) = kind.height.metres - raised >= CoverHeight.LOW.metres - HAIR

/** The nearest piece that shields him and whose edge is within reach. The lowest id wins a tie. */
fun coverInReach(world: World, at: Vec2, raised: Double = 0.0): Reach? =
    nearestInReach(world, at, raised) { true }?.let { Reach(it, it.frontFrom(at)) }

internal inline fun nearestInReach(world: World, at: Vec2, raised: Double, fits: (Cover) -> Boolean): Cover? {
    var best: Cover? = null
    var least = 0.0
    val reach = COVER_REACH + HAIR
    // Lines along two sides of the square around him cross every cell of the grid that the square touches.
    for (side in -1..1 step 2) {
        val y = at.y + side * reach
        for (piece in world.grid.along(Vec2(at.x - reach, y), Vec2(at.x + reach, y))) {
            val gap = piece.shape.gap(at)
            if (gap > reach || !piece.shields(raised) || !fits(piece)) continue
            if (best == null || gap < least - HAIR || gap <= least + HAIR && piece.id < best.id) {
                best = piece
                least = gap
            }
        }
    }
    return best
}

/** One metre from there towards the nearest point of the piece, or towards its middle from inside. */
internal fun Cover.frontFrom(at: Vec2): Vec2 {
    val towards = (if (at in shape) shape.middle else shape.nearest(at)) - at
    val length = towards.length
    // Exactly in the middle every direction is as good. Dividing keeps a front along an axis exact.
    return if (length > 0.0) Vec2(towards.x / length, towards.y / length) else forward(0.0)
}

private val Shape.middle get() = when (this) {
    is Shape.Circle -> Vec2(x, y)
    is Shape.Box -> Vec2(x + w / 2, y + h / 2)
}

/** The closest place in or on the shape. */
internal fun Shape.nearest(to: Vec2) = when (this) {
    is Shape.Circle -> if (to in this) to else between(middle, to, r / distance(middle, to))
    is Shape.Box -> Vec2(to.x.coerceIn(x, x + w), to.y.coerceIn(y, y + h))
}

/** Metres from a place to the edge of the shape, and 0 inside it. */
fun Shape.gap(at: Vec2) = distance(at, nearest(at))

/** Holding the button ducks him behind whatever is in reach, and letting go raises him. The cover then decides his stance. */
internal fun takeCover(world: World) {
    val soldier = world.soldier
    val held = world.controls.aad
    val old = soldier.shelter
    // The wall beside a stair would hold everybody who walks up it.
    if (world.onStair(soldier.pos, soldier.raised)) {
        if (old != null) leaveCover(world, old)
        return
    }
    // A floor may have lifted him above it.
    if (old != null && world.cover.find { it.id == old.cover }?.shields(soldier.raised) == false) return leaveCover(world, old)
    if (old != null) use(world, old.after(held).copy(mark = soldier.aim.target ?: old.mark))
    else if (held && !soldier.carried) nearestInReach(world, soldier.pos, soldier.raised) { true }?.let { duckBehind(world, it, waits = false) }
}

/**
 * He rolled there to hide, so nobody has to press anything. But no cover holds a man whose stick is about to take him past
 * it. With the stick held he takes what is nearest a little farther on, if that or a piece it joins is in reach already.
 */
internal fun duckAfterRoll(world: World) {
    val stick = Vec2(world.controls.mx, world.controls.my)
    val at = world.soldier.pos
    val raised = world.soldier.raised
    val piece = if (world.controls.aad || stick.length < Stick.WALK) nearestInReach(world, at, raised) { true } else {
        val end = slide(world, at, stick * (2 * COVER_REACH / stick.length), raised).end
        val here = world.cover.filter { it.shape.gap(at) <= COVER_REACH + HAIR }
        val there = nearestInReach(world, end, raised) { next -> here.any { touching(it.shape, next.shape) } }
        there?.let { nearestInReach(world, at, raised) { touching(it.shape, there.shape) } }
    }
    if (piece != null) duckBehind(world, piece, waits = true)
}

private fun duckBehind(world: World, piece: Cover, waits: Boolean) {
    val soldier = world.soldier
    val before = soldier.change?.to ?: soldier.stance
    use(world, Shelter(piece.id, headingOf(piece.frontFrom(soldier.pos)), Guard.DUCKED, before = before, mark = soldier.aim.target, waits = waits))
}

private fun use(world: World, shelter: Shelter) {
    val soldier = world.soldier
    val ducked = shelter.guard == Guard.DUCKED
    if (soldier.guard != shelter.guard) world.events += if (ducked) Event.Ducked else Event.Peeked
    soldier.shelter = shelter
    soldier.change = null
    soldier.stance = if (ducked) Stance.CROUCH else Stance.STAND
}

/**
 * The stick takes him along his cover or away from it. When it rests he steps out past the edge. A stick held into the
 * wall is not at rest, or he would slip round the end. The held button always brings him back.
 */
internal fun followCover(world: World) {
    val soldier = world.soldier
    val shelter = soldier.shelter ?: return
    // Wherever he walks to is his new place, so he never comes back through a wall.
    val resting = world.controls.aad || Vec2(world.controls.mx, world.controls.my).length < Stick.WALK
    if (soldier.gait != Gait.STILL) settleAt(world, shelter) else if (resting) stepAside(world, shelter)
    if (comeClear(world)) soldier.shelter?.let { settleAt(world, it) }
    soldier.shelter?.let { if (it.guard == Guard.DUCKED) soldier.heading = it.heading }
}

/** Makes where he stands his place behind the same cover, along all pieces that join on. The held button takes other cover when that ends. */
private fun settleAt(world: World, shelter: Shelter) {
    val soldier = world.soldier
    val old = world.cover.find { it.id == shelter.cover }
    val piece = nearestInReach(world, soldier.pos, soldier.raised) { old != null && touching(old.shape, it.shape) }
        ?: if (world.controls.aad) nearestInReach(world, soldier.pos, soldier.raised) { true } else null
    if (piece == null) leaveCover(world, shelter)
    else soldier.shelter = shelter.copy(cover = piece.id, heading = headingOf(piece.frontFrom(soldier.pos)), side = 0, lean = Vec2(0.0, 0.0))
}

internal fun leaveCover(world: World, shelter: Shelter) {
    val soldier = world.soldier
    soldier.shelter = null
    world.events += Event.LeftCover
    // Cover raised him from the ground, and leaving it does not lay him down again.
    val stance = if (shelter.before == Stance.PRONE) Stance.CROUCH else shelter.before
    if (stance != soldier.stance) soldier.change = StanceChange(stance, CROUCH_TICKS)
}

/**
 * The last word on cover in a tick, whoever broke or took away his piece. Another piece straight ahead of his place takes
 * over, and otherwise he is in the open at once.
 */
internal fun loseCover(world: World) {
    val soldier = world.soldier
    val shelter = soldier.shelter ?: return
    // A man who fell stays as he was, so the end of the run can tell what happened to him.
    if (soldier.hp <= 0.0 || world.cover.any { it.id == shelter.cover }) return
    val home = soldier.pos - shelter.lean
    val ahead = home + forward(shelter.heading) * COVER_REACH
    val next = nearestInReach(world, home, soldier.raised) { crossing(home, ahead, it.shape) != null }
    if (next == null) leaveCover(world, shelter) else soldier.shelter = shelter.copy(cover = next.id)
}

internal fun touching(a: Shape, b: Shape): Boolean = when {
    a is Shape.Circle -> b.gap(a.middle) <= a.r + HAIR
    b is Shape.Circle -> touching(b, a)
    else -> {
        val (left, top, right, bottom) = a.bounds
        val (west, north, east, south) = b.bounds
        max(left, west) <= min(right, east) + HAIR && max(top, north) <= min(bottom, south) + HAIR
    }
}

/** One more tick with the button held or not. He stays as he is until the change is complete, and a new wish counts from zero. */
private fun Shelter.after(held: Boolean): Shelter {
    val wish = if (held || waits) Guard.DUCKED else Guard.PEEKING
    return when {
        wish == guard -> copy(ticks = 0, waits = waits && !held)
        ticks + 1 < (if (wish == Guard.PEEKING) PEEK_TICKS else DUCK_TICKS) -> copy(ticks = ticks + 1)
        else -> copy(guard = wish, ticks = 0)
    }
}

/** Takes him out past the edge of high cover while he is up, and back again while he ducks. */
private fun stepAside(world: World, shelter: Shelter) {
    val soldier = world.soldier
    val up = !world.controls.aad
    val side = if (up) bestSide(world, shelter) else 0
    // How far out he may be follows how far up he is, so tapping the button never keeps him out there under protection.
    val risen = if (shelter.guard == Guard.PEEKING) 1.0 else shelter.ticks.toDouble() / PEEK_TICKS
    val wanted = shelter.aside(side) * risen
    val left = wanted - shelter.lean
    if (left.length < HAIR) return
    val goingBack = wanted.length < shelter.lean.length
    val pace = STEP_ASIDE / if (goingBack) DUCK_TICKS else PEEK_TICKS
    val step = if (left.length > pace) left * (pace / left.length) else left
    // A stair would take his cover away, so he never looks round a corner from one.
    val there = slide(world, soldier.pos, step, soldier.raised, stairs = false)
    val moved = there.end - soldier.pos
    soldier.pos += moved
    soldier.raised = there.raised
    soldier.velocity += moved * TICKS_PER_SECOND.toDouble()
    // When something blocks the way back, his place is where he stands now.
    if (!up && moved.length < HAIR) settleAt(world, shelter)
    else soldier.shelter = shelter.copy(side = side, lean = shelter.lean + moved)
}

private fun Shelter.aside(side: Int): Vec2 {
    val front = forward(heading)
    return Vec2(-front.y, front.x) * (side * STEP_ASIDE)
}

/**
 * The side of high cover to look from, or 0 for his own place. The side he is on comes first while it shows him anyone,
 * so two foes never make him sway. Then comes his own place, then the side that shows the nearest foe. When nobody can be
 * seen from anywhere he stays where he is.
 */
private fun bestSide(world: World, shelter: Shelter): Int {
    val piece = world.cover.find { it.id == shelter.cover } ?: return 0
    if (piece.kind.height == CoverHeight.LOW) return 0

    // His own cover hides most foes, and on level ground nobody looks over it, except from a roof. Asking it first saves most of the full checks.
    fun sees(man: Soldier, foe: Foe) = foe.hostile &&
        !(world.terrain.level && man.raised == 0.0 && foe.raised == 0.0 && (crossing(man.pos, foe.pos, piece.shape) ?: 0.0) > 0.0) && canSee(world, man, foe)

    val now = standing(world, shelter, shelter.side)
    val mark = shelter.mark?.let(world::foe)
    // From his own place he steps out for the foe he was fighting, even when he sees another.
    if (mark != null && shelter.side == 0 && !sees(now, mark)) for (side in SIDES) {
        if (sees(standing(world, shelter, side), mark)) return side
    }
    if (world.foes.any { sees(now, it) }) return shelter.side
    val home = standing(world, shelter, 0)
    if (shelter.side != 0 && world.foes.any { sees(home, it) }) return 0

    var best = shelter.side
    var least = Double.MAX_VALUE
    for (side in SIDES) {
        if (side == shelter.side) continue
        val man = standing(world, shelter, side)
        for (foe in world.foes) {
            val metres = distance(home.pos, foe.pos)
            if (metres >= least || !sees(man, foe)) continue
            best = side
            least = metres
        }
    }
    return best
}

/** A stand-in for him, upright where he would be after a step to that side. */
private fun standing(world: World, shelter: Shelter, side: Int): Soldier {
    val soldier = world.soldier
    val moved = slide(world, soldier.pos - shelter.lean, shelter.aside(side), soldier.raised, stairs = false)
    return Soldier(soldier.id, moved.end, soldier.hp).also { it.raised = moved.raised }
}

/** The stand-in who holds his gun out from behind cover, or null when he stays down without trying. */
internal fun blindShooter(world: World): Soldier? {
    val shelter = world.soldier.shelter?.takeIf { it.guard == Guard.DUCKED && world.controls.blind } ?: return null
    return standing(world, shelter, bestSide(world, shelter))
}

/**
 * The stand-in and the man he would fire this gun at. A man he would shoot comes before one he would not, then the last man he aimed
 * at, then the nearest. Null when nobody can be shot at this way.
 */
internal fun blindAim(world: World, gun: Gun, bloom: Double = 0.0): Pair<Soldier, Foe>? {
    val soldier = world.soldier
    if (world.controls.holdFire || soldier.hp <= 0.0 || !soldier.actionAllowsAim) return null
    val risen = blindShooter(world) ?: return null
    fun chance(foe: Foe) =
        if (!foe.hostile || distance(risen.pos, foe.pos) > sightLimit(world, gun.weapon, foe.pos) || !canSee(world, risen, foe)) 0.0
        else hitChance(world, risen, foe, gun.weapon, bloom, soldier.gait, gun.range)

    var target: Foe? = null
    var least = Double.MAX_VALUE
    var clear = false
    for (foe in world.foes) {
        val metres = if (foe.id == soldier.shelter?.mark) -1.0 else distance(risen.pos, foe.pos)
        if (clear && metres >= least || chance(foe) <= 0.0) continue
        val good = wouldShoot(world, foe, gun, shooter = risen)
        if (good == clear && metres >= least || clear && !good) continue
        target = foe
        least = metres
        clear = good
    }
    // The gun asks for the same standing chance as ever. Only the rounds go wide.
    if (target == null || aimChance(world, risen, target, gun.weapon, bloom, soldier.gait, gun.range) < gun.weapon.fireAt) return null
    return risen to target
}

/** Whether he would fire now with the gun held out from behind cover. */
internal fun firesBlind(world: World, gun: Gun): Boolean {
    val (risen, target) = blindAim(world, gun, gun.bloom)?.takeIf { gun.rounds > 0 } ?: return false
    return protectedInLine(world, risen.pos, target.pos) == null
}

/** Holds the gun out from behind cover while he stays down. It answers false when nothing can be shot at this way. */
internal fun blindFire(world: World, gun: Gun): Boolean {
    val soldier = world.soldier
    if (gun.rounds <= 0) return false
    val (risen, target) = blindAim(world, gun, gun.bloom) ?: return false
    fireOn(world, gun, risen, target, hitChance(world, risen, target, gun.weapon, gun.bloom, soldier.gait, gun.range) * BLIND)
    return true
}

/** Bullets never come through or round the edge of these. */
private val CoverMaterial.hard get() = when (this) {
    CoverMaterial.STONE, CoverMaterial.SANDBAG, CoverMaterial.EARTH, CoverMaterial.STEEL -> true
    CoverMaterial.WOOD, CoverMaterial.TIN, CoverMaterial.ICE, CoverMaterial.THINWALL -> false
}

/** The target factor that his cover decides, or null when it leaves him as he would be in the open. */
internal fun shelterFactor(world: World, soldier: Soldier, other: Body): Double? {
    val from = other.pos
    val shelter = soldier.shelter?.takeIf { insideArc(world, soldier, from) } ?: return null
    val piece = world.cover.find { it.id == shelter.cover } ?: return null
    // Someone on his own side of the wall has nothing in the way.
    val front = forward(shelter.heading)
    val ahead = from - soldier.pos
    val home = soldier.pos - shelter.lean
    if (ahead.x * front.x + ahead.y * front.y <= piece.shape.gap(home)) return null
    return when {
        shelter.guard == Guard.PEEKING -> Accuracy.PEEKING
        // From high ground the line of sight alone decides.
        piece.kind.material.hard && !highGround(world, other, soldier) -> 0.0
        else -> null
    }
}

/**
 * Whether someone at this place faces the front of the cover or shield that this body is using. The soldier uses cover
 * once he ducks. A foe with a raised shield uses that, and any other foe uses whatever cover is in reach, whatever his posture.
 */
fun insideArc(world: World, body: Body, from: Vec2): Boolean {
    val toShooter = from - body.pos
    if (toShooter.length == 0.0) return false
    val front = when (body) {
        is Soldier -> body.shelter?.heading
        is Foe -> if (body.posture == Posture.SHIELD) body.heading else coverInReach(world, body.pos, body.raised)?.let { headingOf(it.front) }
    } ?: return false
    return abs(turn(front, headingOf(toShooter))) <= HALF_ARC + HAIR
}
