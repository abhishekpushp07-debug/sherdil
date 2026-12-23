package app.sherdil.game.campaign

import app.sherdil.game.words.Words
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

internal const val FORD_BEARING = .51

internal class Rasad : Chapter {
    override var step = 0
        private set
    override var x = 0.0
        private set
    override var y = 0.0
        private set
    override var hp = 100
        private set
    override var result = Result.LIVE
        private set

    private var elapsed = 0
    private var radioLine = RasadRadio.ESCORT
    private var radioUntil = RasadRadio.TICKS
    val radio: Words?
        get() = radioLine.takeIf { result == Result.LIVE && elapsed < radioUntil }
    private var phaseTicks = 0
    val slideTick get() = if (step == 1) phaseTicks else -1
    val ledgeShot get() = step == 1 && (phaseTicks == 29 || phaseTicks > 0 && phaseTicks % 150 == 0)
    var ledgeDamage = 0
        private set
    private val grenade = LedgeGrenade()
    val grenadeX get() = grenade.x
    val grenadeY get() = grenade.north
    val grenadeIn get() = if (step == 1) grenade.remaining else 0
    val throwSafety get() = grenade.safety.name
    val throwView get() = if (step == 1) grenade.viewTick else -1
    val grenadeDust get() = if (step == 1) grenade.dustAge else -1
    val grenadeImpact get() = step == 1 && grenade.impact
    private var living = COLUMN_SIZE
    private var lead = -2.0
    private var caches = 0
    private var cacheWork = 0
    private var charge = false
    private var work = 0
    private var fuse = 0
    private var blast = 0
    private var fordTicks = 0
    private var suppression = 0
    private var approachTicks = 0
    private var stalledUntil = 0
    private var retreatAt = -1
    private var surrendered = false
    override var roundsFired = 0
        private set
    private var nextRoundAt = 0
    private val belt get() = BELT - roundsFired
    val mounted get() = step == 2 && fordTicks > 0 && near(-4.0, 59.0, 2.5)
    val canMarkRush get() = mounted && rushing && !repelled && belt > 0
    var mountYaw = FORD_BEARING
        private set
    private val flash get() = mounted && fordTicks + 3 == nextRoundAt

    override val stars: Int
        get() = if (result != Result.WON) 0 else
            (if (living == COLUMN_SIZE) 1 else 0) +
                (if (caches == 3) 1 else 0) +
                (if (elapsed < 12 * 60 * HZ) 1 else 0)

    override val objective: String
        get() = when (step) {
            0 -> "Escort the mules to the river bend"
            1 -> when {
                fuse > 0 -> "Retreat past the blast ring"
                !charge -> "Collect C4 in the west recess"
                else -> "Plant C4 at the rockslide"
            }
            2 -> if (fordTicks == 0) "Reach the mounted gun at the ford" else "Defend the ford for 60 seconds"
            3 -> "Flank the commander on the east ledge"
            else -> "Bring every surviving mule to depot"
        }

    override val status: String
        get() = when {
            step == 1 && fuse > 0 -> "$living mules · fuse ${seconds(fuse)}s"
            step == 2 && fordTicks > 0 -> "$living mules · ${seconds(FORD_TIME - fordTicks)}s · $belt rds"
            step == 4 -> "$arrived/$living mules at depot"
            else -> "$living/$COLUMN_SIZE mules · ${Integer.bitCount(caches)}/2 caches"
        }

    override val cue: String
        get() = when {
            result == Result.WON -> "Route card recovered. An army clerk wrote it."
            result == Result.LOST && living < MIN_MULES -> "Fewer than six mules. Use the mounted gun."
            result == Result.LOST -> "You fell. Leave the blast ring and use the banks."
            surrendered && phaseTicks < 105 -> "Commander surrendered. Route card recovered."
            step == 3 && work in 14..45 -> "Counterfire on the ledge. Hold Low."
            fuse > 0 -> "Fuse lit. Leave the blast ring."
            step == 1 && phaseTicks % 150 in 138..149 -> "Incoming from the ledge. Get low."
            grenadeIn > 0 && throwSafety == "COVER" -> "Stay low behind the rock."
            grenadeIn > 0 && throwSafety == "CLEAR" -> "Stay clear until the blast."
            grenadeIn > 0 -> "Throw from the east ledge. Clear the marked ring."
            step == 2 && repelled && fordTicks - retreatAt < 44 -> "They broke. Hold your fire."
            step == 2 && belt == 0 -> "Belt empty. Stay behind the bank."
            step == 2 && rushing && !repelled -> "Rush across the water. Fire now."
            step == 2 && fordTicks in 1..WAVE_WARN -> "One belt. Save your fire for each rush."
            step == 1 && phaseTicks < 90 -> "Rockslide ahead. Ambush above the road."
            (step == 1 || step == 3) && volleyWarning -> "Incoming from the ledge. Get low."
            step == 3 && work > 0 -> "Keep pressure on the ledge."
            else -> ""
        }

