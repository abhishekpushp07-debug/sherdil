package app.sherdil.game.night

import app.sherdil.actors.rig.Vec3
import app.sherdil.ai.minds.Minds
import app.sherdil.ai.senses.Senses
import app.sherdil.firstnight.Attempt
import app.sherdil.firstnight.ChowkiId
import app.sherdil.firstnight.DoorOpened
import app.sherdil.firstnight.NIGHT_RULES
import app.sherdil.firstnight.NightResult
import app.sherdil.firstnight.NightView
import app.sherdil.firstnight.chowki7
import app.sherdil.firstnight.withArmouryDoor
import app.sherdil.rules.Action
import app.sherdil.rules.Event
import app.sherdil.rules.GameClock
import app.sherdil.rules.Guard
import app.sherdil.rules.Input
import app.sherdil.rules.Slot
import app.sherdil.rules.Stage
import app.sherdil.rules.Stance
import app.sherdil.rules.Status
import app.sherdil.rules.Stick
import app.sherdil.rules.TICKS_PER_SECOND
import app.sherdil.rules.World
import app.sherdil.rules.coverInReach
import app.sherdil.rules.guard
import app.sherdil.rules.hostile
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Single-threaded boundary between Android gestures and the first-night mission.
 * The renderer may read [world] during this frame. Only Attempt advances or replaces it.
 */
internal class NightSession private constructor(private val attempt: Attempt, private val medicine: FieldMedicine?) {
    constructor(attempt: Attempt) : this(attempt, null)
    constructor(seed: Long = 7L) : this(seed, FieldMedicine())
    private constructor(seed: Long, medicine: FieldMedicine) : this(
        Attempt(chowki7().withArmouryDoor(),
            NIGHT_RULES.withArmouryDoor().withSignalStair().withPatrolClearance()
                .with(Stage.ITEMS, medicine), seed), medicine,
    )

    val world: World get() = attempt.world
    val eye = AwarenessEye().apply { read(world) }
    val noise = NoiseRing()
    val mapContacts = MapContacts()
    val armouryLeaf = ArmouryLeaf()
    val run: Int get() = attempt.run
    var view: NightView = attempt.view()
        private set
    var result: NightResult? = attempt.result()
        private set

    /** Observe each resolved tick before the rules recycle its events. Copy any data kept past this call. */
    var afterTick: ((World) -> Unit)? = null
    var sound: ((NightSession) -> Unit)? = null
    var muzzle: ((Long) -> Vec3?)? = null
    val bursts = NightBursts { id -> muzzle?.invoke(id) }
    var autoFire = true
        private set
    var sprinting = false
        private set
    var playerShots = 0
        private set
    var enemyShots = 0
        private set
    var lastShot: Event.Shot? = null
        private set
    var lastShotTick = -1L
        private set
    var lastHitTick = -1L
        private set
    var warnings: Set<Long> = emptySet()
        private set

    private var previousFrame: Long? = null
    private var owed = 0L
    private var bearing: Double? = null
    private var observedTurns = 0L
    private var east = 0.0
    private var south = 0.0
    private var stance: Stance? = null
    private var stanceFinger = -1
    private var proneAt = Long.MAX_VALUE
    private var reloadPressed = false
    private var rollPressed = false
    private var coverHeld = false
    private var slideUp = false
    private var blindRequested = false
    private var swapRequested: Slot? = null
    private var enemyTap: Long? = null
    private var useDown = false
    private var taking: Long? = null
    private val useEdges = ArrayDeque<Long?>()
    private val firedUntil = mutableMapOf<Long, Long>()

    /** A completed assist changes the stick frame once, even with no further motion event.
     * A manual correction or vanished target must never apply a partial automatic turn. */
    fun steer(right: Double, forward: Double, camera: ChaseCamera, moved: Boolean) {
        val turn = camera.assistance
        if (observedTurns != turn.completedTurns) {
            observedTurns = turn.completedTurns
            bearing = null
        } else if (!moved) return

        // Crossing the centre pauses movement but the same finger keeps its frame during assistance.
        if (turn.turning && hypot(right, forward) < Stick.WALK) {
            east = 0.0
            south = 0.0
            return
        }
        if (!turn.turning && east == 0.0 && south == 0.0) bearing = null
        move(right, forward, camera.yawDegrees)
    }

    /** Forward is positive toward the top of the display. Keep the stick frame until it is centred. */
    fun move(right: Double, forward: Double, yawDegrees: Double) {
        val size = hypot(right, forward)
        if (!size.isFinite() || !yawDegrees.isFinite() || size < Stick.WALK) {
            bearing = null
            east = 0.0
            south = 0.0
            return
        }
        val angle = bearing ?: Math.toRadians(yawDegrees % 360.0).also { bearing = it }
        val scale = maxOf(1.0, size)
        val s = sin(angle)
        val c = cos(angle)
        east = right / scale * c + forward / scale * s
        south = right / scale * s - forward / scale * c
    }

