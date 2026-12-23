package app.sherdil.rules

enum class FireMode { SINGLE, BURST, AUTO }

/** The carry limit is in rounds and the weight is in points for each round. From design2/ammo.json. */
enum class Calibre(val id: String, val weight: Double, val carry: Int) {
    MM9("9mm", 0.3, 120),
    MM556("5.56", 0.5, 150),
    MM762("7.62", 0.6, 150),
    BORE12("12b", 1.2, 30),
    MM86(".338", 1.5, 20),
    MM40("40mm", 8.0, 4),
    MM84("84mm", 20.0, 2),
}

enum class WeaponClass { MELEE, PISTOL, SMG, SHOTGUN, RIFLE, LMG, DMR, SNIPER, LAUNCHER }

/** The farthest target a sight lets the soldier choose by himself, in metres. */
enum class Sight(val id: String, val limit: Double) {
    IRON("iron", 80.0), REDDOT("reddot", 80.0), X2("x2", 140.0), X4("x4", 220.0), X8("x8", 320.0)
}

/** The places on a gun where something can be fitted. */
enum class Attachment(val id: String) {
    MUZZLE("muzzle"), SIGHT("sight"), MAG("mag"), GRIP("grip"), UNDER("under"), BIPOD("bipod")
}

enum class Feed {
    /** One action replaces everything, and a round left inside stays in the chamber. */
    CLOSED_BOLT,

    /** One action replaces everything. */
    WHOLE,

    /** One action adds one round, and the soldier can fire between rounds. */
    PER_ROUND,

    /** One long action that cannot be taken back past its middle. */
    BELT,
}

