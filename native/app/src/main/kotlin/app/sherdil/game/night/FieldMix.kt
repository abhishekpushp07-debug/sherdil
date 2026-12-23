package app.sherdil.game.night

import app.sherdil.ai.minds.Tell
import app.sherdil.actors.hold.ContactName
import app.sherdil.rules.*
import kotlin.math.*

/** Optional observation for offline verification, in stereo frame units. */
internal data class SoundStart(val id: CombatCue, val tick: Long, val frame: Long, val distance: Double,
    val pan: Double, val gain: Double, val cut: Double, val echo: Boolean, val replaced: CombatCue?)

private fun report(gun: Weapon) = when (gun) {
    Weapon.INSAS -> CombatCue.INSAS
    Weapon.SMG -> CombatCue.SMG
    Weapon.SHOTGUN -> CombatCue.PUMP
    Weapon.PISTOL -> CombatCue.PISTOL
    Weapon.CARBINE -> CombatCue.CARBINE
    Weapon.AK -> CombatCue.AK
    Weapon.LMG -> CombatCue.LMG
    Weapon.DMR -> CombatCue.DMR
    Weapon.SNIPER -> CombatCue.SNIPER
    Weapon.UBGL, Weapon.ROCKET -> CombatCue.LAUNCHER
    Weapon.KHUKRI -> null
}

private fun footstep(surface: Surface) = when (surface) {
    Surface.GROUND -> CombatCue.STEP_EARTH
    Surface.GRASS -> CombatCue.STEP_GRASS
    Surface.WOOD -> CombatCue.STEP_WOOD
    Surface.SNOW -> CombatCue.STEP_SNOW
}

/** Tick callbacks are on the game thread. The output worker only reads immutable clips
 * and the fixed voice slots. Neither clip synthesis nor device writes hold this lock. */
internal class FieldMix(private val trace: ((SoundStart) -> Unit)? = null) {
    companion object {
        const val RATE = 48000
        const val LIMIT = 24
        private const val PER_TICK = RATE / TICKS_PER_SECOND
        private const val CHUNK = 240
    }
    private class Voice {
        var id = CombatCue.DRY
        var priority = 0
        var frame = 0L
        var left = 0f
        var right = 0f
        var cut = 0f
        var filtered = 0f
    }
    private val voices = Array(LIMIT) { Voice() }
    private val sum = FloatArray(CHUNK * 2)
    @Volatile private var bank: CombatCues? = null
    private var enabled = false
    private var previous: World? = null
    private var seen = -1L
    private var origin = 0L
    private var cursor = 0L
    private var yaw = .0
    private var rightX = 1.0
    private var rightZ = .0
    private var loadedStep = false
    val playing: Int @Synchronized get() = voices.count { it.priority != 0 }

    fun prepare() { bank = CombatCues() }

    @Synchronized fun enable(on: Boolean) {
        if (on == enabled) return
        enabled = on
        reset()
    }

    private fun reset() {
        loadedStep = false
        for (voice in voices) voice.priority = 0
        cursor = 0
        origin = -1
    }

    fun observe(patrol: PatrolStart, yaw: Double) {
        val game = patrol.session
        val contact = patrol.pose(game.world.soldier.id).reloadContact
        observe(game.world, yaw, game.warnings, contact)
    }

