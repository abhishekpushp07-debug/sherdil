package app.sherdil.rules

/** Health in points. The authored numbers are in design2/enemies.json. */
enum class FoeKind(val id: String, val hp: Double) {
    PEHREDAR("pehredar", 80.0),
    BANDOOKCHI("bandookchi", 100.0),
    DHAAVA("dhaava", 90.0),
    GOLABAAZ("golabaaz", 100.0),
    MACHINEGUN("machinegun", 130.0),
    NISHANCHI("nishanchi", 80.0),
    DHAALWALA("dhaalwala", 120.0),
    RADIOWALA("radiowala", 90.0),
    TOPWALA("topwala", 90.0),
    DRONEWALA("dronewala", 80.0),
    SARDAR("sardar", 110.0),
    BHAARI("bhaari", 420.0),
}

enum class CoverHeight { LOW, HIGH, WALL }

enum class CoverMaterial { WOOD, TIN, SANDBAG, STONE, ICE, EARTH, THINWALL, STEEL }

/** Zero health means the piece cannot be broken. The authored numbers are in design2/cover.json. */
enum class CoverKind(val id: String, val height: CoverHeight, val material: CoverMaterial, val hp: Double) {
    SANDBAG_WALL("sandbag_wall", CoverHeight.LOW, CoverMaterial.SANDBAG, 0.0),
    HUT_WALL("hut_wall", CoverHeight.WALL, CoverMaterial.THINWALL, 250.0),
}