    /** Latch the offered id. A quick press and release between frames still consume two distinct ticks. */
    fun use(held: Boolean) {
        if (held == useDown) return
        useDown = held
        useEdges.addLast(if (held) view.button else null)
    }

    fun cancelUse() {
        if (!useDown) return
        useDown = false
        // Remove only the unconsumed press. Older taps in this frame still count.
        if (useEdges.isNotEmpty()) useEdges.removeLast() else interruptUse()
    }

    private fun interruptUse() {
        taking = null
        if (world.status == Status.PLAYING && world.controls.take == ChowkiId.RADIO) {
            // The mission collects the radio on release. Its blocked press uses the
            // soldier's own ID, which interrupts a hold without taking anything.
            useEdges.addLast(world.soldier.id)
            useEdges.addLast(null)
        }
    }

    fun toggleAutoFire() {
        autoFire = !autoFire
        if (!autoFire) blindRequested = false
    }
    fun toggleSprint() { sprinting = !sprinting }
    fun reload() { reloadPressed = true }

    val showHeal: Boolean get() = medicine != null && world.status == Status.PLAYING &&
        medicine.available(world)
    val healProgress: Float get() = medicine?.progress(world) ?: 0f

    fun heal() {
        if (medicine != null && previousFrame != null && showHeal && !medicine.treating(world)) {
            sprinting = false
            medicine.press(world)
        }
    }
    fun roll() {
        if (world.status == Status.PLAYING && previousFrame != null) rollPressed = true
    }

    val canCover: Boolean
        get() {
            val man = world.soldier
            if (world.status != Status.PLAYING || man.action is Action.Climb || man.action is Action.Roll) return false
            return world.liveShelter != null || coverInReach(world, man.pos, man.raised) != null
        }

    /** The rules decide when the soldier finishes ducking or peeking. Keep the stick live. */
    fun cover(held: Boolean) {
        coverHeld = held && canCover
        slideUp = false
        blindRequested = false
        if (coverHeld) sprinting = false
    }

    /** Only an upward crossing by the cover finger arms fire. Returning or muting disarms it. */
    fun slideCover(dx: Float, dy: Float) {
        val up = coverHeld && dy <= -60f && abs(dx) < -dy
        if (up != slideUp) blindRequested = up && autoFire
        slideUp = up
    }

    /** Cycle loaded firearms first, then one we can reload, then the dry primary if all are empty. */
    val nextWeapon: Slot?
        get() {
            val man = world.soldier
            if (world.status != Status.PLAYING || (man.action != null && man.action !is Action.Reload)) return null
            var reloadable: Slot? = null
            var fallback: Slot? = null
            val slots = Slot.entries
            for (step in 1 until slots.size) {
                val slot = slots[(man.hand.ordinal + step) % slots.size]
                val gun = man[slot] ?: continue
                if (gun.rounds > 0) return slot
                val calibre = gun.weapon.calibre
                if (reloadable == null && calibre != null && man.ammo[calibre] > 0) reloadable = slot
                if (fallback == null || slot == Slot.LONG0) fallback = slot
            }
            return reloadable ?: fallback
        }

    fun switchWeapon() {
        swapRequested = nextWeapon
    }

    /** Motion events and Choreographer share the uptime clock. Only the original finger may release. */
    fun pressStance(pointer: Int, uptime: Long, windowFocused: Boolean = previousFrame != null) {
        // A fresh Android press can precede the first frame after a resize or focus return.
        if (!windowFocused || world.status != Status.PLAYING || stanceFinger >= 0 || proneAt != Long.MAX_VALUE) return
        stanceFinger = pointer
        proneAt = uptime + PRONE_HOLD_MS
    }

    fun releaseStance(pointer: Int, uptime: Long, inside: Boolean) {
        if (pointer != stanceFinger) return
        stanceFinger = -1
        if (!inside || world.status != Status.PLAYING) {
            proneAt = Long.MAX_VALUE
        } else if (proneAt != Long.MAX_VALUE && uptime < proneAt) {
            proneAt = Long.MAX_VALUE
            toggleCrouch()
        }
        // A release just after the threshold can arrive before the matching simulation tick.
        // Leave that request pending until the tick consumes it.
    }

    /** A second tap can reverse a stance change before the silhouette has settled. */
    val stanceAction: StanceAction
        get() = when (stance ?: world.soldier.change?.to ?: world.soldier.stance) {
            Stance.STAND -> StanceAction.LOWER
            Stance.CROUCH -> StanceAction.STAND
            Stance.PRONE -> StanceAction.RISE
        }

    fun toggleCrouch() {
        stance = stanceAction.target
        sprinting = false
    }

    /** Null is a deliberate look-only selection. A later tap supersedes any unsent one. */
    fun target(id: Long?) {
        enemyTap = id?.takeIf { it in world.visible && world.foe(it)?.hostile == true }
    }