    @Synchronized fun observe(world: World, yaw: Double, warnings: Set<Long>, contact: ContactName? = null) {
        if (world !== previous || world.tick < seen) {
            reset()
            previous = world
            seen = -1L
        }
        if (world.tick == seen) return
        val delta = world.tick - seen
        seen = world.tick
        if (!enabled || bank == null || seen == 0L) return
        // Preserve intra-frame burst cadence during catch-up, without letting
        // a stalled output stream accumulate a backlog of old sounds.
        origin = if (origin < 0 || delta > GameClock.MAX_STEPS) cursor
            else (origin + delta * PER_TICK).coerceIn(cursor, cursor + PER_TICK * GameClock.MAX_STEPS)
        if (this.yaw != yaw) {
            this.yaw = yaw
            rightX = cos(Math.toRadians(yaw))
            rightZ = sin(Math.toRadians(yaw))
        }
        val man = world.soldier
        // The final round alone gets ReloadDone. The hand solver also sees each
        // shell before it. Never schedule a later sound on a reload request.
        if (contact != null) {
            val cue = when (contact) {
                ContactName.BOX_SEAT -> CombatCue.MAG_IN
                ContactName.SHELL_FEED -> CombatCue.SHELL_IN
                ContactName.BOLT_CLOSE -> CombatCue.BOLT_CLOSE
                ContactName.LID_CLOSE -> CombatCue.BELT_CLOSE
            }
            place(cue, man.pos, man.pos, .53, 2)
        }
        for (i in world.events.indices) when (val event = world.events[i]) {
            is Event.ReloadMid -> {
                val loading = man.action as? Action.Reload ?: continue
                val gun = man.gun ?: continue
                if (gun.serial != loading.gun || gun.weapon != event.weapon) continue
                val cue = when (event.weapon.feed) {
                    Feed.CLOSED_BOLT -> CombatCue.MAG_OUT
                    Feed.BELT -> CombatCue.BELT_OPEN
                    Feed.PER_ROUND -> if (event.weapon == Weapon.SNIPER) CombatCue.BOLT_OPEN else continue
                    Feed.WHOLE -> continue
                }
                place(cue, man.pos, man.pos, .39, 2)
            }
            is Event.Shot -> {
                val id = report(event.weapon) ?: continue
                val own = event.who == man.id
                val d = if (own) .0 else distance(event.from, man.pos)
                val radius = event.weapon.noise * (if (event.flash) 1.0 else .25)
                if (!own && d > radius && event.who !in world.visible) continue
                val source = if (own) null else world.foe(event.who)
                val obstructed = source != null && !lineOfSight(world, man, source)
                val strength = if (!event.flash) .28 else if (own) .82 else .9
                place(id, event.from, man.pos, strength, 3, obstructed)
                if (d >= 38 && event.flash) place(id, event.from, man.pos, strength * .23, 1, true,
                    (d.coerceAtMost(250.0) * .0018 * RATE).roundToInt())
            }
            is Event.Step -> {
                val own = event.who == man.id
                if (!own && distance(man.pos, event.at) > event.radius) continue
                val level = if (own) .25 else .48
                place(footstep(event.surface), event.at, man.pos, level, 1)
                if (own) {
                    val heavy = man.load > .60
                    if (heavy && loadedStep) place(CombatCue.KIT, event.at, man.pos, .105, 1)
                    loadedStep = heavy && !loadedStep
                }
            }
            is Tell -> if (event.who in warnings) place(CombatCue.WARN, event.at, man.pos, .77, 4)
            is Event.Dry -> place(CombatCue.DRY, man.pos, man.pos, .49, 2)
            is Event.Hit -> if (event.damage > .0 && (event.target == man.id || event.target in world.visible)) {
                place(CombatCue.STRIKE, event.at, man.pos, .55, 2)
            }
            is Event.Impact -> if (distance(event.at, man.pos) <= 22.0)
                place(CombatCue.STRIKE, event.at, man.pos, .29, 2)
            is Event.Kill -> if (event.target == man.id) place(CombatCue.DOWN, man.pos, man.pos, .8, 4)
            else -> Unit
        }
    }

    private fun place(id: CombatCue, at: Vec2, listener: Vec2, strength: Double, priority: Int,
                      muffled: Boolean = false, delay: Int = 0) {
        var slot = voices[0]
        for (candidate in voices) {
            if (candidate.priority == 0) { slot = candidate; break }
            if (candidate.priority < slot.priority ||
                candidate.priority == slot.priority && candidate.frame < slot.frame) slot = candidate
        }
        if (slot.priority >= priority) return
        val dx = at.x - listener.x
        val dz = at.y - listener.y
        val d = sqrt(dx*dx + dz*dz)
        val norm = max(.001, d)
        val pan = .9 * (dx * rightX + dz * rightZ) / norm
        val rear = ((dz * rightX - dx * rightZ) / norm).coerceIn(.0, 1.0)
        val gain = strength * (if (muffled && delay == 0) .6 else 1.0) / (1.0 + .048 * d)
        val cut = if (muffled) .115 else 1.0 - .76 * rear
        val replaced = if (slot.priority != 0) slot.id else null
        slot.frame = origin + delay
        slot.id = id
        slot.priority = priority
        slot.left = (gain * sqrt(.5 * (1.0 - pan))).toFloat()
        slot.right = (gain * sqrt(.5 * (1.0 + pan))).toFloat()
        slot.cut = cut.toFloat()
        slot.filtered = 0f
        trace?.invoke(SoundStart(id, seen, slot.frame, d, pan, gain, cut, delay > 0, replaced))
    }

    /** Any whole number of stereo frames. Real output is one 5 ms chunk. */
    @Synchronized fun render(pcm: ShortArray) {
        require(pcm.size % 2 == 0)
        val clips = bank
        if (!enabled || clips == null) {
            pcm.fill(0)
            return
        }
        var offset = 0
        while (offset < pcm.size) {
            val frames = min(CHUNK, (pcm.size - offset) / 2)
            sum.fill(0f)
            for (voice in voices) {
                if (voice.priority == 0 || voice.frame >= cursor + frames) continue
                val wave = clips[voice.id]
                val relative = (cursor - voice.frame).toInt()
                val stop = min(frames, wave.size - relative)
                var low = voice.filtered
                for (i in max(0, -relative) until stop) {
                    low += (wave[i + relative] - low) * voice.cut
                    sum[2*i] += low * voice.left
                    sum[2*i+1] += low * voice.right
                }
                voice.filtered = low
                if (relative + frames >= wave.size) voice.priority = 0
            }
            for (i in 0 until 2 * frames) {
                val v = sum[i]
                val excess = abs(v) - .64f
                val y = if (excess <= 0) v else sign(v) * (.64f + .34f * excess / (.34f + excess))
                pcm[offset++] = (y * 32767).toInt().toShort()
            }
            cursor += frames
        }
    }
}
