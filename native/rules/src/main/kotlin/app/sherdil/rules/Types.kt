package app.sherdil.rules

/** Metres on the map. x points east and y points south. */
data class Vec2(val x: Double, val y: Double)

data class Size(val w: Double, val h: Double)

sealed interface Shape {
    /** Centred on x and y. */
    data class Circle(val x: Double, val y: Double, val r: Double) : Shape

    /** x and y are the north-west corner. */
    data class Box(val x: Double, val y: Double, val w: Double, val h: Double) : Shape

    fun digest(into: Digest) = when (this) {
        is Circle -> into.addAll(listOf(x, y, r)) { add(it) }
        is Box -> into.addAll(listOf(x, y, w, h)) { add(it) }
    }
}

enum class Stance { STAND, CROUCH, PRONE }

enum class Gait { STILL, WALK, RUN, SPRINT }

/** Anyone who can stand, see and be shot. Heading is in radians, clockwise from north. */
sealed class Body(val id: Long, var pos: Vec2, var hp: Double) {
    var heading = 0.0
    var stance = Stance.STAND

    /** Metres of roof or floor under his feet, above the ground of the map. 0 on the ground. */
    var raised = 0.0

    /** Metres per second over the last tick, set by whatever moved this body. */
    var velocity = Vec2(0.0, 0.0)

    /** Null when he wears none, or when it is broken. */
    var vest: Armour? = null
    var helmet: Armour? = null

    operator fun get(piece: ArmourPiece) = when (piece) {
        ArmourPiece.VEST -> vest
        ArmourPiece.HELMET -> helmet
    }

    operator fun set(piece: ArmourPiece, armour: Armour?) = when (piece) {
        ArmourPiece.VEST -> vest = armour
        ArmourPiece.HELMET -> helmet = armour
    }

    protected fun copyBody(from: Body) {
        heading = from.heading
        stance = from.stance
        raised = from.raised
        velocity = from.velocity
        vest = from.vest
        helmet = from.helmet
    }

    protected fun digestBody(into: Digest) = with(into) {
        add(id)
        add(pos)
        add(hp)
        add(heading)
        add(stance)
        add(raised)
        add(velocity)
        addOptional(vest) { it.digest(this) }
        addOptional(helmet) { it.digest(this) }
    }
}

/** A change of stance that is under way. */
data class StanceChange(val to: Stance, val ticksLeft: Int)

enum class ReloadStage { START, MID, END }

/** Something that keeps the soldier's hands or his whole body busy. */
sealed interface Action {
    val ticksLeft: Int

    data class Swap(val to: Slot, override val ticksLeft: Int) : Action

    /** The serial names the gun he is loading, so a reload never carries over to another one. */
    data class Reload(val gun: Long, val stage: ReloadStage, override val ticksLeft: Int) : Action

    /** He gets up into the last stance. */
    data class Roll(val heading: Double, override val ticksLeft: Int, val then: Stance = Stance.STAND) : Action

    /** Getting up after a roll. He can walk, and nothing else. */
    data class Recover(override val ticksLeft: Int) : Action

    /** Without a way, as in a save that did not know it, he waits where he is until the time is up. */
    data class Climb(override val ticksLeft: Int, val way: Way? = null) : Action

    /** He uses something from his bag, which left it at the start. Left is the health still to come, and it never lifts him above the limit. */
    data class Heal(val itemId: String, val limit: Double, val left: Double, override val ticksLeft: Int) : Action
}

/** Why a press of the heal button began nothing. Healthy means that no thing in the game could raise his health. */
enum class NoHealing { HEALTHY, NOTHING_THAT_HELPS, BUSY }

/** A climb over one piece, from the place it started to the place it ends. */
data class Way(
    val piece: Long, val from: Vec2, val to: Vec2,
    /** He gets up into this stance. */
    val then: Stance,
    /** The far side was taken, so he is on his way back. */
    val back: Boolean = false,
) {
    internal fun digest(into: Digest) = with(into) {
        add(piece)
        add(from)
        add(to)
        add(then)
        add(back)
    }
}

/** Whom the soldier aims at, and how steady he is. */
class Aim {
    var target: Long? = null

    /** Ticks until the first shot, for the target and the gun named below. */
    var settle = 0
    var settledOn: Long? = null
    var settledGun: Long? = null

    /** The foe the player chose, and how long he has been out of sight. */
    var tapped: Long? = null
    var tappedHiddenTicks = 0

    /** How long somebody he must spare has been in the line to his target. */
    var coveredTicks = 0

    /** The foe he keeps facing while a new magazine goes in, when he has no target. */
    var watched: Long? = null

    /** Where the soldier last saw the man he aims at or watches. */
    var seenAt: Vec2? = null