    override val action: String
        get() = when {
            activeCache != 0 -> "DISABLE"
            step == 1 && !charge -> "TAKE C4"
            step == 1 && fuse == 0 -> "PLANT"
            step == 2 && belt > 0 -> "FIRE"
            step == 3 -> "SUPPRESS"
            else -> ""
        }

    override val risk: Float
        get() = when {
            result != Result.LIVE -> 0f
            step == 3 && work in 14..45 -> (work - 13) / 32f
            fuse > 0 -> maxOf(1f - fuse.toFloat() / FUSE_TIME, grenade.risk)
            step == 2 && rushing && !repelled -> (waveTick - WAVE_WARN).toFloat() / (WAVE_HIT - WAVE_WARN)
            (step == 1 || step == 3) && volleyWarning -> maxOf((phaseTicks % 150 - 105) / 45f,
                if (step == 1) grenade.risk else 0f)
            grenadeIn > 0 -> grenade.risk
            else -> 0f
        }

    override val goalX: Double
        get() = when (step) {
            1 -> if (!charge) -8.0 else if (fuse > 0) -9.0 else 0.0
            2 -> -4.0
            3 -> 9.0
            else -> 0.0
        }

    override val goalY: Double
        get() = when (step) {
            0 -> 31.0
            1 -> if (!charge) 32.0 else if (fuse > 0) 35.0 else 36.0
            2 -> 59.0
            3 -> 85.0
            else -> DEPOT
        }

    private val activeCache: Int
        get() = when {
            caches and 1 == 0 && near(-10.0, 13.0, 2.0) -> 1
            caches and 2 == 0 && near(10.0, 77.0, 2.0) -> 2
            else -> 0
        }
    private val waveTick get() = fordTicks % WAVE_PERIOD
    private val rushing get() = waveTick in WAVE_WARN until WAVE_HIT
    private val repelled get() = suppression >= ROUNDS_TO_REPEL
    private val volleyWarning get() = phaseTicks % 150 >= 105
    private val arrived get() = (0 until living).count { muleY(it) >= DEPOT }

    override fun tick(input: Orders) {
        if (result != Result.LIVE) return
        elapsed++
        phaseTicks++
        move(input)
        if (blast > 0) blast--

        val cache = activeCache
        val usingCache = input.act && cache != 0
        cacheWork = if (usingCache) cacheWork + 1 else 0
        if (cacheWork >= 20) {
            caches = caches or cache
            cacheWork = 0
            transmit(RasadRadio.CACHE)
        }
        val act = input.act && !usingCache
        when (step) {
            0 -> {
                // The rear animal has to enter the bend. The front one waits behind its escort.
                advanceColumn(29.0, spacing = -1.4)
                if (muleY(living - 1) >= 16.0) next()
            }
            1 -> {
                // Give the rifle and the throw separate impact beats even if the player hesitates on the apron.
                val impactPhase = (phaseTicks + LedgeGrenade.WARNING_TICKS) % 150
                val canThrow = phaseTicks >= 108 && fuse == 0 && impactPhase in 10..140
                hp -= grenade.tick(canThrow, x, y, input.low)
                clearSlide(act)
            }
            2 -> defendFord(input, act)
            3 -> {
                work = if (act && near(9.0, 85.0, 3.0)) work + 1 else 0
                if (work == 45 && !input.low) {
                    hp -= 18
                    work = 0
                }
                if (work >= 75) {
                    surrendered = true
                    next()
                }
            }
            4 -> {
                advanceColumn(127.0, spacing = 14.0)
                if (arrived == living && near(0.0, DEPOT, 3.5)) result = Result.WON
            }
        }
        // A warning shot opens the ambush. Subsequent volleys punish standing on the road.
        val exposed = abs(x) < 6.0 && !input.low
        ledgeDamage = if (ledgeShot && phaseTicks >= 150 && exposed) min(18, hp.coerceAtLeast(0)) else 0
        hp -= ledgeDamage
        if (step == 3 && phaseTicks % 150 == 0 && phaseTicks > 0 && exposed && y > 68.0) hp -= 18
        hp = hp.coerceAtLeast(0)
        if (living < MIN_MULES || hp == 0) result = Result.LOST
    }

