package app.sherdil.rules

/**
 * The share of a hit that armour takes, and the damage a new piece can take before it breaks.
 * A vest and a helmet of the same level take the same share. From design2/gear.json.
 */
enum class ArmourLevel(val share: Double, val vestDurability: Double, val helmetDurability: Double) {
    ONE(0.30, 120.0, 80.0),
    TWO(0.40, 170.0, 150.0),
    THREE(0.55, 240.0, 230.0);

    fun newVest() = Armour(this, vestDurability)
    fun newHelmet() = Armour(this, helmetDurability)
}

enum class ArmourPiece { VEST, HELMET }

/** Repeated subtraction leaves specks this small where there should be nothing. Health and armour below it are gone. */
internal const val DUST = 1e-9

/** One worn piece and the durability it has left. It never changes: a hit replaces it, so copies can share it. */
data class Armour(val level: ArmourLevel, val left: Double) {
    /** The same piece after it took this much, or null when that broke it. */
    fun after(absorbed: Double) = copy(left = left - absorbed).takeIf { it.left >= DUST }

    /** Whether a piece this good when new could be in this state. A value that is not a number never is. */
    internal fun fits(new: Double) = left > 0.0 && left <= new

    internal fun digest(into: Digest) = with(into) {
        add(level)
        add(left)
    }
}

/** What each kind of foe arrives in. From design2/enemies.json. */
val FoeKind.vest: ArmourLevel? get() = when (this) {
    FoeKind.BANDOOKCHI, FoeKind.GOLABAAZ, FoeKind.RADIOWALA -> ArmourLevel.ONE
    FoeKind.MACHINEGUN, FoeKind.DHAALWALA, FoeKind.SARDAR -> ArmourLevel.TWO
    FoeKind.BHAARI -> ArmourLevel.THREE
    FoeKind.PEHREDAR, FoeKind.DHAAVA, FoeKind.NISHANCHI, FoeKind.TOPWALA, FoeKind.DRONEWALA -> null
}

/** The enemy table has no helmets. The bhaari is the only foe who wears one. */
val FoeKind.helmet: ArmourLevel? get() = if (this == FoeKind.BHAARI) ArmourLevel.TWO else null
