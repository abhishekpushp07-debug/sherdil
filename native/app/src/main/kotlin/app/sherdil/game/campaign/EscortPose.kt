package app.sherdil.game.campaign

import app.sherdil.game.expedition.Batch

/** Build on the asset worker. Zero is the rest pose, frames 1 through 12 loop. */
internal fun escortPose(kind: Feature, frame: Int): Batch {
    require(frame in 0..STRIDE_FRAMES)
    if (frame == 0) return requireNotNull(routeProp(kind))
    val phase = (frame - 1).toDouble() / STRIDE_FRAMES
    if (kind == Feature.MULE) return muleMesh(phase)
    val variant = kind.ordinal - Feature.FAMILY.ordinal
    require(variant in 0..5)
    return villagerMesh(variant, phase)
}