/** The authored balance from design2/weapons.json. Distances are in metres, times in seconds and rates per minute. */
enum class Weapon(
    val id: String, val type: WeaponClass, val calibre: Calibre?, val magazine: Int, val damage: Double, val rpm: Double,
    /** Rounds in one burst, then the pause after it. */
    val burstRounds: Int, val burstPause: Double,
    val accuracy: Double, val bestRange: Double, val maxRange: Double, val settle: Double, val reload: Double,
    val bloom: Double, val bloomRecovery: Double, val moving: Double,
    /** The lowest hit chance at which the soldier fires by himself. */
    val fireAt: Double,
    val noise: Double, val weight: Double, val headChance: Double, val penetration: Int,
    val selector: List<FireMode>, val sight: Sight, val feed: Feed,
    /** The name a player reads. */
    val title: String, val tier: Tier, val attachments: List<Attachment>,
) {
    KHUKRI(
        "khukri", WeaponClass.MELEE, null, 0, 60.0, 0.0, 1, 0.5, 1.0, 1.6, 1.6, 0.0, 0.0, 0.0, 0.0, 1.0,
        1.0, 2.0, 4.0, 0.0, 0, emptyList(), Sight.IRON, Feed.WHOLE,
        "Khukri", Tier.AAM, emptyList(),
    ),
    PISTOL(
        "pistol", WeaponClass.PISTOL, Calibre.MM9, 13, 24.0, 300.0, 1, 0.2, 0.7, 12.0, 30.0, 0.2, 1.6, 0.05, 1.2, 0.85,
        0.4, 45.0, 8.0, 0.1, 0, listOf(FireMode.SINGLE), Sight.IRON, Feed.CLOSED_BOLT,
        "9 mm Pistol", Tier.AAM, listOf(Attachment.MUZZLE, Attachment.MAG),
    ),
    SMG(
        "smg", WeaponClass.SMG, Calibre.MM9, 34, 21.0, 800.0, 6, 0.2, 0.66, 15.0, 40.0, 0.22, 2.1, 0.035, 1.6, 0.9,
        0.35, 55.0, 16.0, 0.08, 0, listOf(FireMode.AUTO, FireMode.SINGLE), Sight.IRON, Feed.CLOSED_BOLT,
        "Carbine 9 mm", Tier.AAM, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.MAG),
    ),
    SHOTGUN(
        "shotgun", WeaponClass.SHOTGUN, Calibre.BORE12, 5, 145.0, 75.0, 1, 0.8, 0.92, 6.0, 16.0, 0.25, 0.55, 0.0, 1.0, 0.9,
        0.45, 75.0, 20.0, 0.0, 0, listOf(FireMode.SINGLE), Sight.IRON, Feed.PER_ROUND,
        "12-bore Pump", Tier.ACHHA, listOf(Attachment.MUZZLE, Attachment.MAG),
    ),
    INSAS(
        "insas", WeaponClass.RIFLE, Calibre.MM556, 20, 27.0, 650.0, 3, 0.35, 0.74, 45.0, 110.0, 0.35, 2.4, 0.03, 1.1, 0.7,
        0.4, 80.0, 26.0, 0.1, 1, listOf(FireMode.BURST, FireMode.SINGLE), Sight.IRON, Feed.CLOSED_BOLT,
        "INSAS 5.56", Tier.AAM, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.MAG, Attachment.GRIP, Attachment.UNDER),
    ),
    AK(
        "ak", WeaponClass.RIFLE, Calibre.MM762, 30, 34.0, 600.0, 3, 0.4, 0.66, 35.0, 95.0, 0.38, 2.6, 0.045, 0.9, 0.65,
        0.38, 85.0, 28.0, 0.1, 2, listOf(FireMode.AUTO, FireMode.SINGLE), Sight.IRON, Feed.CLOSED_BOLT,
        "AK 7.62", Tier.AAM, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.MAG, Attachment.UNDER),
    ),
    CARBINE(
        "carbine", WeaponClass.RIFLE, Calibre.MM556, 30, 25.0, 780.0, 4, 0.3, 0.72, 35.0, 90.0, 0.26, 2.0, 0.03, 1.3, 0.8,
        0.38, 78.0, 22.0, 0.1, 1, listOf(FireMode.AUTO, FireMode.BURST, FireMode.SINGLE), Sight.IRON, Feed.CLOSED_BOLT,
        "Commando Carbine 5.56", Tier.DURLABH, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.MAG, Attachment.GRIP),
    ),
    LMG(
        "lmg", WeaponClass.LMG, Calibre.MM762, 100, 33.0, 650.0, 8, 0.5, 0.6, 50.0, 130.0, 0.6, 6.0, 0.02, 0.7, 0.45,
        0.3, 95.0, 55.0, 0.06, 2, listOf(FireMode.AUTO), Sight.IRON, Feed.BELT,
        "MMG 7.62 (belt)", Tier.DURLABH, listOf(Attachment.SIGHT, Attachment.BIPOD),
    ),
    DMR(
        "dmr", WeaponClass.DMR, Calibre.MM762, 10, 82.0, 110.0, 1, 0.55, 0.82, 90.0, 200.0, 0.75, 2.8, 0.08, 0.9, 0.5,
        0.55, 90.0, 34.0, 0.2, 2, listOf(FireMode.SINGLE), Sight.X2, Feed.CLOSED_BOLT,
        "Nishanchi Rifle 7.62", Tier.DURLABH, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.MAG),
    ),
    SNIPER(
        "sniper", WeaponClass.SNIPER, Calibre.MM86, 5, 220.0, 32.0, 1, 1.8, 0.9, 160.0, 320.0, 1.6, 0.9, 0.0, 1.0, 0.3,
        0.7, 110.0, 42.0, 0.35, 3, listOf(FireMode.SINGLE), Sight.X4, Feed.PER_ROUND,
        "Sher Nazar .338", Tier.KHAAS, listOf(Attachment.MUZZLE, Attachment.SIGHT, Attachment.BIPOD),
    ),
    UBGL(
        "ubgl", WeaponClass.LAUNCHER, Calibre.MM40, 1, 120.0, 0.0, 1, 0.0, 1.0, 60.0, 150.0, 0.5, 2.8, 0.0, 1.0, 0.6,
        1.0, 100.0, 14.0, 0.0, 0, listOf(FireMode.SINGLE), Sight.IRON, Feed.WHOLE,
        "UBGL 40 mm", Tier.DURLABH, emptyList(),
    ),
    ROCKET(
        "rocket", WeaponClass.LAUNCHER, Calibre.MM84, 1, 400.0, 0.0, 1, 0.0, 1.0, 120.0, 300.0, 0.9, 4.5, 0.0, 1.0, 0.3,
        1.0, 140.0, 60.0, 0.0, 3, listOf(FireMode.SINGLE), Sight.X2, Feed.WHOLE,
        "84 mm Launcher", Tier.KHAAS, emptyList(),
    );

    /** The mode a new gun starts in. A blade has none. */
    val firstMode: FireMode? = when {
        type == WeaponClass.MELEE -> null
        burstRounds > 1 -> FireMode.BURST
        else -> FireMode.SINGLE
    }

    /** What the soldier can choose, from the slowest to the fastest. */
    val modes: List<FireMode> = FireMode.entries.filter { it == firstMode || it in selector }

    /** Whether these rounds fit this gun. A blade takes none. */
    fun accepts(rounds: Calibre) = rounds == calibre
}