    /** The next target or gun must settle from the beginning. */
    fun unsettle() {
        settle = 0
        settledOn = null
        settledGun = null
    }

    fun copy() = Aim().also {
        it.target = target
        it.settle = settle
        it.settledOn = settledOn
        it.settledGun = settledGun
        it.tapped = tapped
        it.tappedHiddenTicks = tappedHiddenTicks
        it.coveredTicks = coveredTicks
        it.watched = watched
        it.seenAt = seenAt
    }

    internal fun digest(into: Digest) = with(into) {
        addOptional(target) { add(it) }
        add(settle)
        addOptional(settledOn) { add(it) }
        addOptional(settledGun) { add(it) }
        addOptional(tapped) { add(it) }
        add(tappedHiddenTicks)
        add(coveredTicks)
        addOptional(watched) { add(it) }
        addOptional(seenAt) { add(it) }
    }
}

/** Why the soldier holds his fire although his target is good enough to shoot. The one that matters most to the player comes first. */
enum class Holding { CIVILIAN, PRISONER, TOO_DARK }

/** The soldier the player controls. */
class Soldier(id: Long, pos: Vec2, hp: Double) : Body(id, pos, hp) {
    var gait = Gait.STILL
    var change: StanceChange? = null
    var stamina = Player.STAMINA

    /** Ticks before an exhausted soldier may sprint or roll again. */
    var lockTicks = 0

    /** The last tick with a full push, and whether a second one now means sprint. */
    var fullPushTick: Long? = null
    var sprintArmed = false

    /** Metres walked since the last footstep. */
    var stride = 0.0
    var bumped = false

    var action: Action? = null

    /** The cover he is using, if any. */
    var shelter: Shelter? = null
    var hand = Slot.LONG0
    private val guns = arrayOfNulls<Gun>(3)
    var ammo = Reserve()
        private set
    var aim = Aim()
        private set

    /** The least health he has had in this run, so that healing cannot hide a close call. */
    var lowestHp = hp

    /** What stopped him from shooting this tick, so the player can be told. */
    var holding: Holding? = null

    /** The level of the pack on his back. Zero is no pack. */
    var pack = 0
        set(level) {
            require(level in 0..3) { "There is no pack of level $level" }
            field = level
        }
    val bag = mutableListOf<Stack>()

    /** The gun in his hand. The khukri is always with him and is not a gun. */
    val gun: Gun? get() = this[hand]

    operator fun get(slot: Slot): Gun? = guns.getOrNull(slot.ordinal)

    operator fun set(slot: Slot, gun: Gun?) {
        require(slot != Slot.KHUKRI) { "The khukri's place never holds a gun" }
        require(gun == null || slot.fits(gun.weapon)) { "A ${gun?.weapon?.id} does not fit $slot" }
        guns[slot.ordinal] = gun
    }

    fun copy() = Soldier(id, pos, hp).also {
        it.copyBody(this)
        it.gait = gait
        it.change = change
        it.stamina = stamina
        it.lockTicks = lockTicks
        it.fullPushTick = fullPushTick
        it.sprintArmed = sprintArmed
        it.stride = stride
        it.bumped = bumped
        it.action = action
        it.shelter = shelter
        it.hand = hand
        guns.forEachIndexed { slot, gun -> it.guns[slot] = gun?.copy() }
        it.ammo = ammo.copy()
        it.aim = aim.copy()
        it.lowestHp = lowestHp
        it.holding = holding
        it.pack = pack
        bag.mapTo(it.bag) { stack -> stack.copy() }
    }

    internal fun digest(into: Digest) = with(into) {
        digestBody(this)
        add(gait)
        addOptional(change) {
            add(it.to)
            add(it.ticksLeft)
        }
        add(stamina)
        add(lockTicks)
        addOptional(fullPushTick) { add(it) }
        add(sprintArmed)
        add(stride)
        add(bumped)
        addOptional(action) {
            when (it) {
                is Action.Swap -> { add(0); add(it.to) }
                is Action.Reload -> { add(1); add(it.gun); add(it.stage) }
                is Action.Roll -> { add(2); add(it.heading); add(it.then) }
                is Action.Climb -> { add(3); addOptional(it.way) { way -> way.digest(this) } }
                is Action.Recover -> add(4)
                is Action.Heal -> { add(5); add(it.itemId); add(it.limit); add(it.left) }
            }
            add(it.ticksLeft)
        }
        addOptional(shelter) { it.digest(this) }
        add(hand)
        for (gun in guns) addOptional(gun) { it.digest(this) }
        ammo.digest(this)
        aim.digest(this)
        add(lowestHp)
        add(holding)
        add(pack)
        addAll(bag) { it.digest(this) }
    }
}