    private fun controls(): Input {
        if (useEdges.isNotEmpty()) taking = useEdges.removeFirst()
        // A slide at a broken fence must not carry its shot to the next piece of cover.
        if (blindRequested && world.soldier.shelter != null && world.liveShelter == null) blindRequested = false
        // During the return from a peek the soldier is still exposed for several ticks.
        // Suppress ordinary fire immediately, even when a shot is about to settle.
        val blind = blindRequested && world.soldier.guard == Guard.DUCKED
        // Keep his hands free without changing his fire preference. A deliberate
        // blind shot can still break off treatment.
        val treating = medicine != null && (medicine.pending || medicine.treating(world))
        val input = Input(
            mx = east, my = south, sprint = sprinting, stance = stance, reload = reloadPressed,
            roll = rollPressed,
            holdFire = !autoFire || (coverHeld || treating) && !blind, tap = enemyTap, take = taking,
            aad = coverHeld, blind = blind, swap = swapRequested,
        )
        stance = null
        reloadPressed = false
        rollPressed = false
        swapRequested = null
        enemyTap = null
        return input
    }

    /** The first Choreographer timestamp after a pause establishes a fresh baseline. */
    fun frame(frameNanos: Long): Int {
        if (world.status != Status.PLAYING) return 0
        val last = previousFrame
        if (last != null && frameNanos <= last) return 0
        previousFrame = frameNanos
        if (last == null) return 0
        // Accumulate tick-scaled nanoseconds to avoid rounding a third of a second.
        owed += (frameNanos - last).coerceIn(0L, SECOND) * TICKS_PER_SECOND
        var steps = 0
        while (owed >= SECOND && steps < GameClock.MAX_STEPS && world.status == Status.PLAYING) {
            owed -= SECOND
            // On a slow display only the first tick at or after the deadline gets the input.
            if (proneAt != Long.MAX_VALUE && (frameNanos - owed / TICKS_PER_SECOND) / 1_000_000L >= proneAt) {
                proneAt = Long.MAX_VALUE
                stance = Stance.PRONE
                sprinting = false
            }
            attempt.step(controls())
            steps++
            view = attempt.view()
            observe()
            if (world.status != Status.PLAYING) result = attempt.result()
            afterTick?.invoke(world)
            bursts.observe(world)
            sound?.invoke(this)
        }
        owed %= SECOND
        return steps
    }

    private var pulse = FieldPulse.NONE
    fun takePulse(): Int = pulse.also { pulse = FieldPulse.NONE }

    private fun observe() {
        noise.observe(world)
        mapContacts.observe(world)
        for (event in world.events) {
            pulse = maxOf(pulse, FieldPulse.forEvent(event, world.soldier.id))
            if (event is Event.Hit && event.target == world.soldier.id) lastHitTick = world.tick
            if (event is DoorOpened) armouryLeaf.open(world, event)
            if (event !is Event.Shot) continue
            if (event.who == world.soldier.id) {
                playerShots++
            } else {
                enemyShots++
                if (event.target == world.soldier.id) firedUntil[event.who] = world.tick + TICKS_PER_SECOND
            }
            lastShot = event
            lastShotTick = world.tick
        }
        armouryLeaf.advance(world)
        // Offscreen warnings are separate from visibility. Never reveal a calm
        // patrol just because its pose exists in the simulation.
        firedUntil.entries.removeAll { (id, until) -> until <= world.tick || world.foe(id)?.hostile != true }
        val senses = world.parts.values.firstOrNull { it is Senses } as? Senses
        eye.read(world, senses)
        val minds = Minds.of(world)
        val previous = warnings
        warnings = buildSet {
            for (foe in world.foes) {
                if (!foe.hostile) continue
                val id = foe.id
                val noticed = senses?.threats?.contains(id) == true
                if (noticed || id in firedUntil || (id in previous && minds[foe].telling)) add(id)
            }
        }
    }

    /** Blur, cancel and resize discard pending gestures, retaining only the fire preference. */
    fun pause() {
        pulse = FieldPulse.NONE
        stanceFinger = -1
        proneAt = Long.MAX_VALUE
        previousFrame = null
        medicine?.clearTap()
        owed = 0L
        move(0.0, 0.0, 0.0)
        sprinting = false
        stance = null
        reloadPressed = false
        rollPressed = false
        cover(false)
        swapRequested = null
        enemyTap = null
        useDown = false
        useEdges.clear()
        interruptUse()
    }

    fun retry() {
        if (world.status != Status.LOST) return
        pause()
        attempt.retry()
        eye.read(world)
        armouryLeaf.restore(world)
        view = attempt.view()
        result = null
        lastShot = null
        lastShotTick = -1L
        lastHitTick = -1L
        warnings = emptySet()
        firedUntil.clear()
        noise.clear()
        mapContacts.clear()
        bursts.clear()
        // Drop delayed returns immediately, even if the next frame is paused.
        sound?.invoke(this)
        // Shot totals, like NightResult, span the entire sitting.
    }

    private companion object {
        const val SECOND = 1_000_000_000L
        const val PRONE_HOLD_MS = 350L
    }
}