const val SUPPRESSOR = "att_suppressor"

/** The guns it fits, from design2/attachments.json. */
private val SUPPRESSED = setOf(Weapon.PISTOL, Weapon.SMG, Weapon.DMR, Weapon.SNIPER)

/** One real gun. The serial tells it from every other gun of the same model. */
class Gun(val serial: Long, val weapon: Weapon, var rounds: Int = weapon.magazine) {
    var mode = requireNotNull(weapon.firstMode) { "A ${weapon.id} is not a gun" }

    /** Lost accuracy, from 0 to 1. */
    var bloom = 0.0
    var bloomIdleTicks = 0

    /** Seconds until the next round can leave. */
    var cooldown = 0.0
    var burstShots = 0

    /** The low warning has sounded since the last finished reload. */
    var warned = false

    /** A quarter of the magazine or less is left. A gun that holds one round is never low. */
    val low get() = weapon.magazine > 1 && rounds <= weapon.magazine / 4
    /** The special rounds loaded in it, or null for ball. These two only travel with the gun and change nothing yet. */
    var ammoType: String? = null
    var attachments: List<String> = emptyList()

    val suppressed get() = SUPPRESSOR in attachments
    val noise get() = if (suppressed) weapon.noise / 4 else weapon.noise

    /** What a part leaves of both ranges. */
    val range get() = if (suppressed) 0.9 else 1.0

    /** Whether this part can go on this gun now. N064 adds the other parts, and only the suppressor does anything yet. */
    fun takes(part: String) = part == SUPPRESSOR && !suppressed && weapon in SUPPRESSED

    fun copy() = Gun(serial, weapon, rounds).also {
        it.mode = mode
        it.bloom = bloom
        it.bloomIdleTicks = bloomIdleTicks
        it.cooldown = cooldown
        it.burstShots = burstShots
        it.warned = warned
        it.ammoType = ammoType
        it.attachments = attachments
    }

    internal fun digest(into: Digest) = with(into) {
        add(serial)
        add(weapon)
        add(rounds)
        add(mode)
        add(bloom)
        add(bloomIdleTicks)
        add(cooldown)
        add(burstShots)
        add(warned)
        addOptional(ammoType) { add(it) }
        addAll(attachments) { add(it) }
    }
}

enum class Slot {
    LONG0, LONG1, SIDE, KHUKRI;

    /** A pistol goes at his side and every other gun on a long place. The khukri's place never holds a gun. */
    fun fits(weapon: Weapon) = when (this) {
        LONG0, LONG1 -> weapon.type != WeaponClass.PISTOL && weapon.type != WeaponClass.MELEE
        SIDE -> weapon.type == WeaponClass.PISTOL
        KHUKRI -> false
    }
}

/** Loose rounds by calibre, never above what a man can carry. */
class Reserve private constructor(private val rounds: IntArray) {
    constructor(vararg start: Pair<Calibre, Int>) : this(IntArray(Calibre.entries.size)) {
        for ((calibre, count) in start) add(calibre, count)
    }

    operator fun get(calibre: Calibre) = rounds[calibre.ordinal]

    /** Adds what fits and answers with what is left over. */
    fun add(calibre: Calibre, count: Int): Int {
        require(count >= 0) { "Cannot add $count rounds" }
        val taken = minOf(count, calibre.carry - rounds[calibre.ordinal])
        rounds[calibre.ordinal] += taken
        return count - taken
    }

    /** Removes up to this many and answers with how many came out. */
    fun take(calibre: Calibre, count: Int): Int {
        require(count >= 0) { "Cannot take $count rounds" }
        val taken = minOf(count, rounds[calibre.ordinal])
        rounds[calibre.ordinal] -= taken
        return taken
    }

    /** Points of weight. Summed in tenths, so a full pack is exactly full. */
    val weight get() = Calibre.entries.sumOf { rounds[it.ordinal] * StrictMath.round(it.weight * 10) } / 10.0

    fun copy() = Reserve(rounds.copyOf())

    internal fun digest(into: Digest) = rounds.forEach(into::add)
}