    private fun clearSlide(act: Boolean) {
        if (fuse > 0) {
            fuse--
            if (fuse == 0) {
                if (near(0.0, 39.0, BLAST_RADIUS)) hp -= 45
                blast = 22
                next()
            }
        } else if (!charge) {
            work = if (act && near(-8.0, 32.0, 2.0)) work + 1 else 0
            if (work >= 12) {
                charge = true
                work = 0
                transmit(RasadRadio.CHARGE)
            }
        } else {
            work = if (act && near(0.0, 36.0, 2.0)) work + 1 else 0
            if (work >= 36) {
                fuse = FUSE_TIME
                transmit(RasadRadio.FUSE)
            }
        }
    }

    private fun defendFord(input: Orders, act: Boolean) {
        advanceColumn(54.0)
        val atGun = near(-4.0, 59.0, 2.5)
        if (atGun || fordTicks > 0) fordTicks++

        if (waveTick == WAVE_WARN) {
            suppression = 0
            approachTicks = 0
            stalledUntil = 0
            retreatAt = -1
        } else if (rushing && !repelled && fordTicks >= stalledUntil) {
            approachTicks++
        }
        // Fixed cadence across taps. Quiet fire consumes the same belt as a defended rush.
        if (act && atGun && belt > 0 && fordTicks >= nextRoundAt) {
            nextRoundAt = fordTicks + 3
            roundsFired++
            if (rushing && !repelled && aimedAtRush(input)) {
                suppression++
                if (repelled) {
                    retreatAt = fordTicks
                    transmit(RasadRadio.REPELLED)
                } else if (suppression % 4 == 0) stalledUntil = fordTicks + 7
            }
        }
        if (waveTick == WAVE_HIT && !repelled) {
            living -= 2
            if (atGun) hp -= 10
            retreatAt = fordTicks
            transmit(RasadRadio.MULE_LOSS)
        }
        if (fordTicks >= FORD_TIME && living >= MIN_MULES) next()
    }

    private fun aimedAtRush(input: Orders): Boolean {
        // Without an explicit mark, the fixed mount covers the center of the crossing.
        if (input.aimX == null && input.aimY == null) return true
        val east = input.aimX ?: return false
        val north = input.aimY ?: return false
        return hypot(east + 1.0, north - runnerNorth(68.0)) <= 3.0 ||
            hypot(east - 2.0, north - runnerNorth(70.0)) <= 3.0
    }

    private fun runnerNorth(start: Double) = start - 7.0 * approachTicks / (WAVE_HIT - WAVE_WARN)

    private fun fordRush(out: SceneSink) {
        if (retreatAt < 0) {
            if (rushing) {
                out.put(Feature.GUARD, -1.0, runnerNorth(68.0))
                out.put(Feature.GUARD, 2.0, runnerNorth(70.0))
                out.put(Feature.DANGER, 0.0, 62.0, 4.0)
            }
            return
        }
        val retreat = (fordTicks - retreatAt).toDouble() / RETREAT_TICKS
        if (retreat >= 1.0) return
        // Break out of the line first, then head back behind the stones on either bank.
        val sideways = retreat * (2.0 - retreat)
        val north = ((retreat - .16) / .84).coerceAtLeast(0.0)
        val westStart = runnerNorth(68.0)
        val eastStart = runnerNorth(70.0)
        out.put(Feature.GUARD, -1.0 - 6.2 * sideways, westStart + (WEST_COVER_NORTH - westStart) * north)
        out.put(Feature.GUARD, 2.0 + 5.8 * sideways, eastStart + (EAST_COVER_NORTH - eastStart) * north)
    }

    private fun move(input: Orders) {
        // The mount, its muzzle and the operator use one bearing. The grip lies behind the pivot.
        val east = input.aimX
        val north = input.aimY
        mountYaw = if (canMarkRush && east != null && north != null &&
            east.isFinite() && north.isFinite() && north > 59.0
        ) atan2(east + 4.0, north - 59.0).coerceIn(-.95, 1.30) else FORD_BEARING
        // While firing, step in behind the grip. Releasing the gun immediately restores movement.
        if (input.act && mounted && belt > 0) {
            x += (-4.0 - .83 * sin(mountYaw) - x).coerceIn(-.16, .16)
            y += (59.0 - .83 * cos(mountYaw) - y).coerceIn(-.16, .16)
            return
        }
        val dx = input.east.coerceIn(-1.0, 1.0)
        val dy = input.north.coerceIn(-1.0, 1.0)
        val pace = (if (input.low) 3.4 else 6.4) / (HZ * hypot(dx, dy).coerceAtLeast(1.0))
        x = (x + dx * pace).coerceIn(-17.0, 17.0)
        val limit = when (step) {
            0, 1 -> 37.0
            2 -> 65.0
            3 -> 95.0
            else -> 128.0
        }
        y = (y + dy * pace).coerceIn(-4.0, limit)
        val contact = LedgeGrenade.movePastRock(x, y)
        if (contact != null) {
            x = contact.x
            y = contact.y
        }
    }