enum class Posture { OPEN, PEEK, SHIELD }

sealed interface Routine {
    fun copy() = if (this is Patrol) Patrol(points.toList()) else this

    data object Stand : Routine
    data class Patrol(val points: List<Vec2>) : Routine
}

class Foe(id: Long, val kind: FoeKind, pos: Vec2, hp: Double, val routine: Routine) : Body(id, pos, hp) {
    var posture = Posture.OPEN
    var aiming = false
    var surrendered = false

    /** He runs for a way out and fights no more. */
    var leaving = false

    init {
        vest = kind.vest?.newVest()
        helmet = kind.helmet?.newHelmet()
    }

    fun copy() = Foe(id, kind, pos, hp, routine).also {
        it.copyBody(this)
        it.posture = posture
        it.aiming = aiming
        it.surrendered = surrendered
        it.leaving = leaving
    }

    internal fun digest(into: Digest) = with(into) {
        digestBody(this)
        add(kind)
        add(posture)
        add(aiming)
        add(surrendered)
        add(leaving)
        when (routine) {
            Routine.Stand -> add(0)
            is Routine.Patrol -> {
                add(1)
                addAll(routine.points) { add(it) }
            }
        }
    }
}

class Civilian(val id: Long, var pos: Vec2) {
    fun copy() = Civilian(id, pos)

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(pos)
    }
}

/**
 * A thing on the ground. A gun keeps its rounds and its serial there.
 * A vest or a helmet that was worn keeps the durability it has left. Null means it is new.
 */
class Item(val id: Long, val itemId: String, var pos: Vec2, var count: Int, val gun: Gun? = null, val left: Double? = null) {
    /** The height of the floor it lies on, above the ground there. */
    var raised = 0.0

    /** He has just put it down, so walking over it does not take it back before he has been away. */
    var held = false

    fun copy() = Item(id, itemId, pos, count, gun?.copy(), left).also {
        it.held = held
        it.raised = raised
    }

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(itemId)
        add(pos)
        add(count)
        addOptional(gun) { it.digest(this) }
        addOptional(left) { add(it) }
        add(held)
        add(raised)
    }
}

class Cover(val id: Long, val kind: CoverKind, val shape: Shape, var hp: Double) {
    fun copy() = Cover(id, kind, shape, hp)

    internal fun digest(into: Digest) = with(into) {
        add(id)
        add(kind)
        shape.digest(this)
        add(hp)
    }
}

enum class Surface { GROUND, SNOW, WOOD, GRASS }

/** A patch of map with its surface, its height above sea level in metres, and how high its ceiling is above that. */
data class Zone(val shape: Shape, val surface: Surface, val ground: Double, val ceiling: Double? = null) {
    internal fun digest(into: Digest) = with(into) {
        shape.digest(this)
        add(surface)
        add(ground)
        addOptional(ceiling) { add(it) }
    }
}

/** Units to put down from the bag or the reserve. */
data class DropPack(val itemId: String, val count: Int)

/** One tick of player intent. mx points east, my points south, each from -1 to 1. */
data class Input(
    val mx: Double = 0.0,
    val my: Double = 0.0,
    val sprint: Boolean = false,
    val stance: Stance? = null,
    val holdFire: Boolean = false,
    val tap: Long? = null,
    val mode: FireMode? = null,
    val swap: Slot? = null,
    /** True for the one tick of the press. While it stays true he starts another reload whenever he can. */
    val reload: Boolean = false,
    val drop: Boolean = false,
    val take: Long? = null,
    /** Held to tie a man who has given up. */
    val tie: Boolean = false,
    /** Held to stay behind cover. Letting go rises to look and shoot. */
    val aad: Boolean = false,
    val blind: Boolean = false,
    val roll: Boolean = false,
    val climb: Boolean = false,
    val dropPack: DropPack? = null,
    /** One press uses what suits his health best. */
    val heal: Boolean = false,
) {
    internal fun digest(into: Digest) = with(into) {
        add(mx)
        add(my)
        add(sprint)
        add(stance)
        add(holdFire)
        addOptional(tap) { add(it) }
        add(mode)
        add(swap)
        add(reload)
        add(drop)
        addOptional(take) { add(it) }
        add(tie)
        add(aad)
        add(blind)
        add(roll)
        add(climb)
        addOptional(dropPack) {
            add(it.itemId)
            add(it.count)
        }
        add(heal)
    }
}

/** Something that happened during one tick. Other modules add their own kinds. */
interface Event {
    /** The soldier died. The record says how, unless something other than a hit ended his health. */
    data class Lost(val death: Kill? = null) : Event

