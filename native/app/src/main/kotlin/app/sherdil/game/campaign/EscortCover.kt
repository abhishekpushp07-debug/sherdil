package app.sherdil.game.campaign

/** High-view cutaway only. Model the solid body/roof and the dense part of a cedar canopy. */
internal fun blocksEscort(kind: Feature, x: Double, y: Double, scale: Double, lens: RouteLens, actors: EscortGait): Boolean {
    if (kind != Feature.HOUSE && kind != Feature.SCHOOL && kind != Feature.TREE) return false
    if (!scale.isFinite() || scale <= .0) return false
    val inverse = 1.0 / scale
    val fromX = (lens.eyeX - 80.0 - x) * inverse
    val fromN = (430.0 - lens.eyeZ - y) * inverse
    val fromH = lens.eyeHeight * inverse
    val deltaH = 1.1 * inverse - fromH
    if (!fromX.isFinite() || !fromN.isFinite() || !fromH.isFinite() || !deltaH.isFinite()) return false
    for (slot in 0 until 18) {
        if (!actors.active(slot)) continue
        val deltaX = (actors.eastAt(slot) - x) * inverse - fromX
        val deltaN = (actors.northAt(slot) - y) * inverse - fromN
        if (!deltaX.isFinite() || !deltaN.isFinite()) continue
        if (kind == Feature.TREE) {
            if (hitsVolume(fromX, fromN, fromH, deltaX, deltaN, deltaH, .24, .24, .0, 2.0) ||
                hitsCanopy(fromX - .2, fromN - .1, fromH, deltaX, deltaN, deltaH)) return true
        } else {
            val school = kind == Feature.SCHOOL
            val halfX = if (school) 4.2 else 2.65
            val halfN = if (school) 2.85 else 2.4
            val eave = if (school) 3.27 else 2.94
            val ridge = eave + if (school) 1.43 else 1.57
            val roofX = halfX + .34
            if (hitsVolume(fromX, fromN, fromH, deltaX, deltaN, deltaH, halfX, halfN, .0, eave) ||
                hitsVolume(fromX, fromN, fromH, deltaX, deltaN, deltaH, roofX, halfN + .36, eave - .06,
                    ridge, (ridge - eave + .06) / roofX)) return true
        }
    }
    return false
}

/** Clip the finite sight segment against a box or a solid gable. Tangents are not occlusions. */
private fun hitsVolume(
    x: Double, north: Double, height: Double, dx: Double, dn: Double, dh: Double,
    halfX: Double, halfN: Double, floor: Double, top: Double, slope: Double = .0,
): Boolean {
    var enter = .0
    var leave = 1.0
    for (plane in 0 until if (slope == .0) 6 else 7) {
        val start = when (plane) {
            0 -> x - halfX
            1 -> -x - halfX
            2 -> north - halfN
            3 -> -north - halfN
            4 -> floor - height
            5 -> height - top + slope * x
            else -> height - top - slope * x
        }
        val step = when (plane) {
            0 -> dx
            1 -> -dx
            2 -> dn
            3 -> -dn
            4 -> -dh
            5 -> dh + slope * dx
            else -> dh - slope * dx
        }
        if (step > .0) leave = minOf(leave, -start / step)
        else if (step < .0) enter = maxOf(enter, -start / step)
        else if (start >= .0) return false
        if (enter >= leave) return false
    }
    return true
}

private fun hitsCanopy(x: Double, north: Double, height: Double, dx: Double, dn: Double, dh: Double): Boolean {
    val bottom = 1.5
    val top = 9.7
    val enter: Double
    val leave: Double
    if (dh == .0) {
        if (height <= bottom || height >= top) return false
        enter = .0
        leave = 1.0
    } else {
        val a = (bottom - height) / dh
        val b = (top - height) / dh
        enter = maxOf(.0, minOf(a, b))
        leave = minOf(1.0, maxOf(a, b))
        if (enter >= leave) return false
    }
    val taper = (2.38 - .14) / (top - bottom)
    val radius = 2.38 - (height - bottom) * taper
    val dr = -dh * taper
    val bend = dx * dx + dn * dn - dr * dr
    val slope = x * dx + north * dn - radius * dr
    val offset = x * x + north * north - radius * radius
    fun signedGap(t: Double) = (bend * t + 2 * slope) * t + offset
    if (signedGap(enter) < .0 || signedGap(leave) < .0) return true
    return bend > .0 && signedGap((-slope / bend).coerceIn(enter, leave)) < .0
}