    private fun advanceColumn(limit: Double, spacing: Double = 6.0) {
        if (abs(x - roadX(lead)) <= 12.0 && y >= lead - spacing) {
            lead = min(lead + 3.8 / HZ, min(limit, y + spacing))
        }
    }

    private fun next() {
        step++
        phaseTicks = 0
        work = 0
        transmit(RasadRadio.STEPS[step])
    }

    private fun transmit(line: Words) {
        radioLine = line
        radioUntil = elapsed + RasadRadio.TICKS
    }

    private fun near(east: Double, north: Double, radius: Double) =
        hypot(x - east, y - north) <= radius

    private fun muleY(index: Int) = lead - index * 1.15

    override fun companions(out: SceneSink) {
        for (index in 0 until living) {
            val north = muleY(index)
            // Stagger the column across the track. Adjacent packs clear each other even
            // on the tightest bend, with 2.30 m between animals on the same side.
            val lateral = if (index % 2 == 0) .62 else -.62
            out.put(Feature.MULE, roadX(north) + lateral, north, .84)
        }
    }

    override fun scene(out: SceneSink) {
        for (metres in 0..126 step 6) {
            val north = metres.toDouble()
            out.put(Feature.TRACK, roadX(north), north, 2.2)
            if (metres % 18 != 0) {
                out.put(Feature.ROCK, -13.5 + 2.4 * sin(north), north + 2.0 * sin(1.3 * north),
                    1.22 + .71 * sin(.57 * north))
            }
        }
        companions(out)
        if (caches and 1 == 0) out.put(Feature.CACHE, -10.0, 13.0)
        if (caches and 2 == 0) out.put(Feature.CACHE, 10.0, 77.0)
        if (!charge) out.put(Feature.LOOT, -8.0, 32.0)
        if (step <= 1) Rockslide.scene(slideTick, out) else Rockslide.cliff(out)
        LedgeGrenade.cover(out)
        if (step == 1) {
            out.elevated(Feature.GUARD, 9.0, 44.0, 1.0, Rockslide.LEDGE, .0)
            if (fuse > 0) out.put(Feature.DANGER, 0.0, 39.0, BLAST_RADIUS)
            grenade.scene(out)
        }
        if (blast > 0) out.put(Feature.BLAST, 0.0, 39.0, 2.6)
        out.put(Feature.WALL, -7.0, 58.0)
        out.put(if (flash) Feature.FIRING_GUN else Feature.GUN, -4.0, 59.0)
        out.put(Feature.BRIDGE, 0.0, 65.0, 1.5)
        out.put(Feature.ROCK, -7.2, WEST_COVER_NORTH - .7, 1.05)
        out.put(Feature.ROCK, 7.8, EAST_COVER_NORTH - .7, 1.12)
        if (step == 2) fordRush(out)
        if (!surrendered) {
            out.put(Feature.NEST, 8.0, 88.0)
            out.put(Feature.GUARD, 8.0, 87.0)
        }
        out.put(Feature.HOUSE, 4.0, 118.0, 1.6)
        out.put(Feature.SIGNAL, 0.0, DEPOT)
    }

    private fun roadX(north: Double) = 2.8 * sin(north / 15)
    private fun seconds(ticks: Int) = (ticks + HZ - 1) / HZ

    private companion object {
        const val HZ = 30
        const val BELT = 204
        const val COLUMN_SIZE = 12
        const val MIN_MULES = 6
        const val DEPOT = 114.0
        const val FUSE_TIME = 3 * HZ
        const val BLAST_RADIUS = 7.0
        const val FORD_TIME = 60 * HZ
        const val WAVE_PERIOD = 10 * HZ
        const val WAVE_WARN = 5 * HZ
        const val WAVE_HIT = 8 * HZ
        const val ROUNDS_TO_REPEL = 14
        const val RETREAT_TICKS = 58
        const val WEST_COVER_NORTH = 74.0
        const val EAST_COVER_NORTH = 76.0
    }
}
