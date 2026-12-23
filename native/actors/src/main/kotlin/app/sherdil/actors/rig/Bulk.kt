package app.sherdil.actors.rig

import app.sherdil.rules.FoeKind

/** How far something stands out ahead of him, behind him, to his left and to his right, in metres. */
class Sides(val front: Double, val back: Double, val left: Double, val right: Double)

/** What a man wears and carries beyond his plain jacket and trousers, at the hips and at the chest with its shoulders. */
class Bulk(val hip: Sides, val chest: Sides)

private fun bulk(vararg mm: Int) = mm.map { it / 1000.0 }.let { Bulk(Sides(it[0], it[1], it[2], it[3]), Sides(it[4], it[5], it[6], it[7])) }

/**
 * Only what cannot give way under him counts: armour, padding, pouches, rounds, the radio and the tube. Skirts, cloaks and scarves
 * lie flat, and what hangs loose at his hip or before his chest slips off beside him. BulkTest measures the drawn meshes against this.
 */
val FoeKind.bulk: Bulk get() = when (this) {
    // Millimetres: front, back, left and right of the hips, then of the chest.
    FoeKind.BANDOOKCHI -> bulk(0, 0, 0, 0, 79, 5, 0, 0)
    FoeKind.GOLABAAZ -> bulk(0, 0, 0, 0, 66, 6, 0, 0)
    FoeKind.MACHINEGUN -> bulk(45, 44, 47, 37, 62, 66, 45, 45)
    FoeKind.DHAALWALA -> bulk(26, 29, 11, 12, 24, 32, 0, 0)
    FoeKind.RADIOWALA -> bulk(0, 0, 0, 0, 7, 164, 0, 0)
    FoeKind.TOPWALA -> bulk(26, 122, 75, 21, 33, 119, 0, 0)
    FoeKind.DRONEWALA -> bulk(0, 0, 0, 0, 1, 7, 0, 0)
    FoeKind.SARDAR -> bulk(9, 13, 7, 13, 10, 13, 0, 0)
    FoeKind.BHAARI -> bulk(49, 32, 8, 12, 53, 59, 86, 83)
    FoeKind.PEHREDAR, FoeKind.DHAAVA, FoeKind.NISHANCHI -> bulk(0, 0, 0, 0, 0, 0, 0, 0)
}