    data class StanceChanged(val from: Stance, val to: Stance) : Event
    data object Tired : Event
    data object Ducked : Event
    data object Peeked : Event
    data object LeftCover : Event

    /** Someone was aiming at the soldier and lost him when he rolled. */
    data object LockBroken : Event

    /** Raised is the height of the floor it comes from, above the ground there, as for a body. */
    data class Step(val who: Long, val at: Vec2, val surface: Surface, val radius: Double, val raised: Double = 0.0) : Event
    /** Height is how far above that floor it sounds. Most noises come from near the ground, and a shot from the gun. */
    data class Noise(val who: Long, val at: Vec2, val radius: Double, val raised: Double = 0.0, val height: Double = 0.3) : Event
    /** A suppressor takes the flash away. */
    data class Shot(val who: Long, val weapon: Weapon, val from: Vec2, val to: Vec2, val target: Long, val flash: Boolean = true) : Event

    /** Someone was hurt. The damage is the health he really lost, and nobody is named for a fall. */
    data class Hit(
        val who: Long?, val target: Long, val at: Vec2, val damage: Double,
        val cause: Cause, val from: Vec2, val weapon: Weapon?, val gun: Long?, val head: Boolean,
    ) : Event {
        val distance get() = distance(from, at)
    }

    data class ArmourBroken(val who: Long, val piece: ArmourPiece) : Event
    data class Miss(val who: Long, val weapon: Weapon, val target: Long, val at: Vec2) : Event

    /** Someone died, and this is why. It holds copies, so it stays true whatever the killer does next. */
    data class Kill(
        val who: Long?, val target: Long, val at: Vec2,
        val cause: Cause, val from: Vec2, val weapon: Weapon?, val gun: Long?, val head: Boolean,
    ) : Event {
        val distance get() = distance(from, at)

        internal fun digest(into: Digest) = with(into) {
            addOptional(who) { add(it) }
            add(target)
            add(at)
            add(cause)
            add(from)
            add(weapon)
            addOptional(gun) { add(it) }
            add(head)
        }
    }

    /** Where a round struck. No material means open ground. */
    data class Impact(val at: Vec2, val material: CoverMaterial?) : Event
    data class CoverBroken(val id: Long) : Event

    data class Dry(val weapon: Weapon) : Event
    data class LowMagazine(val weapon: Weapon, val left: Int) : Event
    data class ReloadStarted(val weapon: Weapon) : Event
    data class ReloadMid(val weapon: Weapon) : Event
    data class ReloadDone(val weapon: Weapon) : Event
    data class ReloadCancelled(val weapon: Weapon) : Event

    data class Picked(val itemId: String, val count: Int) : Event
    data class Dropped(val itemId: String, val count: Int) : Event
    data class PackRefused(val itemId: String, val reason: Refusal) : Event

    data class HealStarted(val itemId: String, val ticks: Int) : Event

    /** Done is false when something broke it off. He keeps the health he has gained, and the item is gone. */
    data class HealEnded(val itemId: String, val done: Boolean) : Event
    data class HealRefused(val reason: NoHealing) : Event
}

/** Light and air decide how far anyone sees. The factor scales sight in the open. */
enum class Weather(val sight: Double) {
    CLEAR(1.0), DUSK(0.8), NIGHT(0.5), FOG(0.6), BLIZZARD(0.4), STORM(0.4)
}

/**
 * How hard the enemy is. Damage scales whatever a foe does to the soldier, reaction the seconds before a foe's first shot,
 * and skill how well he shoots. From design2/difficulty.json.
 */
enum class Difficulty(val damage: Double, val reaction: Double, val skill: Double) {
    RANGROOT(0.35, 1.4, 0.8),
    JAWAN(0.5, 1.0, 1.0),
    COMMANDO(0.7, 0.8, 1.15),
    SHERDIL(0.9, 0.65, 1.25),
}

/** Seconds before a foe's first shot, and his skill. */
data class Tuned(val react: Double, val skill: Double)

private val TUNED = FoeKind.entries.map { kind ->
    Difficulty.entries.map { level -> Tuned(kind.react * level.reaction, kind.skill * level.skill) }
}

/** The only place where the level changes how a foe fights. */
fun tuned(kind: FoeKind, difficulty: Difficulty): Tuned = TUNED[kind.ordinal][difficulty.ordinal]

/** What the player chose before the run. The two easier levels reload an empty gun by themselves. */
data class Options(
    val difficulty: Difficulty = Difficulty.JAWAN,
    val autoReload: Boolean = difficulty <= Difficulty.JAWAN,
    val autoSidearm: Boolean = false,
)

enum class Status { PLAYING, WON, LOST }
